package com.scout.auth.internal.dto.request;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@NotNull
@Email
@Size(min = 1, max = 254)
@Pattern(regexp = "[\\x21-\\x7E]+")
@ReportAsSingleViolation
@Constraint(validatedBy = {})
@Target({ ElementType.FIELD, ElementType.PARAMETER })
@Retention(RetentionPolicy.RUNTIME)
@interface EmailAddress {

	String message() default "must be a valid email address without special letters";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};

}
