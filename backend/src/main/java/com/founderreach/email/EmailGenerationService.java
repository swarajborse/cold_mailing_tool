package com.founderreach.email;

import com.founderreach.entity.GenerationMode;

public interface EmailGenerationService {
    GeneratedEmailResult generate(EmailGenerationContext context);
    GenerationMode mode();
    boolean isAvailable();
}
