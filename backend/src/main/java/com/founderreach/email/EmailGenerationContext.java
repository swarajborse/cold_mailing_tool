package com.founderreach.email;

import com.founderreach.dto.StartupDtos;
import com.founderreach.entity.*;

import java.util.List;

public record EmailGenerationContext(
        UserProfile profile,
        Startup startup,
        Founder founder,
        StartupDtos.MatchBreakdownDto match,
        OutreachPurpose purpose,
        String customFocusNote
) {
}
