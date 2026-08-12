package com.example.fourmemory.procedural.fact;

import com.example.fourmemory.procedural.HeuristicContributionDto;
import com.example.fourmemory.procedural.RuleFindingDto;

import java.util.ArrayList;
import java.util.List;

public final class RuleOutputCollector {

    private final List<RuleFindingDto> findings =
            new ArrayList<>();

    private final List<HeuristicContributionDto> contributions =
            new ArrayList<>();

    private final List<String> firedRules =
            new ArrayList<>();

    private final List<String> derivedFacts =
            new ArrayList<>();

    public void addFinding(RuleFindingDto finding) {
        findings.add(finding);
    }

    public void addContribution(
            HeuristicContributionDto contribution
    ) {
        contributions.add(contribution);
    }

    public void addFiredRule(String rule) {
        if (!firedRules.contains(rule)) {
            firedRules.add(rule);
        }
    }

    public void addDerivedFact(String fact) {
        if (!derivedFacts.contains(fact)) {
            derivedFacts.add(fact);
        }
    }

    public List<RuleFindingDto> getFindings() {
        return findings;
    }

    public List<HeuristicContributionDto> getContributions() {
        return contributions;
    }

    public List<String> getFiredRules() {
        return firedRules;
    }

    public List<String> getDerivedFacts() {
        return derivedFacts;
    }
}