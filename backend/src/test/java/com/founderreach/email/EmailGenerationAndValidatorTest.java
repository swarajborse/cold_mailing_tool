package com.founderreach.email;

import com.founderreach.entity.*;
import com.founderreach.util.WordCountUtil;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EmailGenerationAndValidatorTest {

    private final RuleBasedEmailGenerationService ruleGenerator = new RuleBasedEmailGenerationService();
    private final EmailGroundingValidator validator = new EmailGroundingValidator();

    @Test
    void generatesConciseHumanColdEmailWithinTargetWordCount() {
        EmailGenerationContext ctx = buildSampleContext();

        GeneratedEmailResult generated = ruleGenerator.generate(ctx);
        EmailGroundingValidator.ValidationResult validated =
                validator.validate(generated.subject(), generated.body(), ctx);

        assertThat(generated.generationMode()).isEqualTo(GenerationMode.RULE_BASED);
        assertThat(validated.groundingVerified()).isTrue();
        assertThat(validated.wordCount()).isBetween(70, 150);
        assertThat(validated.cleanedSubject()).contains("SigNoz");
        assertThat(validated.cleanedBody())
                .contains("Hi Pranay")
                .contains("SigNoz")
                .contains("Java")
                .contains("Arjun Mehta");
        assertThat(validated.cleanedBody().toLowerCase()).doesNotContain("i hope this email finds you well");
    }

    @Test
    void validatorStripsClichesAndFlagsHallucinatedSharedClaims() {
        EmailGenerationContext ctx = buildSampleContext();
        String hallucinatedBody = "I hope this email finds you well. Hi Pranay, as a fellow alumnus who also worked at Google, "
                + "I noticed SigNoz is a revolutionary game-changer in observability. I would love to connect over a quick call soon to explore opportunities at SigNoz. Best, Arjun Mehta.";

        EmailGroundingValidator.ValidationResult result =
                validator.validate("Hello", hallucinatedBody, ctx);

        assertThat(result.groundingVerified()).isFalse();
        assertThat(result.cleanedBody().toLowerCase()).doesNotContain("hope this email finds you well");
        assertThat(result.cleanedBody().toLowerCase()).doesNotContain("game-changer");
        assertThat(result.notes()).contains("fellow alumnus");
    }

    @Test
    void wordCounterHandlesMultipleWhitespace() {
        assertThat(WordCountUtil.countWords("Hello   world\n\nfrom   FounderReach")).isEqualTo(4);
        assertThat(WordCountUtil.countWords("   ")).isZero();
    }

    private EmailGenerationContext buildSampleContext() {
        UserProfile profile = new UserProfile();
        profile.setFullName("Arjun Mehta");
        profile.setEmail("arjun@example.com");

        Skill s1 = new Skill();
        s1.setName("Java");
        Skill s2 = new Skill();
        s2.setName("Spring Boot");
        profile.getSkills().add(s1);
        profile.getSkills().add(s2);

        Experience exp = new Experience();
        exp.setOrganization("CloudScale");
        exp.setRoleTitle("Backend Engineering Intern");
        profile.getExperiences().add(exp);

        Project proj = new Project();
        proj.setTitle("TracePulse");
        proj.setTechStack("Java, OpenTelemetry");
        profile.getProjects().add(proj);

        Startup startup = new Startup();
        startup.setName("SigNoz");
        startup.setIndustry("Developer Tools & Observability");
        startup.setDescription("Open-source application performance monitoring and observability platform built on OpenTelemetry.");

        Founder founder = new Founder();
        founder.setStartup(startup);
        founder.setName("Pranay Prateek");
        founder.setRole("Co-Founder & CEO");
        founder.setBackground("Co-founder leading product strategy and open-source community at SigNoz");

        return new EmailGenerationContext(profile, startup, founder, null, OutreachPurpose.INTERNSHIP, null);
    }
}
