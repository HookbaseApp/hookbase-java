package app.hookbase.params;

import java.util.List;
import java.util.Map;

/**
 * Body for {@code routes().create()}. {@code name}, {@code sourceId} and {@code destinationId} are
 * required.
 *
 * <p>A route to a shadow destination is a shadow route: it sends a sample of matching events
 * ({@link #sampleRate}) as scrubbed copies instead of deliveries, and can't have failover
 * destinations. A live route can't fail over to a shadow destination.
 */
public final class CreateRouteParams extends Params<CreateRouteParams> {
    public CreateRouteParams name(String name) {
        return set("name", name);
    }

    public CreateRouteParams sourceId(String sourceId) {
        return set("sourceId", sourceId);
    }

    public CreateRouteParams destinationId(String destinationId) {
        return set("destinationId", destinationId);
    }

    /** A saved filter. Mutually exclusive with {@code filterConditions}. */
    public CreateRouteParams filterId(String filterId) {
        return set("filterId", filterId);
    }

    /** Inline filter conditions, each {@code {"field", "operator", "value"}}. Mutually exclusive with {@code filterId}. */
    public CreateRouteParams filterConditions(List<? extends Map<String, ?>> filterConditions) {
        return set("filterConditions", filterConditions);
    }

    /** How inline conditions combine ({@code and} / {@code or}). */
    public CreateRouteParams filterLogic(String filterLogic) {
        return set("filterLogic", filterLogic);
    }

    public CreateRouteParams transformId(String transformId) {
        return set("transformId", transformId);
    }

    /** A schema events must validate against. */
    public CreateRouteParams schemaId(String schemaId) {
        return set("schemaId", schemaId);
    }

    /** Lower runs first. */
    public CreateRouteParams priority(int priority) {
        return set("priority", priority);
    }

    public CreateRouteParams isActive(boolean isActive) {
        return set("isActive", isActive);
    }

    public CreateRouteParams notifyOnFailure(boolean notifyOnFailure) {
        return set("notifyOnFailure", notifyOnFailure);
    }

    public CreateRouteParams notifyOnSuccess(boolean notifyOnSuccess) {
        return set("notifyOnSuccess", notifyOnSuccess);
    }

    public CreateRouteParams notifyOnRecovery(boolean notifyOnRecovery) {
        return set("notifyOnRecovery", notifyOnRecovery);
    }

    /** Comma-separated addresses to notify. */
    public CreateRouteParams notifyEmails(String notifyEmails) {
        return set("notifyEmails", notifyEmails);
    }

    /** Failures before a failure notification is sent. */
    public CreateRouteParams failureThreshold(int failureThreshold) {
        return set("failureThreshold", failureThreshold);
    }

    /** Destinations tried in order when the primary keeps failing. */
    public CreateRouteParams failoverDestinationIds(List<String> failoverDestinationIds) {
        return set("failoverDestinationIds", failoverDestinationIds);
    }

    /** Attempts on the primary before failing over, 1-5. */
    public CreateRouteParams failoverAfterAttempts(int failoverAfterAttempts) {
        return set("failoverAfterAttempts", failoverAfterAttempts);
    }

    public CreateRouteParams expectedResponse(String expectedResponse) {
        return set("expectedResponse", expectedResponse);
    }

    /**
     * Whether deliveries wait as {@code held} while the route's circuit is open, instead of
     * spending attempts against a destination known to be down; they go out once it recovers, or
     * fail when the plan's retry window ends. On by default; takes effect on plans with the circuit
     * breaker. When off, a delivery is dead-lettered as soon as it meets the open circuit, without
     * further attempts.
     */
    public CreateRouteParams holdOnCircuitOpen(boolean holdOnCircuitOpen) {
        return set("holdOnCircuitOpen", holdOnCircuitOpen);
    }

    /**
     * Shadow routes only (a route whose destination's purpose is {@code shadow}): the share of
     * matching events copied, from 0.0001 (one in 10,000) to 1 (every event, the default). Kept in
     * steps of 0.0001; the API rounds other values to the nearest step. Sampling is deterministic:
     * at a given rate a route always copies a given event or never does. A route to a live
     * destination refuses it (400, {@code errorCode()} {@code SAMPLE_RATE_NOT_ALLOWED}), and a value
     * out of range is a 400 {@code SAMPLE_RATE_INVALID}.
     */
    public CreateRouteParams sampleRate(double sampleRate) {
        return set("sampleRate", sampleRate);
    }

    /**
     * Not a setting: a route's mode is always its destination's purpose. Set {@code shadow} when you
     * mean to create a shadow route, so that a destination that turns out to be live is refused (400,
     * {@code errorCode()} {@code ROUTE_MODE_MISMATCH}) instead of creating a live route that delivers
     * every matching event in full; {@code live} checks the reverse. Left out when unset.
     */
    public CreateRouteParams mode(String mode) {
        return set("mode", mode);
    }
}
