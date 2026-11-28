package com.capitec.auth.service;

import com.capitec.auth.dto.AuthTokenResponse;
import com.capitec.auth.dto.LoginRequest;
import com.capitec.auth.dto.RegisterRequest;
import com.capitec.auth.dto.UserProfileResponse;
import com.capitec.auth.exception.AuthConflictException;
import com.capitec.auth.exception.InvalidCredentialsException;
import com.capitec.auth.model.UserEntity;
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

	private static final String CUSTOMER_AUTHORITY = "ROLE_CUSTOMER";
	private static final String CUSTOMER_ROLE = "CUSTOMER";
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
	public AuthTokenResponse register(RegisterRequest request) {
		String username = request.username().trim();
		String email = request.email().trim().toLowerCase(Locale.ROOT);
		String fullName = request.fullName().trim();

		if (userRepository.existsByUsername(username)) {
			throw new AuthConflictException("username", "Username is already taken.");
		}
		if (userRepository.existsByEmail(email)) {
			throw new AuthConflictException("email", "Email is already registered.");
		}

		UUID userId = UUID.randomUUID();
		Long customerSequence = userRepository.nextCustomerSequence();
		String customerId = String.format(Locale.ROOT, "CUST-%08d", customerSequence);
		String passwordHash = passwordEncoder.encode(request.password());

		UserEntity user = UserEntity.builder()
				.id(userId)
				.username(username)
				.passwordHash(passwordHash)
				.fullName(fullName)
				.email(email)
				.customerId(customerId)
				.active(true)
				.roles(new HashSet<>(Set.of(CUSTOMER_ROLE)))
				.build();
		userRepository.save(user);

		return createAuthToken(toProfile(user));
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

	private UserProfileResponse toProfile(UserEntity user) {
		return new UserProfileResponse(
				user.getId(),
				user.getUsername(),
				user.getEmail(),
				user.getFullName(),
				user.getCustomerId(),
				toAuthorities(user.getRoles().stream().toList()));
	}

	private List<String> toAuthorities(List<String> roles) {
		return roles.stream()
				.map(role -> role.startsWith("ROLE_") ? role : "ROLE_" + role)
				.toList();
	}

	private AuthTokenResponse createAuthToken(UserProfileResponse profile) {
		Instant now = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.subject(profile.id().toString())
				.issuedAt(now)
				.expiresAt(now.plus(TOKEN_LIFETIME))
				.claim("username", profile.username())
				.claim("email", profile.email())
				.claim("customer_id", profile.customerId())
				.claim("roles", profile.roles())
				.build();
		JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256)
				.keyId(rsaSigningKey.getKeyID())
				.build();
		String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
		return new AuthTokenResponse(accessToken, "Bearer", TOKEN_LIFETIME.toSeconds(), profile);
	}
}
