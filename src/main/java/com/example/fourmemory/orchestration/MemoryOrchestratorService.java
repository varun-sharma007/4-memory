package com.example.fourmemory.orchestration;

import com.example.fourmemory.api.EvaluationResponseDto;
import com.example.fourmemory.contract.EvaluationContextDto;
import com.example.fourmemory.contract.MemoryEnvelope;
import com.example.fourmemory.episodic.EpisodicMemoryService;
import com.example.fourmemory.episodic.EpisodicResultDto;
import com.example.fourmemory.explanation.ExplanationService;
import com.example.fourmemory.fusion.*;
import com.example.fourmemory.procedural.ProceduralMemoryService;
import com.example.fourmemory.procedural.ProceduralResultDto;
import com.example.fourmemory.semantic.SemanticMemoryService;
import com.example.fourmemory.semantic.SemanticResultDto;
import com.example.fourmemory.statistical.StatisticalMemoryService;
import com.example.fourmemory.statistical.StatisticalResultDto;
import org.springframework.stereotype.Service;

@Service
public class MemoryOrchestratorService {

    private final SemanticMemoryService semanticMemory;
    private final EpisodicMemoryService episodicMemory;
    private final StatisticalMemoryService statisticalMemory;
    private final ProceduralMemoryService proceduralMemory;
    private final MemoryResultAssembler assembler;
    private final DecisionFusionService fusionService;
    private final FusionDecisionRepository fusionRepository;
    private final ExplanationService explanationService;
    private final EvaluationBundleRepository bundleRepository;

    public MemoryOrchestratorService(
            SemanticMemoryService semanticMemory,
            EpisodicMemoryService episodicMemory,
            StatisticalMemoryService statisticalMemory,
            ProceduralMemoryService proceduralMemory,
            MemoryResultAssembler assembler,
            DecisionFusionService fusionService,
            FusionDecisionRepository fusionRepository,
            ExplanationService explanationService,
            EvaluationBundleRepository bundleRepository
    ) {
        this.semanticMemory = semanticMemory;
        this.episodicMemory = episodicMemory;
        this.statisticalMemory = statisticalMemory;
        this.proceduralMemory = proceduralMemory;
        this.assembler = assembler;
        this.fusionService = fusionService;
        this.fusionRepository = fusionRepository;
        this.explanationService = explanationService;
        this.bundleRepository = bundleRepository;
    }

    public EvaluationResponseDto evaluate(
            EvaluationContextDto context
    ) {
        var existing =
                bundleRepository.findCompletedByRequestId(
                        context.requestId()
                );

        if (existing.isPresent()) {
            return existing.get();
        }

        bundleRepository.start(context);

        try {
            MemoryEnvelope<SemanticResultDto> semantic =
                    semanticMemory.evaluate(context);

            MemoryEnvelope<EpisodicResultDto> episodic =
                    episodicMemory.retrieve(context);

            MemoryEnvelope<StatisticalResultDto> statistical =
                    statisticalMemory.getTrust(context);

            MemoryEnvelope<ProceduralResultDto> procedural =
                    proceduralMemory.evaluate(
                            context,
                            semantic,
                            episodic
                    );

            FusionInputDto fusionInput =
                    assembler.assemble(
                            context,
                            semantic,
                            episodic,
                            procedural,
                            statistical
                    );

            FusionDecisionDto decision =
                    fusionService.decide(
                            fusionInput,
                            procedural.result(),
                            statistical.result()
                    );

            fusionRepository.save(
                    decision,
                    fusionInput
            );

            String explanation =
                    explanationService.explain(decision);

            EvaluationResponseDto response =
                    new EvaluationResponseDto(
                            semantic,
                            episodic,
                            statistical,
                            procedural,
                            decision,
                            explanation
                    );

            bundleRepository.complete(
                    context,
                    semantic,
                    episodic,
                    statistical,
                    procedural,
                    fusionInput,
                    decision,
                    explanation
            );

            return response;
        } catch (RuntimeException exception) {
            bundleRepository.fail(
                    context.requestId(),
                    exception.getMessage()
            );

            throw exception;
        }
    }
}