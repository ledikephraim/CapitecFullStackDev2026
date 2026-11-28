package com.capitec.auth.dto;

import java.util.List;
import java.util.UUID;

public record UserProfileResponse(
		UUID id,
		String username,
		String email,
		String fullName,
		String customerId,
		List<String> roles) {

	public UserProfileResponse {
		roles = List.copyOf(roles);
	}
}
