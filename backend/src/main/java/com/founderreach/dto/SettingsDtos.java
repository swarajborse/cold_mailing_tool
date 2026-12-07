package com.founderreach.dto;

import java.util.Map;

public final class SettingsDtos {

    private SettingsDtos() {
    }

    public record RuntimeSettingsResponse(
            String testEmailConfigured,
            boolean smtpEnabled,
            boolean ollamaEnabled,
            boolean ollamaAvailable,
            String ollamaBaseUrl,
            String ollamaModel,
            Map<String, Double> matchingWeights,
            String safetyNotice
    ) {
    }
}
