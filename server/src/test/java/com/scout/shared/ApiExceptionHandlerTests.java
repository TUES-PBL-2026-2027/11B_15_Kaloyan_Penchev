package com.scout.shared;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

class ApiExceptionHandlerTests {

	private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new FailingController())
			.setControllerAdvice(new ApiExceptionHandler())
			.build();

	@Test
	void missingThingsReturn404WithTheReason() throws Exception {
		mvc.perform(get("/missing"))
				.andExpect(status().isNotFound())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.detail").value("Company not found"));
	}

	@Test
	void invalidParametersReturn400() throws Exception {
		mvc.perform(get("/number").param("value", "abc"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400));
	}

	@Test
	void forbiddenActionsReturn403() throws Exception {
		mvc.perform(get("/forbidden"))
				.andExpect(status().isForbidden())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(403));
	}

	@Test
	void unexpectedErrorsReturn500WithoutTheirDetails() throws Exception {
		mvc.perform(get("/broken"))
				.andExpect(status().isInternalServerError())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.detail").value("Something went wrong"))
				.andExpect(content().string(not(containsString("secret"))));
	}

	@RestController
	static class FailingController {

		@GetMapping("/missing")
		String missing() {
			throw new NotFoundException("Company not found");
		}

		@GetMapping("/number")
		String number(@RequestParam int value) {
			return "ok";
		}

		@GetMapping("/forbidden")
		String forbidden() {
			throw new AccessDeniedException("secret");
		}

		@GetMapping("/broken")
		String broken() {
			throw new IllegalStateException("secret");
		}

	}

}
