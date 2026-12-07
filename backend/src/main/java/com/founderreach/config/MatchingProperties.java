package com.founderreach.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "founderreach.matching.weights")
public class MatchingProperties {

    private double skill = 0.30;
    private double industry = 0.25;
    private double careerInterest = 0.20;
    private double experience = 0.15;
    private double location = 0.10;

    public double totalWeight() {
        double sum = skill + industry + careerInterest + experience + location;
        return sum > 0 ? sum : 1.0;
    }
}
