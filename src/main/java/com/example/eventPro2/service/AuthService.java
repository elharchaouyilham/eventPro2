package com.example.eventPro2.service;

import com.example.eventPro2.dto.AuthResponseDto;
import com.example.eventPro2.dto.LoginRequestDto;
import com.example.eventPro2.dto.RefreshRequestDto;
import com.example.eventPro2.dto.RegisterRequestDto;
import com.example.eventPro2.entity.Administrator;
import com.example.eventPro2.entity.Client;
import com.example.eventPro2.entity.ControlAgent;
import com.example.eventPro2.entity.Organizer;
import com.example.eventPro2.entity.RefreshToken;
import com.example.eventPro2.entity.User;
import com.example.eventPro2.enums.UserRole;
import com.example.eventPro2.exception.InvalidTokenException;
import com.example.eventPro2.repository.RefreshTokenRepository;
import com.example.eventPro2.repository.UserRepository;
import com.example.eventPro2.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;

@Service
public class AuthService {

    private static final String TOKEN_TYPE = "Bearer";

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponseDto register(RegisterRequestDto request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Cet email est déjà utilisé.");
        }

        User user = createUser(request);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        User saved = userRepository.save(user);
        return issueTokens(saved.getEmail(), saved.getRole());
    }

    public AuthResponseDto login(LoginRequestDto request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new InvalidTokenException("Identifiants invalides."));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new InvalidTokenException("Identifiants invalides.");
        }
        return issueTokens(user.getEmail(), user.getRole());
    }

    /** Rotates the refresh token: the presented one is revoked and a new pair is issued. */
    @Transactional
    public AuthResponseDto refresh(RefreshRequestDto request) {
        String rawToken = request.getRefreshToken();
        String hash = hash(rawToken);

        RefreshToken stored = refreshTokenRepository.findByTokenHashForUpdate(hash)
                .orElseThrow(() -> new InvalidTokenException("Refresh token invalide."));

        if (stored.isRevoked() || stored.getExpiresAt().isBefore(Instant.now())
                || !jwtService.isTokenValid(rawToken) || !jwtService.isRefreshToken(rawToken)) {
            throw new InvalidTokenException("Refresh token invalide, expiré ou déjà utilisé.");
        }

        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        User user = userRepository.findByEmail(stored.getEmail())
                .orElseThrow(() -> new InvalidTokenException("Utilisateur introuvable."));
        return issueTokens(user.getEmail(), user.getRole());
    }

    @Transactional
    public void logout(String email) {
        refreshTokenRepository.deleteByEmail(email);
    }

    private AuthResponseDto issueTokens(String email, UserRole role) {
        String accessToken = jwtService.generateAccessToken(email, role);
        String refreshToken = jwtService.generateRefreshToken(email);

        RefreshToken entity = new RefreshToken(
                hash(refreshToken),
                email,
                Instant.now().plusMillis(jwtService.getRefreshTokenExpirationMs()));
        refreshTokenRepository.save(entity);

        return new AuthResponseDto(
                accessToken,
                refreshToken,
                TOKEN_TYPE,
                jwtService.getAccessTokenExpirationMs() / 1000);
    }

    private static User createUser(RegisterRequestDto request) {
        User user = switch (request.getRole()) {
            case CLIENT -> new Client();
            case ORGANISATEUR -> new Organizer();
            case AGENT -> new ControlAgent();
            case ADMIN -> new Administrator();
        };
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setRole(request.getRole());
        return user;
    }

    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }
}
