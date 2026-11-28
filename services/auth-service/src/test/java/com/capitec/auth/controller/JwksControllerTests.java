package com.capitec.auth.controller;

import com.capitec.auth.config.SecurityConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.RSAKey;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class JwksControllerTests {

	@Test
	void returnsPublicRs256Jwk() throws Exception {
		RSAKey rsaKey = new SecurityConfig().rsaSigningKey();
		JsonNode jwks = new ObjectMapper().valueToTree(new JwksController(rsaKey).getJwks());
		JsonNode key = jwks.path("keys").get(0);

		assertEquals("RSA", key.path("kty").asText());
		assertEquals("RS256", key.path("alg").asText());
		assertEquals("sig", key.path("use").asText());
		assertNotNull(key.path("kid").textValue());
		assertNotNull(key.path("n").textValue());
		assertNotNull(key.path("e").textValue());
		assertFalse(key.has("d"));
	}
}
