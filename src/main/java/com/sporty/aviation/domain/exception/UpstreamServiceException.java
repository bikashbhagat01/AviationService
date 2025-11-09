package com.sporty.aviation.domain.exception;

public class UpstreamServiceException extends RuntimeException {

	private final String provider;

	public UpstreamServiceException(String provider, String message, Throwable cause) {
		super(message, cause);
		this.provider = provider;
	}

	public String getProvider() {
		return provider;
	}
}

