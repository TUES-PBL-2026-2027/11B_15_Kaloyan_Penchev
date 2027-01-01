package com.scout.auth.internal.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
		@NotBlank @Size(max = 100) @Pattern(regexp = "\\P{Cntrl}*", message = "must be plain text") String firstName,
		@NotBlank @Size(max = 100) @Pattern(regexp = "\\P{Cntrl}*", message = "must be plain text") String lastName,
		@EmailAddress String email,
		@NotBlank @Size(min = 10, max = 72) String password) {
}
