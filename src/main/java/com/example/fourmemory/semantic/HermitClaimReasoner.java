package com.example.fourmemory.semantic;

import com.example.fourmemory.contract.DocumentFactDto;
import com.example.fourmemory.contract.EvaluationContextDto;
import org.apache.jena.datatypes.xsd.XSDDatatype;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.vocabulary.RDF;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.*;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;
import org.semanticweb.HermiT.ReasonerFactory;
import org.semanticweb.owlapi.vocab.OWL2Datatype;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.semanticweb.HermiT.Reasoner;

@Component
public class HermitClaimReasoner {

    private static final String NS =
            "http://example.com/insurance#";

    private final SemanticProperties properties;
    private final ResourceLoader resourceLoader;

    public HermitClaimReasoner(
            SemanticProperties properties,
            ResourceLoader resourceLoader
    ) {
        this.properties = properties;
        this.resourceLoader = resourceLoader;
    }

    public ReasonedClaimGraph reason(
            EvaluationContextDto context
    ) {
        try {
            OWLOntologyManager manager =
                    OWLManager.createOWLOntologyManager();

            OWLOntology ontology =
                    manager.loadOntologyFromOntologyDocument(
                            resourceLoader
                                    .getResource(
                                            properties.ontologyResource()
                                    )
                                    .getInputStream()
                    );

            OWLDataFactory factory =
                    manager.getOWLDataFactory();

            OWLDatatype decimalDatatype =
                    factory.getOWLDatatype(
                            OWL2Datatype.XSD_DECIMAL.getIRI()
                    );

            OWLNamedIndividual claim =
                    factory.getOWLNamedIndividual(
                            iri("claim/" + context.claimId())
                    );

            OWLNamedIndividual policy =
                    factory.getOWLNamedIndividual(
                            iri("policy/" + context.policyId())
                    );

            OWLClass claimClass =
                    factory.getOWLClass(
                            iri(resolveClaimClass(context.claimType()))
                    );

            OWLClass policyClass =
                    factory.getOWLClass(iri("Policy"));

            manager.addAxiom(
                    ontology,
                    factory.getOWLClassAssertionAxiom(
                            claimClass,
                            claim
                    )
            );

            manager.addAxiom(
                    ontology,
                    factory.getOWLClassAssertionAxiom(
                            policyClass,
                            policy
                    )
            );

            OWLObjectProperty hasPolicy =
                    factory.getOWLObjectProperty(
                            iri("hasPolicy")
                    );

            manager.addAxiom(
                    ontology,
                    factory.getOWLObjectPropertyAssertionAxiom(
                            hasPolicy,
                            claim,
                            policy
                    )
            );

            OWLDataProperty claimAmount =
                    factory.getOWLDataProperty(
                            iri("claimAmount")
                    );

            OWLLiteral claimAmountLiteral =
                    factory.getOWLLiteral(
                            context.claimedAmount().toPlainString(),
                            decimalDatatype
                    );

            manager.addAxiom(
                    ontology,
                    factory.getOWLDataPropertyAssertionAxiom(
                            claimAmount,
                            claim,
                            claimAmountLiteral
                    )
            );

            OWLDataProperty policyActive =
                    factory.getOWLDataProperty(
                            iri("policyActive")
                    );

            manager.addAxiom(
                    ontology,
                    factory.getOWLDataPropertyAssertionAxiom(
                            policyActive,
                            policy,
                            context.policyActive()
                    )
            );

            OWLDataProperty remainingAmount =
                    factory.getOWLDataProperty(
                            iri("remainingInsuredAmount")
                    );

            OWLLiteral remainingAmountLiteral =
                    factory.getOWLLiteral(
                            context.remainingInsuredAmount().toPlainString(),
                            decimalDatatype
                    );

            manager.addAxiom(
                    ontology,
                    factory.getOWLDataPropertyAssertionAxiom(
                            remainingAmount,
                            policy,
                            remainingAmountLiteral
                    )
            );

            addDocuments(
                    ontology,
                    manager,
                    factory,
                    claim,
                    context
            );

            OWLReasoner reasoner =
                    new ReasonerFactory()
                            .createReasoner(ontology);

            reasoner.precomputeInferences(
                    InferenceType.CLASS_HIERARCHY,
                    InferenceType.CLASS_ASSERTIONS
            );

            Set<String> allTypes = new LinkedHashSet<>();

            reasoner.getTypes(claim, false)
                    .entities()
                    .map(type -> type.getIRI().toString())
                    .forEach(allTypes::add);

            String assertedType =
                    iri(resolveClaimClass(context.claimType()))
                            .toString();

            List<String> inferredTypes = allTypes.stream()
                    .filter(type -> !type.equals(assertedType))
                    .sorted()
                    .toList();

            String turtle = buildMaterializedTurtle(
                    context,
                    allTypes
            );

            reasoner.dispose();

            return new ReasonedClaimGraph(
                    turtle,
                    List.of(assertedType),
                    inferredTypes
            );
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "HermiT reasoning failed for claim "
                            + context.claimId(),
                    exception
            );
        }
    }

    private void addDocuments(
            OWLOntology ontology,
            OWLOntologyManager manager,
            OWLDataFactory factory,
            OWLNamedIndividual claim,
            EvaluationContextDto context
    ) {
        OWLObjectProperty hasDocument =
                factory.getOWLObjectProperty(
                        iri("hasDocument")
                );

        int index = 0;

        for (DocumentFactDto document : context.documents()) {
            if (!document.present()) {
                continue;
            }

            OWLNamedIndividual documentIndividual =
                    factory.getOWLNamedIndividual(
                            iri(
                                    "document/"
                                            + context.claimId()
                                            + "/"
                                            + index++
                            )
                    );

            OWLClass documentClass =
                    factory.getOWLClass(
                            iri(resolveDocumentClass(document.type()))
                    );

            manager.addAxiom(
                    ontology,
                    factory.getOWLClassAssertionAxiom(
                            documentClass,
                            documentIndividual
                    )
            );

            manager.addAxiom(
                    ontology,
                    factory.getOWLObjectPropertyAssertionAxiom(
                            hasDocument,
                            claim,
                            documentIndividual
                    )
            );
        }
    }

    private String buildMaterializedTurtle(
            EvaluationContextDto context,
            Set<String> claimTypes
    ) {
        Model model = ModelFactory.createDefaultModel();

        model.setNsPrefix("ins", NS);

        Resource claim = model.createResource(
                NS + "claim/" + context.claimId()
        );

        Resource policy = model.createResource(
                NS + "policy/" + context.policyId()
        );

        for (String type : claimTypes) {
            claim.addProperty(
                    RDF.type,
                    model.createResource(type)
            );
        }

        policy.addProperty(
                RDF.type,
                model.createResource(NS + "Policy")
        );

        claim.addProperty(
                model.createProperty(NS + "hasPolicy"),
                policy
        );

        claim.addLiteral(
                model.createProperty(NS + "claimAmount"),
                model.createTypedLiteral(
                        context.claimedAmount().toPlainString(),
                        XSDDatatype.XSDdecimal
                )
        );

        policy.addLiteral(
                model.createProperty(NS + "policyActive"),
                context.policyActive()
        );

        policy.addLiteral(
                model.createProperty(
                        NS + "remainingInsuredAmount"
                ),
                model.createTypedLiteral(
                        context.remainingInsuredAmount()
                                .toPlainString(),
                        XSDDatatype.XSDdecimal
                )
        );

        int index = 0;

        for (DocumentFactDto document : context.documents()) {
            if (!document.present()) {
                continue;
            }

            Resource documentResource =
                    model.createResource(
                            NS
                                    + "document/"
                                    + context.claimId()
                                    + "/"
                                    + index++
                    );

            documentResource.addProperty(
                    RDF.type,
                    model.createResource(
                            NS + resolveDocumentClass(document.type())
                    )
            );

            claim.addProperty(
                    model.createProperty(NS + "hasDocument"),
                    documentResource
            );
        }

        ByteArrayOutputStream output =
                new ByteArrayOutputStream();

        model.write(output, "TURTLE");

        return output.toString(StandardCharsets.UTF_8);
    }

    private String resolveClaimClass(String claimType) {
        if (claimType == null) {
            return "Claim";
        }

        return switch (claimType.toUpperCase()) {
            case "HOSPITALIZATION",
                 "HOSPITALIZATION_CLAIM" ->
                    "HospitalizationClaim";

            case "HEALTH",
                 "HEALTH_CLAIM" ->
                    "HealthClaim";

            case "MOTOR",
                 "MOTOR_CLAIM" ->
                    "MotorClaim";

            default -> "Claim";
        };
    }

    private String resolveDocumentClass(String documentType) {
        if (documentType == null) {
            return "Document";
        }

        return switch (documentType.toUpperCase()) {
            case "DISCHARGE_SUMMARY" ->
                    "DischargeSummary";

            case "INVOICE" ->
                    "Invoice";

            default -> "Document";
        };
    }

    private IRI iri(String localName) {
        return IRI.create(NS + localName);
    }
}