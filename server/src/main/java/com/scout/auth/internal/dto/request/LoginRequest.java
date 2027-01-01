package com.scout.auth.internal.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
		@EmailAddress String email,
		@NotBlank @Size(max = 72) String password) {
}
