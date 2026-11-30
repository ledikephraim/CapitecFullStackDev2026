package com.capitec.auth.config;

import com.capitec.auth.controller.AuthController;
import com.capitec.auth.dto.AuthTokenResponse;
import com.capitec.auth.dto.LoginRequest;
import com.capitec.auth.dto.UserProfileResponse;
import com.capitec.auth.exception.AuthExceptionHandler;
import com.capitec.auth.exception.InvalidCredentialsException;
import com.capitec.auth.service.AuthService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.MapPropertySource;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

class SecurityConfigTests {

	private AnnotationConfigWebApplicationContext context;
	private MockMvc mockMvc;
	private AuthService authService;
	private final UserProfileResponse userProfile = new UserProfileResponse(
			java.util.UUID.randomUUID(),
			"alice",
			"alice@example.com",
			"Alice User",
			java.util.List.of("ROLE_CUSTOMER"));

	@BeforeEach
	void setUp() {
		context = new AnnotationConfigWebApplicationContext();
		context.setServletContext(new MockServletContext());
		context.getEnvironment().getPropertySources().addFirst(new MapPropertySource(
				"test-properties",
				Map.of("app.cors.allowed-origins", "http://localhost:4200,http://127.0.0.1:4200")));
		context.register(TestWebConfiguration.class);
		context.refresh();
		authService = context.getBean(AuthService.class);
		mockMvc = webAppContextSetup(context).apply(springSecurity()).build();
	}

	@AfterEach
	void tearDown() {
		context.close();
	}

	@Test
	void registrationIsPublicAndDoesNotRequireCsrfToken() throws Exception {
		when(authService.register(any()))
				.thenReturn(userProfile);

		mockMvc.perform(post("/api/v1/auth/register")
						.contentType("application/json")
						.content("""
								{"username":"alice","email":"alice@example.com","password":"password123","fullName":"Alice User","role":"CUSTOMER"}
								"""))
				.andExpect(status().isCreated());
	}

	@Test
	void loginIsPublicAndDoesNotRequireCsrfToken() throws Exception {
		when(authService.login(any()))
				.thenReturn(new AuthTokenResponse("signed.jwt.token", "Bearer", 900, userProfile));

		mockMvc.perform(post("/api/v1/auth/login")
						.contentType("application/json")
						.content("""
								{"username":"alice","password":"password123"}
								"""))
				.andExpect(status().isOk());
	}

	@Test
	void loginAllowsPreflightRequestsFromTheLocalFrontend() throws Exception {
		mockMvc.perform(options("/api/v1/auth/login")
						.header(HttpHeaders.ORIGIN, "http://localhost:4200")
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "content-type"))
				.andExpect(status().isOk())
				.andExpect(header().string(
						HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
						"http://localhost:4200"))
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, "GET,POST,OPTIONS"));
	}

	@Test
	void invalidLoginReturnsUnauthorized() throws Exception {
		doThrow(new InvalidCredentialsException()).when(authService).login(any(LoginRequest.class));

		mockMvc.perform(post("/api/v1/auth/login")
						.contentType("application/json")
						.content("""
								{"username":"alice","password":"wrong-password"}
								"""))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void invalidRegistrationPasswordReturnsBadRequestWithoutCsrfToken() throws Exception {
		mockMvc.perform(post("/api/v1/auth/register")
						.contentType("application/json")
						.content("""
								{"username":"alice","email":"alice@example.com","password":"1234","fullName":"Alice User"}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith("application/problem+json"))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errors.password[0]").exists());
	}

	@Test
	void actuatorEndpointsArePublic() throws Exception {
		mockMvc.perform(get("/actuator/health"))
				.andExpect(status().isNotFound());
	}

	@Configuration(proxyBeanMethods = false)
	@EnableWebMvc
	@EnableWebSecurity
	@Import({SecurityConfig.class, AuthController.class, AuthExceptionHandler.class})
	static class TestWebConfiguration {

		@Bean
		AuthService authService() {
			return mock(AuthService.class);
		}
	}
}
