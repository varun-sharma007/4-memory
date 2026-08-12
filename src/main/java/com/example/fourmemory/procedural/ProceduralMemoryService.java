package com.example.fourmemory.procedural;

import com.example.fourmemory.contract.*;
import com.example.fourmemory.episodic.EpisodicResultDto;
import com.example.fourmemory.procedural.fact.*;
import com.example.fourmemory.semantic.SemanticResultDto;
import org.kie.api.KieServices;
import org.kie.api.event.rule.DefaultAgendaEventListener;
import org.kie.api.event.rule.AfterMatchFiredEvent;
import org.kie.api.runtime.KieContainer;
import org.kie.api.runtime.KieSession;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
public class ProceduralMemoryService {

    private final ProceduralProperties properties;
    private final ProceduralGovernanceRepository governance;
    private final ProceduralEvaluationRepository evaluationRepository;
    private final DmnDecisionService dmnService;
    private final KieContainer kieContainer;

    public ProceduralMemoryService(
            ProceduralProperties properties,
            ProceduralGovernanceRepository governance,
            ProceduralEvaluationRepository evaluationRepository,
            DmnDecisionService dmnService
    ) {
        this.properties = properties;
        this.governance = governance;
        this.evaluationRepository = evaluationRepository;
        this.dmnService = dmnService;

        this.kieContainer = KieServices.Factory.get()
                .getKieClasspathContainer();
    }

    public MemoryEnvelope<ProceduralResultDto> evaluate(
            EvaluationContextDto context,
            MemoryEnvelope<SemanticResultDto> semantic,
            MemoryEnvelope<EpisodicResultDto> episodic
    ) {
        Instant startedAt = Instant.now();
        UUID evaluationId = UUID.randomUUID();

        RulePackageSelection packageSelection =
                governance.resolve(
                        context.evaluationTime()
                );

        boolean documentsComplete =
                requiredDocumentsComplete(context);

        boolean withinLimit =
                context.claimedAmount().compareTo(
                        context.remainingInsuredAmount()
                ) <= 0;

        DmnResultDto dmnResult =
                dmnService.evaluate(
                        context.policyActive(),
                        documentsComplete,
                        withinLimit
                );

        RuleOutputCollector collector =
                new RuleOutputCollector();

        addDmnResult(
                dmnResult,
                context,
                collector
        );

        executeDrl(
                context,
                semantic,
                episodic,
                packageSelection,
                documentsComplete,
                collector
        );

        List<RuleFindingDto> hardFindings =
                collector.getFindings()
                        .stream()
                        .filter(finding ->
                                finding.enforcementMode()
                                        == EnforcementMode.HARD
                        )
                        .toList();

        List<RuleFindingDto> softFindings =
                collector.getFindings()
                        .stream()
                        .filter(finding ->
                                finding.enforcementMode()
                                        != EnforcementMode.HARD
                        )
                        .toList();

        double heuristicScore = collector
                .getContributions()
                .stream()
                .mapToDouble(
                        HeuristicContributionDto::contribution
                )
                .sum();

        heuristicScore = Math.max(
                0.0,
                Math.min(1.0, heuristicScore)
        );

        ProceduralGovernanceRepository.DecisionThreshold
                threshold =
                governance.resolveThreshold(
                        packageSelection.packageVersionId(),
                        heuristicScore
                );

        DecisionOutcome candidateOutcome =
                hardFindings.isEmpty()
                        ? DecisionOutcome.valueOf(
                        threshold.candidateOutcome()
                )
                        : dmnResult.outcome();

        List<String> dependencies =
                collector.getContributions()
                        .stream()
                        .flatMap(contribution ->
                                contribution.dependencies()
                                        .stream()
                        )
                        .distinct()
                        .toList();

        List<String> reasons = buildReasons(
                dmnResult,
                hardFindings,
                collector,
                heuristicScore,
                candidateOutcome
        );

        List<String> evidenceReferences =
                buildEvidenceReferences(
                        context,
                        semantic,
                        episodic
                );

        double localSupport =
                hardFindings.isEmpty()
                        ? Math.max(
                        0.20,
                        heuristicScore
                )
                        : 1.0;

        ProceduralResultDto result =
                new ProceduralResultDto(
                        evaluationId,
                        candidateOutcome,
                        localSupport,
                        reasons,
                        hardFindings,
                        softFindings,
                        List.copyOf(
                                collector.getFiredRules()
                        ),
                        List.copyOf(
                                collector.getDerivedFacts()
                        ),
                        List.copyOf(
                                collector.getContributions()
                        ),
                        heuristicScore,
                        packageSelection.version(),
                        packageSelection.artifactChecksum(),
                        dependencies,
                        evidenceReferences,
                        "urn:provenance:procedural:"
                                + evaluationId
                );

        Instant completedAt = Instant.now();

        evaluationRepository.save(
                context.requestId(),
                packageSelection,
                result,
                context.inputSnapshotHash(),
                startedAt,
                completedAt
        );

        return new MemoryEnvelope<>(
                context.requestId(),
                context.correlationId(),
                MemoryType.PROCEDURAL,
                "procedural-service-1.0.0",
                packageSelection.version(),
                ComponentStatus.COMPLETED,
                result,
                List.of(
                        TraceEntryDto.of(
                                "PROCEDURAL_EVALUATION",
                                "Executed DMN/FEEL and DRL rules",
                                Map.of(
                                        "packageVersion",
                                        packageSelection.version(),
                                        "candidateOutcome",
                                        candidateOutcome,
                                        "heuristicScore",
                                        heuristicScore,
                                        "hardFindingCount",
                                        hardFindings.size(),
                                        "firedRules",
                                        collector.getFiredRules()
                                )
                        )
                ),
                List.of(),
                result.provenanceReference(),
                startedAt,
                completedAt,
                Duration.between(
                        startedAt,
                        completedAt
                ).toMillis()
        );
    }

