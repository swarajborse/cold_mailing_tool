package com.founderreach.email;

import com.founderreach.entity.GenerationMode;

import java.util.List;

public record GeneratedEmailResult(
        String subject,
        String body,
        GenerationMode generationMode,
        String modelName,
        List<String> personalizationSignals
) {
}
