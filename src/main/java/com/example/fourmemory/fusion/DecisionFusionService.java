package com.example.fourmemory.fusion;

import com.example.fourmemory.contract.DecisionOutcome;
import com.example.fourmemory.procedural.ProceduralResultDto;
import com.example.fourmemory.statistical.StatisticalResultDto;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;

@Service
public class DecisionFusionService {

    private final FusionProperties properties;
    private final HardConstraintGate hardConstraintGate;
    private final CorrelationController correlationController;
    private final EvidenceMassMapper massMapper;
    private final DempsterShaferEngine dsEngine;
    private final DecisionTraceBuilder traceBuilder;

    public DecisionFusionService(
            FusionProperties properties,
            HardConstraintGate hardConstraintGate,
            CorrelationController correlationController,
            EvidenceMassMapper massMapper,
            DempsterShaferEngine dsEngine,
            DecisionTraceBuilder traceBuilder
    ) {
        this.properties = properties;
        this.hardConstraintGate =
                hardConstraintGate;
        this.correlationController =
                correlationController;
        this.massMapper = massMapper;
        this.dsEngine = dsEngine;
        this.traceBuilder = traceBuilder;
    }

    public FusionDecisionDto decide(
            FusionInputDto input,
            ProceduralResultDto procedural,
            StatisticalResultDto statistical
    ) {
        UUID decisionId = UUID.randomUUID();

        String provenanceReference =
                "urn:provenance:fusion:"
                        + decisionId;

        HardConstraintGate.GateResult gate =
                hardConstraintGate.evaluate(input);

        List<FusionEvidenceDto> adjusted =
                correlationController.adjust(
                        input.evidence()
                );

        if (gate.triggered()) {
            DecisionTraceDto trace =
                    traceBuilder.build(
                            input,
                            adjusted,
                            DecisionOutcome.HUMAN_REVIEW,
                            null,
                            null,
                            true,
                            procedural,
                            statistical,
                            properties.policyVersion(),
                            provenanceReference
                    );

            return new FusionDecisionDto(
                    decisionId,
                    input.requestId(),
                    FusionStatus.HUMAN_REVIEW_REQUIRED,
                    DecisionOutcome.HUMAN_REVIEW,
                    null,
                    null,
                    true,
                    Map.of("THETA", 1.0),
                    properties.policyVersion(),
                    trace,
                    provenanceReference,
                    Instant.now()
            );
        }

        List<FusionEvidenceDto> usableEvidence =
                adjusted.stream()
                        .filter(evidence ->
                                evidence.candidateOutcome()
                                        != null
                        )
                        .filter(evidence ->
                                evidence.localSupport()
                                        != null
                        )
                        .toList();

        if (usableEvidence.isEmpty()) {
            DecisionTraceDto trace =
                    traceBuilder.build(
                            input,
                            adjusted,
                            DecisionOutcome.HUMAN_REVIEW,
                            null,
                            null,
                            true,
                            procedural,
                            statistical,
                            properties.policyVersion(),
                            provenanceReference
                    );

            return new FusionDecisionDto(
                    decisionId,
                    input.requestId(),
                    FusionStatus.INSUFFICIENT_EVIDENCE,
                    DecisionOutcome.HUMAN_REVIEW,
                    null,
                    null,
                    false,
                    Map.of("THETA", 1.0),
                    properties.policyVersion(),
                    trace,
                    provenanceReference,
                    Instant.now()
            );
        }

        MassFunction combined =
                MassFunction.vacuous();

        double maximumConflict = 0.0;

        for (FusionEvidenceDto evidence :
                usableEvidence) {

            MassFunction sourceMass =
                    massMapper.map(evidence)
                            .discount(
                                    evidence.trustWeight()
                            );

            DempsterShaferResult result =
                    dsEngine.combine(
                            combined,
                            sourceMass
                    );

            combined = result.massFunction();

            maximumConflict = Math.max(
                    maximumConflict,
                    result.conflictMass()
            );
        }

        if (maximumConflict
                >= properties.highConflictThreshold()) {

            DecisionTraceDto trace =
                    traceBuilder.build(
                            input,
                            adjusted,
                            DecisionOutcome.HUMAN_REVIEW,
                            null,
                            maximumConflict,
                            true,
                            procedural,
                            statistical,
                            properties.policyVersion(),
                            provenanceReference
                    );

            return new FusionDecisionDto(
                    decisionId,
                    input.requestId(),
                    FusionStatus.HUMAN_REVIEW_REQUIRED,
                    DecisionOutcome.HUMAN_REVIEW,
                    null,
                    maximumConflict,
                    false,
                    flatten(combined),
                    properties.policyVersion(),
                    trace,
                    provenanceReference,
                    Instant.now()
            );
        }

        DecisionOutcome selected =
                selectOutcome(combined);

        double confidence = combined.mass(
                Set.of(selected)
        );

        DecisionTraceDto trace =
                traceBuilder.build(
                        input,
                        adjusted,
                        selected,
                        confidence,
                        maximumConflict,
                        false,
                        procedural,
                        statistical,
                        properties.policyVersion(),
                        provenanceReference
                );

        return new FusionDecisionDto(
                decisionId,
                input.requestId(),
                FusionStatus.COMPLETED,
                selected,
                confidence,
                maximumConflict,
                false,
                flatten(combined),
                properties.policyVersion(),
                trace,
                provenanceReference,
                Instant.now()
        );
    }

    private DecisionOutcome selectOutcome(
            MassFunction massFunction
    ) {
        return List.of(
                        DecisionOutcome.APPROVE,
                        DecisionOutcome.NEED_MORE_INFORMATION,
                        DecisionOutcome.MANUAL_REVIEW,
                        DecisionOutcome.REJECT
                )
                .stream()
                .max(
                        Comparator.comparingDouble(
                                outcome ->
                                        massFunction.mass(
                                                Set.of(outcome)
                                        )
                        )
                )
                .orElse(
                        DecisionOutcome.MANUAL_REVIEW
                );
    }

    private Map<String, Double> flatten(
            MassFunction massFunction
    ) {
        Map<String, Double> result =
                new LinkedHashMap<>();

        massFunction.masses()
                .forEach((hypothesis, mass) -> {
                    String key;

                    if (hypothesis.equals(
                            MassFunction.THETA
                    )) {
                        key = "THETA";
                    } else {
                        key = hypothesis.stream()
                                .map(Enum::name)
                                .sorted()
                                .collect(
                                        java.util.stream
                                                .Collectors
                                                .joining("|")
                                );
                    }

                    result.put(key, mass);
                });

        return Map.copyOf(result);
    }
}