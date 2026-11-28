package com.capitec.auth.exception;

public class AuthConflictException extends RuntimeException {

	private final String field;

	public AuthConflictException(String field, String message) {
		super(message);
		this.field = field;
	}

	public String getField() {
		return field;
	}
}
