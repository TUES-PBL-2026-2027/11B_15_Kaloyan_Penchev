package com.scout.auth.internal.dto.request;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
		@Size(min = 1, max = 100) @Pattern(regexp = "\\P{Cntrl}*", message = "must be plain text") String firstName,
		@Size(min = 1, max = 100) @Pattern(regexp = "\\P{Cntrl}*", message = "must be plain text") String lastName,
		Boolean digestEnabled) {
}
