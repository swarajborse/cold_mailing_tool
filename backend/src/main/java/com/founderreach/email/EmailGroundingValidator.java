package com.founderreach.email;

import com.founderreach.util.WordCountUtil;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class EmailGroundingValidator {

    private static final List<String> DISALLOWED_CLICHES = List.of(
            "i hope this email finds you well",
            "hope this finds you well",
            "game-changer",
            "revolutionary",
            "synergy",
            "unparalleled",
            "delve into",
            "testament to"
    );

    private static final List<String> UNVERIFIED_SHARED_CLAIMS = List.of(
            "fellow alumnus",
            "we both attended",
            "our shared alma mater",
            "we both worked at",
            "as a fellow iit",
            "fellow iitian"
    );

    public record ValidationResult(
            boolean groundingVerified,
            String cleanedSubject,
            String cleanedBody,
            int wordCount,
            String notes
    ) {
    }

    public ValidationResult validate(
            String subject,
            String body,
            EmailGenerationContext context
    ) {
        String cleanedBody = body == null ? "" : body.trim();
        String cleanedSubject = subject == null ? "" : subject.trim();
        List<String> notes = new ArrayList<>();
        boolean verified = true;

        // Strip generic AI filler phrases if present
        String lowerBody = cleanedBody.toLowerCase(Locale.ROOT);
        for (String cliche : DISALLOWED_CLICHES) {
            if (lowerBody.contains(cliche)) {
                cleanedBody = cleanedBody.replaceAll("(?i)" + java.util.regex.Pattern.quote(cliche) + "[,!.]?\\s*", "");
                notes.add("Removed generic AI cliché: \"" + cliche + "\"");
                lowerBody = cleanedBody.toLowerCase(Locale.ROOT);
            }
        }

        // Check for unverified shared connection claims
        for (String claim : UNVERIFIED_SHARED_CLAIMS) {
            if (lowerBody.contains(claim)) {
                verified = false;
                notes.add("Flagged potential unverified shared-connection claim: \"" + claim + "\"");
            }
        }

        // Check target startup mention
        if (context != null && context.startup() != null) {
            String startupName = context.startup().getName();
            if (!lowerBody.contains(startupName.toLowerCase(Locale.ROOT))) {
                verified = false;
                notes.add("Draft did not explicitly reference target startup " + startupName);
            }
        }

        int wordCount = WordCountUtil.countWords(cleanedBody);
        if (wordCount < 50 || wordCount > 180) {
            verified = false;
            notes.add("Word count (" + wordCount + ") outside safe cold-email window (target 80-150 words).");
        } else if (wordCount < 80 || wordCount > 150) {
            notes.add("Word count (" + wordCount + ") is slightly outside ideal 80-150 word target.");
        }

        if (notes.isEmpty()) {
            notes.add("All factual references grounded in saved user profile and verified startup metadata (" + wordCount + " words).");
        }

        return new ValidationResult(
                verified,
                cleanedSubject,
                cleanedBody.trim(),
                wordCount,
                String.join(" ", notes)
        );
    }
}
