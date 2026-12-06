package com.agileflow.common.error;

import static org.assertj.core.api.Assertions.assertThat;

import com.agileflow.backlog.domain.HierarchyViolationException;
import com.agileflow.identity.application.InvalidCredentialsException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;

/** Pure unit test: calls the handler directly, without starting Spring. */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/projects/42");

    /** A missing resource answers 404 with status, reason, message and path, and no field errors. */
    @Test
    void notFoundBecomes404WithMessageAndPath() {
        ResponseEntity<ApiError> response = handler.notFound(new NotFoundException("Project 42 not found"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        ApiError body = response.getBody();
        assertThat(body.status()).isEqualTo(404);
        assertThat(body.error()).isEqualTo("Not Found");
        assertThat(body.message()).isEqualTo("Project 42 not found");
        assertThat(body.path()).isEqualTo("/api/projects/42");
        assertThat(body.fieldErrors()).isEmpty();
    }

    /** A conflict on a field (e.g. an email already used) answers 409 with exactly that field error. */
    @Test
    void conflictWithFieldBecomes409WithOneFieldError() {
        ResponseEntity<ApiError> response =
                handler.conflict(new ConflictException("email", "Email already used"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().fieldErrors())
                .containsExactly(new ApiError.FieldError("email", "Email already used"));
    }

    /** A broken business rule without a field answers 400 with no field errors (not a null field). */
    @Test
    void businessRuleWithoutFieldHasNoFieldErrors() {
        ResponseEntity<ApiError> response =
                handler.businessRule(new BusinessRuleException(null, "Sprint is closed"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().fieldErrors()).isEmpty();
    }

    /** A refused login always answers 401 with the same message: it never reveals whether the email exists. */
    @Test
    void invalidCredentialsAlwaysUsesTheSameMessage() {
        ResponseEntity<ApiError> response =
                handler.invalidCredentials(new InvalidCredentialsException(), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody().message()).isEqualTo(InvalidCredentialsException.MESSAGE);
    }

    /** A work item under the wrong parent type answers 400 on the parentId field (US-10). */
    @Test
    void hierarchyViolationBecomes400OnParentId() {
        String message = "A feature must be placed under an epic, not under a feature";
        ResponseEntity<ApiError> response =
                handler.businessRule(new HierarchyViolationException(message), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().message()).isEqualTo(message);
        assertThat(response.getBody().fieldErrors()).containsExactly(new ApiError.FieldError("parentId", message));
    }

    /** A forbidden domain action or denied authorization answers 403. */
    @Test
    void forbiddenAndAccessDeniedBecome403() {
        ResponseEntity<ApiError> forbidden =
                handler.forbidden(new ForbiddenException("Only the project manager can edit members"), request);
        ResponseEntity<ApiError> denied = handler.accessDenied(new AccessDeniedException("Denied"), request);

        assertThat(forbidden.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(forbidden.getBody().message()).isEqualTo("Only the project manager can edit members");
        assertThat(denied.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(denied.getBody().message()).isEqualTo("You are not allowed to do this");
    }

    /** A value of the wrong type names its field, never echoes the value. */
    @Test
    void anUnreadableValueNamesItsFieldButNotTheValue() throws Exception {
        record Body(java.time.LocalDate startDate, Integer capacity) {}
        com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper()
                .findAndRegisterModules()
                .disable(com.fasterxml.jackson.databind.DeserializationFeature.ACCEPT_FLOAT_AS_INT);

        ApiError badDate = unreadable(mapper, "{\"startDate\":\"2027-13-45\"}", Body.class);
        assertThat(badDate.status()).isEqualTo(400);
        assertThat(badDate.fieldErrors()).singleElement().satisfies(error -> {
            assertThat(error.field()).isEqualTo("startDate");
            assertThat(error.message()).isEqualTo("Invalid value");
        });
        assertThat(badDate.toString()).doesNotContain("2027-13-45");

        assertThat(unreadable(mapper, "{\"capacity\":2.5}", Body.class).fieldErrors())
                .singleElement().satisfies(error -> assertThat(error.field()).isEqualTo("capacity"));
    }

    /** A body that is not JSON at all has no field to name. */
    @Test
    void aBodyThatIsNotJsonNamesNoField() {
        ApiError body = handler.unreadable(
                new org.springframework.http.converter.HttpMessageNotReadableException("JSON parse error",
                        new org.springframework.mock.http.MockHttpInputMessage(new byte[0])),
                request).getBody();

        assertThat(body.message()).isEqualTo("Malformed request");
        assertThat(body.fieldErrors()).isEmpty();
    }

    private ApiError unreadable(com.fasterxml.jackson.databind.ObjectMapper mapper, String json, Class<?> type) {
        try {
            mapper.readValue(json, type);
        } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
            return handler.unreadable(new org.springframework.http.converter.HttpMessageNotReadableException(
                    "JSON parse error", ex, new org.springframework.mock.http.MockHttpInputMessage(new byte[0])),
                    request).getBody();
        }
        throw new AssertionError("Expected " + json + " to be unreadable");
    }
}
