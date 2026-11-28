package com.capitec.auth.dto;

import com.capitec.auth.model.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
		@NotBlank String username,
		@Email @NotBlank String email,
		@Size(min = 8, max = 20) @NotBlank String password,
		@NotBlank String fullName,
		@NotNull UserRole role) {
}
