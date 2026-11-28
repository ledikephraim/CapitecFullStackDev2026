package com.capitec.auth.service;

import com.capitec.auth.dto.AuthTokenResponse;
import com.capitec.auth.dto.LoginRequest;
import com.capitec.auth.dto.RegisterRequest;
import com.capitec.auth.dto.UserProfileResponse;
import com.capitec.auth.exception.AuthConflictException;
import com.capitec.auth.exception.InvalidCredentialsException;
import com.capitec.auth.model.UserEntity;
import com.capitec.auth.model.UserRole;
import com.capitec.auth.repo.UserRepository;
import com.nimbusds.jose.jwk.RSAKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceTests {

	private final UserRepository userRepository = mock(UserRepository.class);
	private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
	private final JwtEncoder jwtEncoder = mock(JwtEncoder.class);
	private final RSAKey rsaSigningKey = mock(RSAKey.class);
	private final Jwt jwt = mock(Jwt.class);

	private AuthService authService;

	@BeforeEach
	void setUp() {
		authService = new AuthService(userRepository, passwordEncoder, jwtEncoder, rsaSigningKey);
		when(rsaSigningKey.getKeyID()).thenReturn("test-key");
		when(jwt.getTokenValue()).thenReturn("signed.jwt.token");
		when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(jwt);
	}

	@Test
	void registersRequestedRoleAndReturnsProfileWithoutToken() {
		when(userRepository.existsByUsername("alice")).thenReturn(false);
		when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
		when(passwordEncoder.encode("password123")).thenReturn("bcrypt-hash");

		UserProfileResponse response = authService.register(
				new RegisterRequest("alice", "Alice@Example.com", "password123", "Alice User", UserRole.CUSTOMER));

		ArgumentCaptor<UserEntity> user = ArgumentCaptor.forClass(UserEntity.class);
		verify(userRepository).save(user.capture());
		assertEquals("alice", user.getValue().getUsername());
		assertEquals("bcrypt-hash", user.getValue().getPasswordHash());
		assertEquals("Alice User", user.getValue().getFullName());
		assertEquals("alice@example.com", user.getValue().getEmail());
		assertEquals(Set.of(UserRole.CUSTOMER), user.getValue().getRoles());
		org.junit.jupiter.api.Assertions.assertTrue(user.getValue().isActive());
		assertEquals(List.of("ROLE_CUSTOMER"), response.roles());
		verify(jwtEncoder, never()).encode(any(JwtEncoderParameters.class));
	}

	@Test
	void roleAwareRegistrationStoresRequestedAgentRole() {
		when(userRepository.existsByUsername("agent.one")).thenReturn(false);
		when(userRepository.existsByEmail("agent.one@example.com")).thenReturn(false);
		when(passwordEncoder.encode("password123")).thenReturn("bcrypt-hash");

		UserProfileResponse profile = authService.register(
				new RegisterRequest(
						"agent.one",
						"agent.one@example.com",
						"password123",
						"Agent One",
						UserRole.AGENT));

		ArgumentCaptor<UserEntity> user = ArgumentCaptor.forClass(UserEntity.class);
		verify(userRepository).save(user.capture());
		assertEquals(Set.of(UserRole.AGENT), user.getValue().getRoles());
		assertEquals(List.of("ROLE_AGENT"), profile.roles());
	}

	@Test
	void logsInActiveUserWithCorrectPasswordAndReturnsProfile() {
		UUID userId = UUID.randomUUID();
		UserEntity account = userEntity(userId, true);
		when(userRepository.findByUsername("alice")).thenReturn(Optional.of(account));
		when(passwordEncoder.matches("password123", account.getPasswordHash())).thenReturn(true);

		AuthTokenResponse response = authService.login(new LoginRequest("alice", "password123"));

		assertEquals("signed.jwt.token", response.accessToken());
		assertEquals(userId, response.user().id());
		assertEquals(List.of("ROLE_CUSTOMER"), response.user().roles());
		verify(passwordEncoder).matches("password123", "bcrypt-hash");
	}

	@Test
	void rejectsInvalidPassword() {
		UserEntity account = userEntity(UUID.randomUUID(), true);
		when(userRepository.findByUsername("alice")).thenReturn(Optional.of(account));
		when(passwordEncoder.matches("wrong-password", account.getPasswordHash())).thenReturn(false);

		assertThrows(
				InvalidCredentialsException.class,
				() -> authService.login(new LoginRequest("alice", "wrong-password")));
	}

	@Test
	void rejectsInactiveAccountEvenWhenPasswordMatches() {
		UserEntity account = userEntity(UUID.randomUUID(), false);
		when(userRepository.findByUsername("alice")).thenReturn(Optional.of(account));
		when(passwordEncoder.matches("password123", account.getPasswordHash())).thenReturn(true);

		assertThrows(
				InvalidCredentialsException.class,
				() -> authService.login(new LoginRequest("alice", "password123")));
	}

	@Test
	void rejectsExistingUsernameBeforeHashingOrInserting() {
		when(userRepository.existsByUsername("alice")).thenReturn(true);

		AuthConflictException exception = assertThrows(
				AuthConflictException.class,
				() -> authService.register(
						new RegisterRequest(
								"alice",
								"alice@example.com",
								"password123",
								"Alice User",
								UserRole.CUSTOMER)));

		assertEquals("username", exception.getField());
		verify(passwordEncoder, never()).encode(anyString());
		verify(userRepository, never()).save(any(UserEntity.class));
	}

	private UserEntity userEntity(UUID userId, boolean active) {
		return UserEntity.builder()
				.id(userId)
				.username("alice")
				.passwordHash("bcrypt-hash")
				.fullName("Alice User")
				.email("alice@example.com")
				.active(active)
				.roles(new java.util.HashSet<>(Set.of(UserRole.CUSTOMER)))
				.build();
	}
}
