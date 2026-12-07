package com.founderreach.service;

import com.founderreach.dto.AuthDtos;
import com.founderreach.entity.User;
import com.founderreach.entity.UserProfile;
import com.founderreach.exception.DuplicateResourceException;
import com.founderreach.repository.UserProfileRepository;
import com.founderreach.repository.UserRepository;
import com.founderreach.security.JwtService;
import com.founderreach.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final ProfileService profileService;

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email already exists.");
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole("USER");
        User savedUser = userRepository.save(user);

        UserProfile profile = new UserProfile();
        profile.setUser(savedUser);
        profile.setFullName(savedUser.getFullName());
        profile.setEmail(savedUser.getEmail());
        profile.setOnboardingCompleted(false);
        profile.setCompletenessScore(profileService.computeCompleteness(profile).score());
        profileRepository.save(profile);

        String token = jwtService.generateToken(new UserPrincipal(savedUser));
        return new AuthDtos.AuthResponse(
                token,
                "Bearer",
                savedUser.getId(),
                savedUser.getFullName(),
                savedUser.getEmail(),
                false
        );
    }

    @Transactional(readOnly = true)
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
        );

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow();
        UserProfile profile = profileRepository.findByUserId(user.getId()).orElse(null);
        boolean onboardingCompleted = profile != null && Boolean.TRUE.equals(profile.getOnboardingCompleted());
        String token = jwtService.generateToken(new UserPrincipal(user));

        return new AuthDtos.AuthResponse(
                token,
                "Bearer",
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                onboardingCompleted
        );
    }
}
