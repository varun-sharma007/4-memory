package com.example.fourmemory.api;

import com.example.fourmemory.contract.EvaluationContextDto;
import com.example.fourmemory.feedback.HumanReviewRequestDto;
import com.example.fourmemory.feedback.ReflectionService;
import com.example.fourmemory.orchestration.MemoryOrchestratorService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class DecisionController {

    private final MemoryOrchestratorService orchestrator;
    private final ReflectionService reflectionService;

    public DecisionController(
            MemoryOrchestratorService orchestrator,
            ReflectionService reflectionService
    ) {
        this.orchestrator = orchestrator;
        this.reflectionService = reflectionService;
    }

    @PostMapping("/evaluations")
    public ResponseEntity<EvaluationResponseDto> evaluate(
            @Valid @RequestBody EvaluationContextDto context
    ) {
        return ResponseEntity.ok(
                orchestrator.evaluate(context)
        );
    }

    @PostMapping("/reviews")
    public ResponseEntity<ReviewResponseDto> review(
            @Valid @RequestBody HumanReviewRequestDto request
    ) {
        return ResponseEntity.ok(
                reflectionService.review(request)
        );
    }

    @GetMapping("/metadata")
    public Map<String, Object> metadata() {
        return Map.of(
                "name", "Four-Memory Decision PoC",
                "version", "1.0.0",
                "semantic", "Jena/Fuseki + HermiT",
                "episodic", "PostgreSQL + pgvector + MPNet",
                "procedural", "Drools DMN/FEEL + DRL",
                "statistical", "Dynamic Beta Reputation",
                "fusion", "Dempster-Shafer",
                "hardConstraintPolicy", "HUMAN_REVIEW"
        );
    }
}