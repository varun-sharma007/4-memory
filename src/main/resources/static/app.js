let latestResponse = null;

const evaluationForm =
    document.getElementById("evaluation-form");

const evaluateButton =
    document.getElementById("evaluateButton");

const loading =
    document.getElementById("loading");

const errorBox =
    document.getElementById("error");

document.getElementById("requestId").value =
    "REQ-" + crypto.randomUUID();

evaluationForm.addEventListener(
    "submit",
    async event => {
        event.preventDefault();

        setLoading(true);
        clearError();

        try {
            const response = await fetch(
                "/api/v1/evaluations",
                {
                    method: "POST",
                    headers: {
                        "Content-Type": "application/json"
                    },
                    body: JSON.stringify(buildRequest())
                }
            );

            const body = await response.json();

            if (!response.ok) {
                throw new Error(
                    body.message || "Evaluation failed"
                );
            }

            latestResponse = body;
            renderEvaluation(body);
        } catch (error) {
            showError(error.message);
        } finally {
            setLoading(false);
        }
    }
);

document.getElementById("acceptButton")
    .addEventListener(
        "click",
        () => submitReview(true)
    );

document.getElementById("overrideButton")
    .addEventListener(
        "click",
        () => submitReview(false)
    );

function buildRequest() {
    const documentComplete =
        value("documentComplete") === "true";

    const requestId = value("requestId");

    return {
        requestId,
        correlationId: "CORR-" + crypto.randomUUID(),
        evaluationTime: new Date().toISOString(),

        tenant: "DEMO",
        jurisdiction: "IN",
        productCode: "HEALTH-GOLD",
        policyType: "INDIVIDUAL",
        claimType: "HOSPITALIZATION",

        claimId: value("claimId"),
        policyId: value("policyId"),
        intent: "CLAIM_ELIGIBILITY",

        policyStartDate: value("policyStart"),
        incidentDate: value("incidentDate"),
        policyActive: value("policyActive") === "true",

        claimedAmount: Number(value("claimAmount")),
        remainingInsuredAmount:
            Number(value("remainingAmount")),

        description: value("description").trim(),

        documents: [
            {
                type: "DISCHARGE_SUMMARY",
                present: documentComplete,
                verified: documentComplete
            }
        ],

        additionalFacts: {
            source: "POC_UI"
        },

        sourceReferences: {
            claimSource: "demo-claim-system",
            policySource: "demo-policy-system"
        },

        inputSnapshotHash:
            requestId + "-" + Date.now()
    };
}

function renderEvaluation(response) {
    document.getElementById("decision-section")
        .classList.remove("hidden");

    text("decision", response.decision.decision);

    text(
        "confidence",
        response.decision.confidence == null
            ? "Confidence: not applicable"
            : "Confidence: "
            + (
                response.decision.confidence * 100
            ).toFixed(2)
            + "%"
    );

    text(
        "conflict",
        response.decision.conflictMass == null
            ? ""
            : "Conflict mass: "
            + response.decision.conflictMass.toFixed(4)
    );

    text("explanation", response.explanation);

    const status =
        document.getElementById("status");

    status.textContent = response.decision.status;
    status.className = "badge";

    if (
        response.decision.status
        !== "COMPLETED"
    ) {
        status.classList.add("review");
    }

    renderJson("semantic", response.semantic);
    renderJson("episodic", response.episodic);
    renderJson("statistical", response.statistical);
    renderJson("procedural", response.procedural);
    renderJson("trace", response.decision.trace);

    document.getElementById("review-section")
        .classList.remove("hidden");

    document.getElementById("decision-section")
        .scrollIntoView({behavior: "smooth"});
}

async function submitReview(accepted) {
    if (!latestResponse) {
        return;
    }

    clearError();

    const systemDecision =
        latestResponse.decision.decision;

    const reviewedDecision =
        accepted && systemDecision !== "HUMAN_REVIEW"
            ? systemDecision
            : value("reviewedDecision");

    try {
        const response = await fetch(
            "/api/v1/reviews",
            {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({
                    decisionId:
                    latestResponse.decision.decisionId,
                    reviewedDecision,
                    accepted,
                    reviewer: value("reviewer"),
                    reason: value("reviewReason").trim()
                })
            }
        );

        const body = await response.json();

        if (!response.ok) {
            throw new Error(
                body.message || "Review failed"
            );
        }

        renderJson("reviewResult", body);
    } catch (error) {
        showError(error.message);
    }
}

function value(id) {
    return document.getElementById(id).value;
}

function text(id, valueToRender) {
    document.getElementById(id).textContent =
        valueToRender == null ? "" : valueToRender;
}

function renderJson(id, valueToRender) {
    document.getElementById(id).textContent =
        JSON.stringify(valueToRender, null, 2);
}

function setLoading(active) {
    loading.classList.toggle("hidden", !active);
    evaluateButton.disabled = active;
}

function clearError() {
    errorBox.textContent = "";
    errorBox.classList.add("hidden");
}

function showError(message) {
    errorBox.textContent = message;
    errorBox.classList.remove("hidden");
}