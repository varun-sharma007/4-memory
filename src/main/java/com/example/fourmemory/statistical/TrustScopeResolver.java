package com.example.fourmemory.statistical;

import com.example.fourmemory.contract.EvaluationContextDto;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class TrustScopeResolver {

    public String exactScope(
            EvaluationContextDto context
    ) {
        return String.join(
                ":",
                context.tenant(),
                context.jurisdiction(),
                context.productCode(),
                context.claimType(),
                normalizeIntent(context.intent())
        );
    }

    public List<String> fallbackHierarchy(
            EvaluationContextDto context
    ) {
        return List.of(
                exactScope(context),

                String.join(
                        ":",
                        context.tenant(),
                        context.jurisdiction(),
                        context.productCode(),
                        context.claimType()
                ),

                String.join(
                        ":",
                        context.tenant(),
                        context.jurisdiction(),
                        context.productCode()
                ),

                String.join(
                        ":",
                        context.jurisdiction(),
                        context.productCode()
                ),

                context.jurisdiction(),

                "GLOBAL"
        );
    }

    private String normalizeIntent(String intent) {
        return intent
                .trim()
                .toUpperCase()
                .replaceAll("[^A-Z0-9]+", "_");
    }
}