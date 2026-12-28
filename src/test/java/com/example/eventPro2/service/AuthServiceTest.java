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
import com.example.eventPro2.security.JwtProperties;
import com.example.eventPro2.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("test-only-fictional-secret-change-me-0123456789abcdef");
        jwtService = new JwtService(properties);
        authService = new AuthService(userRepository, refreshTokenRepository, passwordEncoder, jwtService);
    }

    @Test
    void registerCreeUnClientEtRetourneDesTokens() {
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password@123")).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AuthResponseDto response = authService.register(
                new RegisterRequestDto("Alice", "alice@example.com", "Password@123", UserRole.CLIENT));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();
        assertInstanceOf(Client.class, saved);
        assertEquals("alice@example.com", saved.getEmail());
        assertEquals("encoded", saved.getPassword());
        assertEquals(UserRole.CLIENT, saved.getRole());

        assertEquals("Bearer", response.getTokenType());
        assertEquals(900L, response.getExpiresIn());
        assertEquals("alice@example.com", jwtService.extractEmail(response.getAccessToken()));
        assertTrue(jwtService.isRefreshToken(response.getRefreshToken()));
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void registerCreeLaClasseConcreteCorrespondantAuRole() {
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertInstanceOf(Client.class, registerAndCapture(UserRole.CLIENT, "c@example.com"));
        assertInstanceOf(Organizer.class, registerAndCapture(UserRole.ORGANISATEUR, "o@example.com"));
        assertInstanceOf(ControlAgent.class, registerAndCapture(UserRole.AGENT, "a@example.com"));
        assertInstanceOf(Administrator.class, registerAndCapture(UserRole.ADMIN, "d@example.com"));
    }

    @Test
    void registerRefuseUnEmailDejaUtilise() {
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> authService.register(
                new RegisterRequestDto("Alice", "alice@example.com", "Password@123", UserRole.CLIENT)));
        verify(userRepository, never()).save(any());
    }

    @Test
    void loginAccepteDesIdentifiantsValides() {
        User user = user("client@example.com", "encoded", UserRole.CLIENT);
        when(userRepository.findByEmail("client@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Password@123", "encoded")).thenReturn(true);

        AuthResponseDto response = authService.login(
                new LoginRequestDto("client@example.com", "Password@123"));

        assertNotNull(response.getAccessToken());
        assertEquals("client@example.com", jwtService.extractEmail(response.getAccessToken()));
        assertEquals(UserRole.CLIENT, jwtService.extractRole(response.getAccessToken()));
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void loginRefuseUnMauvaisMotDePasse() {
        when(userRepository.findByEmail("client@example.com"))
                .thenReturn(Optional.of(user("client@example.com", "encoded", UserRole.CLIENT)));
        when(passwordEncoder.matches("wrong", "encoded")).thenReturn(false);

        assertThrows(InvalidTokenException.class, () -> authService.login(
                new LoginRequestDto("client@example.com", "wrong")));
        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void loginRefuseUnUtilisateurInconnu() {
        when(userRepository.findByEmail("intrus@example.com")).thenReturn(Optional.empty());

        assertThrows(InvalidTokenException.class, () -> authService.login(
                new LoginRequestDto("intrus@example.com", "Password@123")));
    }

    @Test
    void refreshFaitTournerLeToken() {
        String rawRefresh = jwtService.generateRefreshToken("client@example.com");
        RefreshToken stored = new RefreshToken(
                hash(rawRefresh), "client@example.com", Instant.now().plusSeconds(3_600));
        when(refreshTokenRepository.findByTokenHashForUpdate(hash(rawRefresh))).thenReturn(Optional.of(stored));
        when(userRepository.findByEmail("client@example.com"))
                .thenReturn(Optional.of(user("client@example.com", "encoded", UserRole.CLIENT)));

        AuthResponseDto response = authService.refresh(new RefreshRequestDto(rawRefresh));

        assertTrue(stored.isRevoked());
        verify(refreshTokenRepository).save(stored);
        assertNotEquals(rawRefresh, response.getRefreshToken());
        assertEquals("client@example.com", jwtService.extractEmail(response.getAccessToken()));
        verify(refreshTokenRepository, times(2)).save(any(RefreshToken.class));
    }

    @Test
    void refreshRefuseUnTokenInconnu() {
        when(refreshTokenRepository.findByTokenHashForUpdate(anyString())).thenReturn(Optional.empty());

        assertThrows(InvalidTokenException.class, () -> authService.refresh(
                new RefreshRequestDto(jwtService.generateRefreshToken("client@example.com"))));
    }

    @Test
    void refreshRefuseUnTokenRevoque() {
        String rawRefresh = jwtService.generateRefreshToken("client@example.com");
        RefreshToken stored = new RefreshToken(
                hash(rawRefresh), "client@example.com", Instant.now().plusSeconds(3_600));
        stored.setRevoked(true);
        when(refreshTokenRepository.findByTokenHashForUpdate(hash(rawRefresh))).thenReturn(Optional.of(stored));

        assertThrows(InvalidTokenException.class, () -> authService.refresh(
                new RefreshRequestDto(rawRefresh)));
    }

    @Test
    void refreshRefuseUnTokenExpire() {
        String rawRefresh = jwtService.generateRefreshToken("client@example.com");
        RefreshToken stored = new RefreshToken(
                hash(rawRefresh), "client@example.com", Instant.now().minusSeconds(1));
        when(refreshTokenRepository.findByTokenHashForUpdate(hash(rawRefresh))).thenReturn(Optional.of(stored));

        assertThrows(InvalidTokenException.class, () -> authService.refresh(
                new RefreshRequestDto(rawRefresh)));
    }

    @Test
    void logoutSupprimeLesTokensDeLUtilisateur() {
        authService.logout("client@example.com");

        verify(refreshTokenRepository).deleteByEmail(eq("client@example.com"));
    }

    private User registerAndCapture(UserRole role, String email) {
        authService.register(new RegisterRequestDto("Name", email, "Password@123", role));
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository, atLeastOnce()).save(captor.capture());
        return captor.getAllValues().get(captor.getAllValues().size() - 1);
    }

    private static User user(String email, String password, UserRole role) {
        User user = new Client();
        user.setEmail(email);
        user.setName("Name");
        user.setPassword(password);
        user.setRole(role);
        return user;
    }

    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
