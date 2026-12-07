package com.founderreach.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "founderreach")
public class AppProperties {

    private Security security = new Security();
    private Safety safety = new Safety();
    private Ai ai = new Ai();
    private Seed seed = new Seed();

    @Getter
    @Setter
    public static class Security {
        private String jwtSecret;
        private long jwtExpirationMs = 86400000L;
        private String corsAllowedOrigins = "http://localhost:5173";
    }

    @Getter
    @Setter
    public static class Safety {
        private String testEmail;
        private boolean smtpEnabled = false;
        private String smtpFrom = "no-reply@founderreach.local";
    }

    @Getter
    @Setter
    public static class Ai {
        private Ollama ollama = new Ollama();

        @Getter
        @Setter
        public static class Ollama {
            private boolean enabled = false;
            private String baseUrl = "http://localhost:11434";
            private String model = "llama3.2:3b";
            private int timeoutMs = 8000;
        }
    }

    @Getter
    @Setter
    public static class Seed {
        private boolean enabled = true;
        private String csvPath = "classpath:seed/indian_startups_seed.csv";
    }
}
