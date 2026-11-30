package com.capitec.auth.controller;

import com.capitec.auth.dto.AuthTokenResponse;
import com.capitec.auth.dto.LoginRequest;
import com.capitec.auth.dto.RegisterRequest;
import com.capitec.auth.dto.UserProfileResponse;
import com.capitec.auth.model.UserRole;
import com.capitec.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/register")
	public ResponseEntity<UserProfileResponse> register(@Valid @RequestBody RegisterRequest request) {
		if (request.role() != UserRole.CUSTOMER && !hasAdminRole()) {
			throw new ResponseStatusException(
					HttpStatus.FORBIDDEN,
					"Only administrators can register agents or administrators.");
		}
		return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
	}

	@PostMapping("/login")
	public ResponseEntity<AuthTokenResponse> login(@Valid @RequestBody LoginRequest request) {
		return ResponseEntity.ok(authService.login(request));
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout() {
		return ResponseEntity.noContent().build();
	}

	private boolean hasAdminRole() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		return authentication != null
				&& authentication.getAuthorities().stream()
						.map(GrantedAuthority::getAuthority)
						.anyMatch("ROLE_ADMIN"::equals);
	}
}
