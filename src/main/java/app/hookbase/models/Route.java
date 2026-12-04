package app.hookbase.models;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/**
 * An inbound route: delivers a source's events to a destination, optionally filtered, transformed
 * and validated.
 *
 * @param filterConditions inline filter conditions ({@code [{"field", "operator", "value"}]}), or
 *     {@code null}; mutually exclusive with {@code filterId}
 * @param filterLogic how inline conditions combine, e.g. {@code and} / {@code or}
 * @param circuitState {@code closed}, {@code open} or {@code half_open}; {@code null} when unset
 * @param notifyEmails comma-separated addresses notified on failure/success/recovery
 * @param failoverDestinationIds destinations tried in order when the primary keeps failing
 * @param failoverAfterAttempts attempts on the primary before failing over
 * @param holdOnCircuitOpen while the route's circuit is open, its deliveries wait as {@code held}
 *     instead of spending attempts, and go out once it recovers (on by default; plans with the
 *     circuit breaker). When off, a delivery is dead-lettered as soon as it meets the open circuit
 * @param heldCount get only: deliveries held on this route right now, counted up to 10,000;
 *     {@code null} on list and create
 * @param heldCountCapped get only: there are more held deliveries than {@code heldCount};
 *     {@code null} on list and create
 * @param mode {@code live}, or {@code shadow} for a route to a shadow destination: it sends a
 *     deterministic sample of matching events to the destination as scrubbed copies, once each,
 *     instead of deliveries ({@code routes().listShadowDeliveries()} lists them). Read-only: it is
 *     the destination's {@link Destination#purpose() purpose}, and a route can't move between a
 *     live and a shadow destination. Read as {@code live} when the API sends none; a value the API
 *     adds later is kept as sent
 * @param sampleRate a shadow route's share of matching events copied, from 0.0001 to 1 (1 when it
 *     was created without one); {@code null} on a live route
 */
public record Route(
        String id,
        String organizationId,
        String name,
        String sourceId,
        String destinationId,
        String filterId,
        JsonNode filterConditions,
        String filterLogic,
        String transformId,
        String schemaId,
        int priority,
        boolean isActive,
        String circuitState,
        String circuitOpenedAt,
        Integer circuitCooldownSeconds,
        Integer circuitFailureThreshold,
        Integer circuitProbeSuccessThreshold,
        boolean notifyOnFailure,
        boolean notifyOnSuccess,
        boolean notifyOnRecovery,
        String notifyEmails,
        Integer failureThreshold,
        List<String> failoverDestinationIds,
        Integer failoverAfterAttempts,
        String expectedResponse,
        String createdAt,
        String updatedAt,
        boolean holdOnCircuitOpen,
        Integer heldCount,
        Boolean heldCountCapped,
        String mode,
        Double sampleRate) {

    public Route {
        mode = mode == null ? "live" : mode;
    }

    /**
     * A {@code live} route: the constructor this record had before shadow traffic, kept so code
     * that builds one (a test stub, say) still compiles.
     */
    public Route(
            String id,
            String organizationId,
            String name,
            String sourceId,
            String destinationId,
            String filterId,
            JsonNode filterConditions,
            String filterLogic,
            String transformId,
            String schemaId,
            int priority,
            boolean isActive,
            String circuitState,
            String circuitOpenedAt,
            Integer circuitCooldownSeconds,
            Integer circuitFailureThreshold,
            Integer circuitProbeSuccessThreshold,
            boolean notifyOnFailure,
            boolean notifyOnSuccess,
            boolean notifyOnRecovery,
            String notifyEmails,
            Integer failureThreshold,
            List<String> failoverDestinationIds,
            Integer failoverAfterAttempts,
            String expectedResponse,
            String createdAt,
            String updatedAt,
            boolean holdOnCircuitOpen,
            Integer heldCount,
            Boolean heldCountCapped) {
        this(id, organizationId, name, sourceId, destinationId, filterId, filterConditions, filterLogic, transformId,
                schemaId, priority, isActive, circuitState, circuitOpenedAt, circuitCooldownSeconds,
                circuitFailureThreshold, circuitProbeSuccessThreshold, notifyOnFailure, notifyOnSuccess,
                notifyOnRecovery, notifyEmails, failureThreshold, failoverDestinationIds, failoverAfterAttempts,
                expectedResponse, createdAt, updatedAt, holdOnCircuitOpen, heldCount, heldCountCapped, null, null);
    }
}
