package com.scout.auth.internal.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasKey;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import com.jayway.jsonpath.JsonPath;
import com.scout.auth.event.AccountDeleted;
import com.scout.auth.event.CodeCreated;
import com.scout.auth.event.CodePurpose;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@RecordApplicationEvents
class AuthControllerTests {

	private static final String EMAIL = "ana@example.com";

	private static final String PASSWORD = "long enough password";

	private static final String NEW_PASSWORD = "another long password";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private JwtEncoder jwtEncoder;

	@Autowired
	private PlatformTransactionManager transactions;

	@Autowired
	private ApplicationEvents events;

	@AfterEach
	void deleteUsers() {
		jdbc.update("DELETE FROM users");
	}

	@Test
	void registrationStoresOnlyHashesAndSendsACode() throws Exception {
		register("Ana@Example.com", PASSWORD).andExpect(status().isNoContent());

		CodeCreated event = lastCode();
		assertThat(event.email()).isEqualTo(EMAIL);
		assertThat(event.purpose()).isEqualTo(CodePurpose.EMAIL_VERIFICATION);
		assertThat(event.code()).matches("\\d{6}");
		assertThat(jdbc.queryForObject("SELECT password_hash FROM users", String.class)).startsWith("$2")
				.doesNotContain(PASSWORD);
		assertThat(jdbc.queryForObject("SELECT token_digest FROM auth_tokens", String.class)).startsWith("$2");
	}

	@ParameterizedTest
	@CsvSource({ "ana, long enough password, email", "šna@example.com, long enough password, email",
			"ana@exämple.com, long enough password, email", "ana@example.com, short, password" })
	void invalidFieldsReturn400AndAreNamed(String email, String password, String field) throws Exception {
		register(email, password)
				.andExpect(status().isBadRequest())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errors", hasKey(field)));
	}

	@Test
	void passwordsLongerThan72BytesReturn400() throws Exception {
		register(EMAIL, "парола".repeat(10)).andExpect(status().isBadRequest());
	}

	@Test
	void aVerifiedEmailCannotBeRegisteredAgain() throws Exception {
		createVerifiedUser();

		register(EMAIL, NEW_PASSWORD).andExpect(status().isConflict());

		login(EMAIL, PASSWORD).andExpect(status().isOk());
	}

	@Test
	void signingUpAgainReplacesAnUnverifiedAccount() throws Exception {
		register(EMAIL, PASSWORD);
		makeCodesOlder("2 minutes");

		register(EMAIL, NEW_PASSWORD).andExpect(status().isNoContent());

		verify(PASSWORD, lastCode().code()).andExpect(status().isBadRequest());
		verify(NEW_PASSWORD, lastCode().code()).andExpect(status().isNoContent());
	}

	@Test
	void signingUpAgainTooSoonChangesNothing() throws Exception {
		register(EMAIL, PASSWORD);

		register(EMAIL, NEW_PASSWORD).andExpect(status().isTooManyRequests());

		verify(PASSWORD, lastCode().code()).andExpect(status().isNoContent());
	}

	@Test
	void signingInRequiresAVerifiedEmail() throws Exception {
		register(EMAIL, PASSWORD);

		login(EMAIL, PASSWORD).andExpect(status().isForbidden());
	}

	@Test
	void aCodeStopsWorkingAfterFiveWrongTries() throws Exception {
		register(EMAIL, PASSWORD);
		String code = lastCode().code();

		for (int attempt = 0; attempt < 5; attempt++) {
			verify(PASSWORD, wrong(code)).andExpect(status().isBadRequest());
		}

		verify(PASSWORD, code).andExpect(status().isBadRequest());
	}

	@Test
	void aCodeExpires() throws Exception {
		register(EMAIL, PASSWORD);
		jdbc.update("UPDATE auth_tokens SET expires_at = now() - interval '1 second'");

		verify(PASSWORD, lastCode().code()).andExpect(status().isBadRequest());
	}

	@Test
	void onlyTheNewestCodeWorks() throws Exception {
		register(EMAIL, PASSWORD);
		String oldCode = lastCode().code();
		makeCodesOlder("2 minutes");

		resendCode();

		assertThat(codes()).hasSize(2);
		if (!oldCode.equals(lastCode().code())) {
			verify(PASSWORD, oldCode).andExpect(status().isBadRequest());
		}
		verify(PASSWORD, lastCode().code()).andExpect(status().isNoContent());
	}

