package com.capitec.auth.controller;

import com.capitec.auth.dto.AuthTokenResponse;
import com.capitec.auth.dto.RegisterRequest;
import com.capitec.auth.dto.UserProfileResponse;
import com.capitec.auth.exception.AuthExceptionHandler;
import com.capitec.auth.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthControllerTests {

	private final AuthService authService = mock(AuthService.class);
	private MockMvc mockMvc;
	private final UserProfileResponse userProfile = new UserProfileResponse(
			java.util.UUID.randomUUID(),
			"alice",
			"alice@example.com",
			"Alice User",
			java.util.List.of("ROLE_CUSTOMER"));

	@BeforeEach
	void setUp() {
		LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
		validator.afterPropertiesSet();
		mockMvc = org.springframework.test.web.servlet.setup.MockMvcBuilders
				.standaloneSetup(new AuthController(authService))
				.setControllerAdvice(new AuthExceptionHandler())
				.setValidator(validator)
				.build();
	}

	@Test
	void registrationReturnsCreatedProfileWithoutToken() throws Exception {
		when(authService.register(any(RegisterRequest.class)))
				.thenReturn(userProfile);

		mockMvc.perform(post("/api/v1/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"alice","email":"alice@example.com","password":"password123","fullName":"Alice User","role":"CUSTOMER"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.username").value("alice"))
				.andExpect(jsonPath("$.roles[0]").value("ROLE_CUSTOMER"))
				.andExpect(jsonPath("$.accessToken").doesNotExist());

		verify(authService).register(any(RegisterRequest.class));
	}

	@Test
	void registrationRejectsInvalidPasswordBeforeCallingService() throws Exception {
		mockMvc.perform(post("/api/v1/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"alice","email":"alice@example.com","password":"short","fullName":"Alice User","role":"CUSTOMER"}
								"""))
				.andExpect(status().isBadRequest());

		verifyNoInteractions(authService);
	}

	@Test
	void registrationRequiresRoleBeforeCallingService() throws Exception {
		mockMvc.perform(post("/api/v1/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"alice","email":"alice@example.com","password":"password123","fullName":"Alice User"}
								"""))
				.andExpect(status().isBadRequest());

		verifyNoInteractions(authService);
	}

	@Test
	void loginReturnsOkWithUserProfile() throws Exception {
		when(authService.login(any()))
				.thenReturn(new AuthTokenResponse("signed.jwt.token", "Bearer", 900, userProfile));

		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"alice","password":"password123"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").value("signed.jwt.token"))
				.andExpect(jsonPath("$.user.roles[0]").value("ROLE_CUSTOMER"));
	}
}
