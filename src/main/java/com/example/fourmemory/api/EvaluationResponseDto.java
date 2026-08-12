package com.example.fourmemory.api;

import com.example.fourmemory.contract.MemoryEnvelope;
import com.example.fourmemory.episodic.EpisodicResultDto;
import com.example.fourmemory.fusion.FusionDecisionDto;
import com.example.fourmemory.procedural.ProceduralResultDto;
import com.example.fourmemory.semantic.SemanticResultDto;
import com.example.fourmemory.statistical.StatisticalResultDto;

public record EvaluationResponseDto(
        MemoryEnvelope<SemanticResultDto> semantic,
        MemoryEnvelope<EpisodicResultDto> episodic,
        MemoryEnvelope<StatisticalResultDto> statistical,
        MemoryEnvelope<ProceduralResultDto> procedural,
        FusionDecisionDto decision,
        String explanation
) {
}