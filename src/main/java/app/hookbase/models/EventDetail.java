package app.hookbase.models;

import app.hookbase.internal.JsonTextDeserializer;
import app.hookbase.internal.Redact;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import java.util.List;
import java.util.Map;

/**
 * One event with its payload and deliveries ({@code events().get()}).
 *
 * @param headers the request headers the webhook arrived with
 * @param payload the stored payload; {@code null} once it has expired or for a transient event
 * @param isTransient the source does not store payloads, so none can be shown or replayed
 *     (JSON {@code transient})
 * @param status as on {@link Event#status()}
 * @param recovery set when the provider had failed to deliver the event and connected-source
 *     recovery got it to the source; otherwise {@code null}
 */
public record EventDetail(
        String id,
        String organizationId,
        String sourceId,
        String eventType,
        String payloadHash,
        String payloadKey,
        @JsonDeserialize(using = JsonTextDeserializer.class) JsonNode headers,
        String ipAddress,
        Boolean signatureValid,
        String receivedAt,
        String sourceName,
        String status,
        String method,
        JsonNode encryptFields,
        JsonNode maskFields,
        JsonNode payload,
        @JsonProperty("transient") boolean isTransient,
        List<Delivery> deliveries,
        EventRecovery recovery) {

    /**
     * An event with no {@code recovery}: the constructor this record had before connected sources,
     * kept so code that builds one (a test stub, say) still compiles.
     */
    public EventDetail(
            String id,
            String organizationId,
            String sourceId,
            String eventType,
            String payloadHash,
            String payloadKey,
            JsonNode headers,
            String ipAddress,
            Boolean signatureValid,
            String receivedAt,
            String sourceName,
            String status,
            String method,
            JsonNode encryptFields,
            JsonNode maskFields,
            JsonNode payload,
            boolean isTransient,
            List<Delivery> deliveries) {
        this(id, organizationId, sourceId, eventType, payloadHash, payloadKey, headers, ipAddress, signatureValid,
                receivedAt, sourceName, status, method, encryptFields, maskFields, payload, isTransient, deliveries, null);
    }

    /** Credentials are printed as {@code <redacted>}, so logging this record is safe. */
    @Override
    public String toString() {
        return Redact.toString(this, Map.of("headers", Redact.Rule.HEADERS));
    }
}