	@Test
	void codesAreSentAtMostOnceAMinuteAndTenTimesADay() throws Exception {
		register(EMAIL, PASSWORD);

		resendCode();
		assertThat(codes()).hasSize(1);

		for (int sent = 2; sent <= 12; sent++) {
			makeCodesOlder("2 minutes");
			resendCode();
		}
		assertThat(codes()).hasSize(10);

		makeCodesOlder("25 hours");
		resendCode();
		assertThat(codes()).hasSize(11);
	}

	@Test
	void signingInReturnsAnAccessTokenAndAProtectedCookie() throws Exception {
		createVerifiedUser();

		login("ANA@example.com", PASSWORD)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty())
				.andExpect(jsonPath("$.expiresInSeconds").value(900))
				.andExpect(cookie().httpOnly("refresh_token", true))
				.andExpect(cookie().secure("refresh_token", true))
				.andExpect(cookie().sameSite("refresh_token", "Strict"))
				.andExpect(cookie().path("refresh_token", "/api/auth"))
				.andExpect(cookie().maxAge("refresh_token", 30 * 24 * 60 * 60));
	}

	@Test
	void wrongPasswordsAndUnknownEmailsLookTheSame() throws Exception {
		createVerifiedUser();

		for (String email : List.of(EMAIL, "unknown@example.com")) {
			login(email, "wrong password")
					.andExpect(status().isUnauthorized())
					.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
					.andExpect(jsonPath("$.detail").value("Wrong email or password"));
		}
	}

	@Test
	void fiveWrongPasswordsLockTheAccountForAWhile() throws Exception {
		createVerifiedUser();
		for (int attempt = 0; attempt < 5; attempt++) {
			login(EMAIL, "wrong password").andExpect(status().isUnauthorized());
		}

		login(EMAIL, PASSWORD).andExpect(status().isTooManyRequests());

		jdbc.update("UPDATE users SET locked_until = now() - interval '1 second'");
		login(EMAIL, PASSWORD).andExpect(status().isOk());
	}

	@Test
	void theCookieGivesNewAccessTokensUntilSigningOut() throws Exception {
		createVerifiedUser();
		Cookie cookie = cookieOf(login(EMAIL, PASSWORD));

		String accessToken = accessTokenOf(mvc.perform(post("/api/auth/refresh").cookie(cookie))
				.andExpect(status().isOk()));
		getProfile(accessToken).andExpect(status().isOk());

		mvc.perform(post("/api/auth/logout").cookie(cookie))
				.andExpect(status().isNoContent())
				.andExpect(cookie().maxAge("refresh_token", 0));
		mvc.perform(post("/api/auth/refresh").cookie(cookie)).andExpect(status().isUnauthorized());
	}

	@Test
	void refreshingNeedsAValidCookie() throws Exception {
		createVerifiedUser();
		Cookie cookie = cookieOf(login(EMAIL, PASSWORD));
		jdbc.update("UPDATE refresh_sessions SET expires_at = now() - interval '1 second'");

		mvc.perform(post("/api/auth/refresh").cookie(cookie)).andExpect(status().isUnauthorized());
		mvc.perform(post("/api/auth/refresh").cookie(new Cookie("refresh_token", "made-up")))
				.andExpect(status().isUnauthorized());
		mvc.perform(post("/api/auth/refresh")).andExpect(status().isUnauthorized());
	}

	@Test
	void resettingThePasswordUnlocksTheAccountAndSignsOutAllDevices() throws Exception {
		createVerifiedUser();
		Cookie cookie = cookieOf(login(EMAIL, PASSWORD));
		jdbc.update("UPDATE users SET locked_until = now() + interval '10 minutes'");

		forgotPassword(EMAIL);
		assertThat(lastCode().purpose()).isEqualTo(CodePurpose.PASSWORD_RESET);
		String code = lastCode().code();
		resetPassword(wrong(code)).andExpect(status().isBadRequest());
		resetPassword(code).andExpect(status().isNoContent());

		resetPassword(code).andExpect(status().isBadRequest());
		mvc.perform(post("/api/auth/refresh").cookie(cookie)).andExpect(status().isUnauthorized());
		login(EMAIL, PASSWORD).andExpect(status().isUnauthorized());
		login(EMAIL, NEW_PASSWORD).andExpect(status().isOk());
	}

	@Test
	void signingOutDuringARefreshStillEndsTheSession() throws Exception {
		createVerifiedUser();
		Cookie cookie = cookieOf(login(EMAIL, PASSWORD));

		runDuring(() -> mvc.perform(post("/api/auth/refresh").cookie(cookie)).andExpect(status().isOk()),
				() -> mvc.perform(post("/api/auth/logout").cookie(cookie)).andExpect(status().isNoContent()));

		mvc.perform(post("/api/auth/refresh").cookie(cookie)).andExpect(status().isUnauthorized());
	}

	@Test
	void resettingThePasswordDuringARefreshStillEndsTheSession() throws Exception {
		createVerifiedUser();
		Cookie cookie = cookieOf(login(EMAIL, PASSWORD));
		forgotPassword(EMAIL);
		String code = lastCode().code();

		runDuring(() -> mvc.perform(post("/api/auth/refresh").cookie(cookie)).andExpect(status().isOk()),
				() -> resetPassword(code).andExpect(status().isNoContent()));

		mvc.perform(post("/api/auth/refresh").cookie(cookie)).andExpect(status().isUnauthorized());
	}

	@Test
	void profileChangesAtTheSameTimeAreBothKept() throws Exception {
		String token = signIn();

		runDuring(() -> updateProfile(token, "{\"firstName\": \"Anna\"}").andExpect(status().isOk()),
				() -> updateProfile(token, "{\"digestEnabled\": true}").andExpect(status().isOk()));

		getProfile(token)
				.andExpect(jsonPath("$.firstName").value("Anna"))
				.andExpect(jsonPath("$.digestEnabled").value(true));
	}

	@Test
	void anInvalidAccessTokenDoesNotBlockRefreshing() throws Exception {
		createVerifiedUser();
		Cookie cookie = cookieOf(login(EMAIL, PASSWORD));

		mvc.perform(post("/api/auth/refresh").cookie(cookie).header(HttpHeaders.AUTHORIZATION, "Bearer made.up.token"))
				.andExpect(status().isOk());
	}

	@Test
	void forgotPasswordAnswersTheSameForUnknownEmails() throws Exception {
		forgotPassword("unknown@example.com");

		assertThat(codes()).isEmpty();
	}

	@Test
	void aVerificationCodeCannotResetAPassword() throws Exception {
		register(EMAIL, PASSWORD);
		String code = lastCode().code();
		jdbc.update("UPDATE users SET email_verified_at = now()");

		resetPassword(code).andExpect(status().isBadRequest());
	}

	@Test
	void theProfileCanBeReadAndChanged() throws Exception {
		String token = signIn();

		getProfile(token)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(EMAIL))
				.andExpect(jsonPath("$.firstName").value("Ana"))
				.andExpect(jsonPath("$.lastName").value("Petrova"))
				.andExpect(jsonPath("$.digestEnabled").value(false));

		updateProfile(token, "{\"digestEnabled\": true, \"firstName\": \" Anna \"}").andExpect(status().isOk());

		getProfile(token)
				.andExpect(jsonPath("$.firstName").value("Anna"))
				.andExpect(jsonPath("$.lastName").value("Petrova"))
				.andExpect(jsonPath("$.digestEnabled").value(true));
		updateProfile(token, "{\"firstName\": \"  \"}").andExpect(status().isBadRequest());
	}

	@Test
	void theProfileNeedsAValidAccessToken() throws Exception {
		mvc.perform(get("/api/profile"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.detail").value("You need to sign in"));
		getProfile("made.up.token").andExpect(status().isUnauthorized());

		String token = signIn();
		String subject = jdbc.queryForObject("SELECT id FROM users", UUID.class).toString();
		getProfile(tokenFor(subject, Instant.now().minusSeconds(120))).andExpect(status().isUnauthorized());
		getProfile(tokenFor(subject, Instant.now().plusSeconds(60))).andExpect(status().isOk());
		getProfile(token.substring(0, token.lastIndexOf('.') + 1) + "A".repeat(43)).andExpect(status().isUnauthorized());
	}

	@Test
	void deletingTheAccountNeedsThePasswordAndRemovesEverything() throws Exception {
		String token = signIn();

		deleteAccount(token, "wrong password").andExpect(status().isForbidden());
		deleteAccount(token, PASSWORD).andExpect(status().isNoContent());

		assertThat(events.stream(AccountDeleted.class)).containsExactly(new AccountDeleted(EMAIL));
		for (String table : List.of("users", "user_profiles", "auth_tokens", "refresh_sessions")) {
			assertThat(jdbc.queryForObject("SELECT count(*) FROM " + table, Integer.class)).as(table).isZero();
		}
		getProfile(token).andExpect(status().isUnauthorized());
	}

	@Test
	void addressesAreProtectedUnlessListedAsPublic() throws Exception {
		mvc.perform(get("/api/something-new")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/sectors")).andExpect(status().isOk());
		mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
	}

	private void runDuring(Callable<?> slowRequest, Callable<?> otherRequest) throws Exception {
		try (var executor = Executors.newSingleThreadExecutor()) {
			Future<?> other = new TransactionTemplate(transactions).execute(transaction -> {
				try {
					slowRequest.call();
					Future<?> started = executor.submit(otherRequest);
					Thread.sleep(500);
					return started;
				}
				catch (Exception exception) {
					throw new IllegalStateException(exception);
				}
			});
			other.get(10, TimeUnit.SECONDS);
		}
	}

	private ResultActions register(String email, String password) throws Exception {
		return send("/api/auth/register", """
				{"firstName": "Ana", "lastName": "Petrova", "email": "%s", "password": "%s"}"""
				.formatted(email, password));
	}

	private ResultActions verify(String password, String code) throws Exception {
		return send("/api/auth/verify", """
				{"email": "%s", "password": "%s", "code": "%s"}""".formatted(EMAIL, password, code));
	}

	private void resendCode() throws Exception {
		send("/api/auth/resend-code", "{\"email\": \"%s\"}".formatted(EMAIL)).andExpect(status().isNoContent());
	}

	private ResultActions login(String email, String password) throws Exception {
		return send("/api/auth/login", "{\"email\": \"%s\", \"password\": \"%s\"}".formatted(email, password));
	}

	private void forgotPassword(String email) throws Exception {
		send("/api/auth/forgot-password", "{\"email\": \"%s\"}".formatted(email)).andExpect(status().isNoContent());
	}

	private ResultActions resetPassword(String code) throws Exception {
		return send("/api/auth/reset-password", """
				{"email": "%s", "code": "%s", "newPassword": "%s"}""".formatted(EMAIL, code, NEW_PASSWORD));
	}

	private ResultActions send(String address, String body) throws Exception {
		return mvc.perform(post(address).contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private ResultActions getProfile(String token) throws Exception {
		return mvc.perform(get("/api/profile").header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
	}

	private ResultActions updateProfile(String token, String body) throws Exception {
		return mvc.perform(patch("/api/profile").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private ResultActions deleteAccount(String token, String password) throws Exception {
		return mvc.perform(delete("/api/profile").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"password\": \"%s\"}".formatted(password)));
	}

	private void createVerifiedUser() throws Exception {
		register(EMAIL, PASSWORD).andExpect(status().isNoContent());
		verify(PASSWORD, lastCode().code()).andExpect(status().isNoContent());
	}

	private String signIn() throws Exception {
		createVerifiedUser();
		return accessTokenOf(login(EMAIL, PASSWORD));
	}

	private String tokenFor(String subject, Instant expiresAt) {
		JwtClaimsSet claims = JwtClaimsSet.builder().subject(subject).issuedAt(expiresAt.minusSeconds(900))
				.expiresAt(expiresAt).build();
		return jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
				.getTokenValue();
	}

	private List<CodeCreated> codes() {
		return events.stream(CodeCreated.class).toList();
	}

	private CodeCreated lastCode() {
		return codes().getLast();
	}

	private void makeCodesOlder(String interval) {
		jdbc.update("UPDATE auth_tokens SET created_at = created_at - ?::interval", interval);
	}

	private static String wrong(String code) {
		return code.equals("000000") ? "000001" : "000000";
	}

	private static Cookie cookieOf(ResultActions result) {
		return result.andReturn().getResponse().getCookie("refresh_token");
	}

	private static String accessTokenOf(ResultActions result) throws Exception {
		MvcResult response = result.andReturn();
		return JsonPath.read(response.getResponse().getContentAsString(), "$.accessToken");
	}

}