    private void executeDrl(
            EvaluationContextDto context,
            MemoryEnvelope<SemanticResultDto> semantic,
            MemoryEnvelope<EpisodicResultDto> episodic,
            RulePackageSelection packageSelection,
            boolean documentsComplete,
            RuleOutputCollector collector
    ) {
        KieSession session =
                kieContainer.newKieSession(
                        "proceduralKSession"
                );

        try {
            session.setGlobal(
                    "heuristicWeights",
                    packageSelection.heuristicWeights()
            );

            session.addEventListener(
                    new DefaultAgendaEventListener() {
                        @Override
                        public void afterMatchFired(
                                AfterMatchFiredEvent event
                        ) {
                            collector.addFiredRule(
                                    event.getMatch()
                                            .getRule()
                                            .getName()
                            );
                        }
                    }
            );

            session.insert(
                    new ClaimFact(
                            context.claimId(),
                            context.claimType(),
                            context.claimedAmount(),
                            context.policyStartDate(),
                            context.incidentDate(),
                            documentsComplete
                    )
            );

            session.insert(
                    new PolicyFact(
                            context.policyId(),
                            context.policyActive(),
                            context.remainingInsuredAmount()
                    )
            );

            session.insert(
                    new SemanticAggregateFact(
                            semantic.result()
                                    .classifications(),
                            semantic.result()
                                    .localSupport(),
                            semantic.result()
                                    .namedGraphReference()
                    )
            );

            if (episodic.status()
                    == ComponentStatus.COMPLETED) {
                session.insert(
                        new EpisodicAggregateFact(
                                episodic.result()
                                        .retrievalId(),
                                episodic.result()
                                        .qualifyingCaseCount(),
                                episodic.result()
                                        .localSupport(),
                                episodic.result()
                                        .outcomeDistribution()
                        )
                );
            }

            session.insert(collector);

            focusAndFire(session, "classification");
            focusAndFire(session, "heuristic");
            focusAndFire(session, "recommendation");
        } finally {
            session.dispose();
        }
    }

    private void focusAndFire(
            KieSession session,
            String group
    ) {
        session.getAgenda()
                .getAgendaGroup(group)
                .setFocus();

        session.fireAllRules(
                properties.maximumRuleFirings()
        );
    }

    private void addDmnResult(
            DmnResultDto dmn,
            EvaluationContextDto context,
            RuleOutputCollector collector
    ) {
        String ruleName =
                "DMN_CLAIM_ELIGIBILITY:"
                        + dmn.findingCode();

        collector.addFiredRule(ruleName);

        if (dmn.enforcementMode()
                == EnforcementMode.HARD) {
            collector.addFinding(
                    new RuleFindingDto(
                            "CLAIM_ELIGIBILITY",
                            dmn.findingCode(),
                            dmn.reason(),
                            "CRITICAL",
                            EnforcementMode.HARD,
                            true,
                            Map.of(
                                    "claimId",
                                    context.claimId(),
                                    "policyId",
                                    context.policyId(),
                                    "outcome",
                                    dmn.outcome()
                            )
                    )
            );
        }
    }

    private boolean requiredDocumentsComplete(
            EvaluationContextDto context
    ) {
        if (!"HOSPITALIZATION".equalsIgnoreCase(
                context.claimType()
        )) {
            return true;
        }

        return context.documents()
                .stream()
                .anyMatch(document ->
                        "DISCHARGE_SUMMARY"
                                .equalsIgnoreCase(
                                        document.type()
                                )
                                && document.present()
                                && document.verified()
                );
    }

    private List<String> buildReasons(
            DmnResultDto dmn,
            List<RuleFindingDto> hardFindings,
            RuleOutputCollector collector,
            double heuristicScore,
            DecisionOutcome candidate
    ) {
        List<String> reasons = new ArrayList<>();

        reasons.add(dmn.reason());

        hardFindings.forEach(finding ->
                reasons.add(
                        finding.code()
                                + ": "
                                + finding.message()
                )
        );

        collector.getContributions()
                .forEach(contribution ->
                        reasons.add(
                                contribution.factorKey()
                                        + " contributed "
                                        + String.format(
                                        Locale.ROOT,
                                        "%.3f",
                                        contribution
                                                .contribution()
                                )
                        )
                );

        reasons.add(
                "Heuristic score "
                        + String.format(
                        Locale.ROOT,
                        "%.3f",
                        heuristicScore
                )
                        + " mapped to "
                        + candidate
        );

        return List.copyOf(reasons);
    }

    private List<String> buildEvidenceReferences(
            EvaluationContextDto context,
            MemoryEnvelope<SemanticResultDto> semantic,
            MemoryEnvelope<EpisodicResultDto> episodic
    ) {
        List<String> references =
                new ArrayList<>();

        references.add(
                "urn:claim:" + context.claimId()
        );

        references.add(
                semantic.result()
                        .namedGraphReference()
        );

        references.addAll(
                semantic.result()
                        .evidenceReferences()
        );

        if (episodic.status()
                == ComponentStatus.COMPLETED) {
            references.addAll(
                    episodic.result()
                            .evidenceReferences()
            );
        }

        return references.stream()
                .distinct()
                .toList();
    }
}