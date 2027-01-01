package com.scout.auth.internal.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VerifyRequest(
		@EmailAddress String email,
		@NotBlank @Size(max = 72) String password,
		@NotBlank @Size(max = 6) String code) {
}
