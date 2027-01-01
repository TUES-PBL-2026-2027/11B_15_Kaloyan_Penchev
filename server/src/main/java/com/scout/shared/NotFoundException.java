package com.scout.shared;

/** Thrown when something the client asked for does not exist. The API answers with 404. */
public class NotFoundException extends RuntimeException {

	public NotFoundException(String message) {
		super(message);
	}

}
