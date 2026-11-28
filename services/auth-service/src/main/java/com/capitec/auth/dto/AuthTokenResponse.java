package com.capitec.auth.dto;

public record AuthTokenResponse(
		String accessToken,
		String tokenType,
		long expiresIn,
		UserProfileResponse user) {
}
