package com.danielmontero.inventory.auth;

public record TokenResponse(String accessToken, String tokenType, long expiresIn) {

	static TokenResponse bearer(String accessToken, long expiresInSeconds) {
		return new TokenResponse(accessToken, "Bearer", expiresInSeconds);
	}

	@Override
	public String toString() {
		return "TokenResponse[accessToken=<hidden>, tokenType=%s, expiresIn=%d]".formatted(tokenType, expiresIn);
	}

}
