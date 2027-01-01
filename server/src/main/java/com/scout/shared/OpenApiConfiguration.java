package com.scout.shared;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@SecurityScheme(name = OpenApiConfiguration.ACCESS_TOKEN, type = SecuritySchemeType.HTTP, scheme = "bearer",
		bearerFormat = "JWT")
@OpenAPIDefinition(info = @Info(title = "Scout API", version = "1"))
public class OpenApiConfiguration {

	public static final String ACCESS_TOKEN = "access-token";

}
