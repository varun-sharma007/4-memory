package com.example.fourmemory.procedural;

import com.example.fourmemory.contract.DecisionOutcome;
import com.example.fourmemory.contract.EnforcementMode;
import org.kie.api.KieServices;
import org.kie.api.runtime.KieContainer;
import org.kie.api.runtime.KieRuntimeFactory;
import org.kie.dmn.api.core.*;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class DmnDecisionService {

    private static final String NAMESPACE =
            "http://example.com/dmn/claim-eligibility";

    private static final String MODEL_NAME =
            "Claim Eligibility Model";

    private static final String DECISION_NAME =
            "Claim Eligibility";

    private final KieContainer kieContainer;

    public DmnDecisionService() {
        this.kieContainer = KieServices.Factory.get()
                .getKieClasspathContainer();
    }

    public DmnResultDto evaluate(
            boolean policyActive,
            boolean documentsComplete,
            boolean withinLimit
    ) {
        DMNRuntime runtime = KieRuntimeFactory
                .of(kieContainer.getKieBase())
                .get(DMNRuntime.class);

        DMNModel model = runtime.getModel(
                NAMESPACE,
                MODEL_NAME
        );

        if (model == null) {
            throw new IllegalStateException(
                    "DMN model not found: " + MODEL_NAME
            );
        }

        DMNContext context = runtime.newContext();

        context.set("policyActive", policyActive);
        context.set(
                "documentsComplete",
                documentsComplete
        );
        context.set("withinLimit", withinLimit);

        DMNResult result = runtime.evaluateByName(
                model,
                context,
                DECISION_NAME
        );

        if (result.hasErrors()) {
            throw new IllegalStateException(
                    "DMN evaluation failed: "
                            + result.getMessages()
            );
        }

        Object raw = result
                .getDecisionResultByName(DECISION_NAME)
                .getResult();

        if (!(raw instanceof Map<?, ?> values)) {
            throw new IllegalStateException(
                    "Unexpected DMN output: " + raw
            );
        }

        return new DmnResultDto(
                DecisionOutcome.valueOf(
                        String.valueOf(
                                values.get("outcome")
                        )
                ),
                EnforcementMode.valueOf(
                        String.valueOf(
                                values.get("enforcement")
                        )
                ),
                String.valueOf(
                        values.get("findingCode")
                ),
                String.valueOf(
                        values.get("reason")
                )
        );
    }
}