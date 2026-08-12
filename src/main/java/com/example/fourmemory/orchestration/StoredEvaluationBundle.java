package com.example.fourmemory.orchestration;

import com.example.fourmemory.api.EvaluationResponseDto;
import com.example.fourmemory.contract.EvaluationContextDto;
import com.example.fourmemory.fusion.FusionInputDto;

public record StoredEvaluationBundle(
        EvaluationContextDto context,
        FusionInputDto fusionInput,
        EvaluationResponseDto response
) {
}