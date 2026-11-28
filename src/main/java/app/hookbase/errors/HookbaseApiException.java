package app.hookbase.errors;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The API answered with an error status. Statuses with a dedicated subclass (401, 403, 404, 409,
 * 400/422, 429) are always thrown as that subclass; anything else (5xx, other 4xx) as this class.
 */
public sealed class HookbaseApiException extends HookbaseException
        permits AuthenticationException, ForbiddenException, NotFoundException, ConflictException,
                ValidationException, RateLimitException {

    private final int status;
    private final String code;
    private final String requestId;
    private final Map<String, Object> details;
    private final Map<String, Object> body;

    public HookbaseApiException(
            String message, int status, String code, String requestId, Map<String, Object> details) {
        this(message, status, code, requestId, details, null);
    }

    /** As above, with the parsed error response body ({@code null} for none); see {@link #body()}. */
    public HookbaseApiException(
            String message, int status, String code, String requestId, Map<String, Object> details,
            Map<String, Object> body) {
        super(message);
        this.status = status;
        this.code = code;
        this.requestId = requestId;
        this.details = details == null ? Map.of() : details;
        this.body = body == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(body));
    }

    /** HTTP status code. */
    public int status() {
        return status;
    }

    /**
     * A machine-readable error code. For the statuses with their own subclass (401, 403, 404, 409,
     * 400/422, 429) it is that subclass's fixed code ({@code conflict}, {@code validation_error},
     * {@code rate_limit_exceeded} ...); for any other status, the response body's {@code code}, or a
     * default. {@link #errorCode()} is the body's code for every status.
     */
    public String code() {
        return code;
    }

    /**
     * The {@code code} the response body carried, for every status: {@code "CONNECT_OUTCOME_UNKNOWN"},
     * {@code "PROVIDER_CREDENTIAL_INVALID"}, {@code "RECONCILE_REFUSED"}... {@code null} when it sent
     * none (a validation error, for one).
     */
    public String errorCode() {
        Object nested = body.get("error") instanceof Map<?, ?> error ? error.get("code") : null;
        if (nested instanceof String s) return s;
        return body.get("code") instanceof String s ? s : null;
    }

    /**
     * The {@code reason} the response body carried, or {@code null}. A refused recovery run
     * ({@code 409 RECONCILE_REFUSED}) says why: {@code pending}, {@code credential_invalid},
     * {@code disabled}, {@code running} or {@code too_soon}.
     */
    public String reason() {
        return body.get("reason") instanceof String s ? s : null;
    }

    /**
     * The whole error response body, parsed: read any field this class has no accessor for, such as
     * {@code retryAfter} (seconds, as a number). Empty when the body was not a JSON object.
     */
    public Map<String, Object> body() {
        return body;
    }

    /** The {@code x-request-id} response header, or {@code null}. Quote it in support requests. */
    public String requestId() {
        return requestId;
    }

    /** The response body's {@code details} object; empty when there was none. */
    public Map<String, Object> details() {
        return details;
    }
}
