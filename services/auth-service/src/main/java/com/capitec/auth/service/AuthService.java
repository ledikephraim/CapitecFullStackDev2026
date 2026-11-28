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
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class AuthService {

	private static final Duration TOKEN_LIFETIME = Duration.ofMinutes(15);

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtEncoder jwtEncoder;
	private final RSAKey rsaSigningKey;

	public AuthService(
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			JwtEncoder jwtEncoder,
			RSAKey rsaSigningKey) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtEncoder = jwtEncoder;
		this.rsaSigningKey = rsaSigningKey;
	}

	@Transactional
	public UserProfileResponse register(RegisterRequest request) {
		UserEntity user = createUser(
				request.username(),
				request.email(),
				request.password(),
				request.fullName(),
				request.role());
		return toProfile(user);
	}

	public AuthTokenResponse login(LoginRequest request) {
		Optional<UserEntity> account = userRepository.findByUsername(request.username().trim());
		if (account.isEmpty()) {
			throw new InvalidCredentialsException();
		}

		UserEntity user = account.get();
		boolean passwordMatches = passwordEncoder.matches(request.password(), user.getPasswordHash());
		if (!passwordMatches || !user.isActive()) {
			throw new InvalidCredentialsException();
		}

		return createAuthToken(toProfile(user));
	}

	private UserEntity createUser(
			String requestedUsername,
			String requestedEmail,
			String requestedPassword,
			String requestedFullName,
			UserRole role) {
		String username = requestedUsername.trim();
		String email = requestedEmail.trim().toLowerCase(Locale.ROOT);

		if (userRepository.existsByUsername(username)) {
			throw new AuthConflictException("username", "Username is already taken.");
		}
		if (userRepository.existsByEmail(email)) {
			throw new AuthConflictException("email", "Email is already registered.");
		}

		UserEntity user = UserEntity.builder()
				.id(UUID.randomUUID())
				.username(username)
				.passwordHash(passwordEncoder.encode(requestedPassword))
				.fullName(requestedFullName.trim())
				.email(email)
				.active(true)
				.roles(new HashSet<>(Set.of(role)))
				.build();
		userRepository.save(user);
		return user;
	}

	private UserProfileResponse toProfile(UserEntity user) {
		return new UserProfileResponse(
				user.getId(),
				user.getUsername(),
				user.getEmail(),
				user.getFullName(),
				toAuthorities(user.getRoles().stream().map(UserRole::name).toList()));
	}

	private List<String> toAuthorities(List<String> roles) {
		return roles.stream()
				.map(role -> role.startsWith("ROLE_") ? role : "ROLE_" + role)
				.toList();
	}

	private AuthTokenResponse createAuthToken(UserProfileResponse profile) {
		Instant now = Instant.now();
		JwtClaimsSet.Builder claimsBuilder = JwtClaimsSet.builder()
				.subject(profile.id().toString())
				.issuedAt(now)
				.expiresAt(now.plus(TOKEN_LIFETIME))
				.claim("username", profile.username())
				.claim("email", profile.email());
		JwtClaimsSet claims = claimsBuilder
				.claim("roles", profile.roles())
				.build();
		JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256)
				.keyId(rsaSigningKey.getKeyID())
				.build();
		String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
		return new AuthTokenResponse(accessToken, "Bearer", TOKEN_LIFETIME.toSeconds(), profile);
	}
}
