package com.capitec.auth;

import com.capitec.auth.dto.LoginRequest;
import com.capitec.auth.dto.RegisterRequest;
import com.capitec.auth.model.UserRole;
import com.capitec.auth.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

@SpringBootTest
@Testcontainers
class AuthServiceApplicationTests {

	@Container
	@ServiceConnection
	static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

	@Autowired
	private AuthService authService;

	@Autowired
	private WebApplicationContext applicationContext;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = webAppContextSetup(applicationContext).apply(springSecurity()).build();
	}

	@Test
	void contextLoads() {
	}

	@Test
	void adminCanRegisterAgentsAndAdmins() throws Exception {
		String token = authService.login(new LoginRequest("bootstrap.admin", "AdminDemo01!")).accessToken();

		mockMvc.perform(post("/api/v1/auth/register")
						.header("Authorization", "Bearer " + token)
						.contentType(APPLICATION_JSON)
						.content("""
								{"username":"agent.one","email":"agent.one@example.com","password":"password123","fullName":"Agent One","role":"AGENT"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.roles[0]").value("ROLE_AGENT"))
				.andExpect(jsonPath("$.accessToken").doesNotExist());

		mockMvc.perform(post("/api/v1/auth/register")
						.header("Authorization", "Bearer " + token)
						.contentType(APPLICATION_JSON)
						.content("""
								{"username":"admin.two","email":"admin.two@example.com","password":"password123","fullName":"Admin Two","role":"ADMIN"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.roles[0]").value("ROLE_ADMIN"));
	}

	@Test
	void publicRegistrationCreatesCustomersAndCannotRegisterAgents() throws Exception {
		mockMvc.perform(post("/api/v1/auth/register")
						.contentType(APPLICATION_JSON)
						.content("""
								{"username":"customer.one","email":"customer.one@example.com","password":"password123","fullName":"Customer One","role":"CUSTOMER"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.roles[0]").value("ROLE_CUSTOMER"))
				.andExpect(jsonPath("$.accessToken").doesNotExist());

		mockMvc.perform(post("/api/v1/auth/register")
						.contentType(APPLICATION_JSON)
						.content("""
								{"username":"agent.public","email":"agent.public@example.com","password":"password123","fullName":"Public Agent","role":"AGENT"}
								"""))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/api/v1/auth/register")
						.contentType(APPLICATION_JSON)
						.content("""
								{"username":"admin.public","email":"admin.public@example.com","password":"password123","fullName":"Public Admin","role":"ADMIN"}
								"""))
				.andExpect(status().isForbidden());
	}

	@Test
	void customerCannotRegisterManagedUsers() throws Exception {
		String username = authService.register(new RegisterRequest(
				"customer.two",
				"customer.two@example.com",
				"password123",
				"Customer Two",
				UserRole.CUSTOMER)).username();

		String customerToken = authService.login(new LoginRequest(username, "password123")).accessToken();
		mockMvc.perform(post("/api/v1/auth/register")
						.header("Authorization", "Bearer " + customerToken)
						.contentType(APPLICATION_JSON)
						.content("""
								{"username":"agent.two","email":"agent.two@example.com","password":"password123","fullName":"Agent Two","role":"AGENT"}
								"""))
				.andExpect(status().isForbidden());
	}
}
