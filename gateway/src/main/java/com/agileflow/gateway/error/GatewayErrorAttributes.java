package com.agileflow.gateway.error;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.web.error.ErrorAttributeOptions;
import org.springframework.boot.web.reactive.error.DefaultErrorAttributes;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;

/**
 * Routing failures (no route, backend down or too slow) answer with the {@link ApiError} shape and a
 * fixed message per status: exception texts may hold internal host names, so they are never shown.
 */
@Component
public class GatewayErrorAttributes extends DefaultErrorAttributes {

    static final String NOT_FOUND_MESSAGE = "No API resource at this path";
    static final String UNAVAILABLE_MESSAGE = "The service is temporarily unavailable";
    static final String UNEXPECTED_MESSAGE = "Unexpected error";

    @Override
    public Map<String, Object> getErrorAttributes(ServerRequest request, ErrorAttributeOptions options) {
        Map<String, Object> defaults = super.getErrorAttributes(request, ErrorAttributeOptions.defaults());
        HttpStatus status = toPublicStatus((int) defaults.get("status"));
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", defaults.get("timestamp"));
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", messageFor(status));
        body.put("path", request.path());
        body.put("fieldErrors", List.of());
        return body;
    }

    /** A backend that cannot be reached surfaces as 503, whatever low-level error the client hit. */
    private static HttpStatus toPublicStatus(int status) {
        HttpStatus resolved = HttpStatus.resolve(status);
        if (resolved == null || resolved == HttpStatus.INTERNAL_SERVER_ERROR || resolved == HttpStatus.BAD_GATEWAY) {
            return HttpStatus.SERVICE_UNAVAILABLE;
        }
        return resolved;
    }

    private static String messageFor(HttpStatus status) {
        if (status == HttpStatus.NOT_FOUND) {
            return NOT_FOUND_MESSAGE;
        }
        if (status == HttpStatus.SERVICE_UNAVAILABLE || status == HttpStatus.GATEWAY_TIMEOUT) {
            return UNAVAILABLE_MESSAGE;
        }
        return status.is5xxServerError() ? UNEXPECTED_MESSAGE : status.getReasonPhrase();
    }
}
