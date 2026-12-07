package com.founderreach.controller;

import com.founderreach.config.AppProperties;
import com.founderreach.config.MatchingProperties;
import com.founderreach.dto.ApiResponse;
import com.founderreach.dto.SettingsDtos;
import com.founderreach.email.OllamaEmailGenerationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/settings")
@RequiredArgsConstructor
@Tag(name = "Settings", description = "Non-secret runtime configuration, matching weights, and AI/safety status")
public class SettingsController {

    private final AppProperties appProperties;
    private final MatchingProperties matchingProperties;
    private final OllamaEmailGenerationService ollamaService;

    @GetMapping("/runtime")
    @Operation(summary = "Get non-secret runtime AI, SMTP, matching weight, and safety settings")
    public ApiResponse<SettingsDtos.RuntimeSettingsResponse> getRuntimeSettings() {
        Map<String, Double> weights = new LinkedHashMap<>();
        weights.put("skill", matchingProperties.getSkill());
        weights.put("industry", matchingProperties.getIndustry());
        weights.put("careerInterest", matchingProperties.getCareerInterest());
        weights.put("experience", matchingProperties.getExperience());
        weights.put("location", matchingProperties.getLocation());

        boolean ollamaEnabled = appProperties.getAi().getOllama().isEnabled();
        boolean ollamaAvailable = ollamaEnabled && ollamaService.isAvailable();

        return ApiResponse.ok(new SettingsDtos.RuntimeSettingsResponse(
                appProperties.getSafety().getTestEmail(),
                appProperties.getSafety().isSmtpEnabled(),
                ollamaEnabled,
                ollamaAvailable,
                appProperties.getAi().getOllama().getBaseUrl(),
                appProperties.getAi().getOllama().getModel(),
                weights,
                "Safety guard active: bulk sending is disabled and test-send strictly allows only TEST_EMAIL."
        ));
    }
}
