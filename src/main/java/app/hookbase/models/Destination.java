package app.hookbase.models;

import app.hookbase.internal.Redact;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;

/**
 * An inbound destination: where routed events are delivered.
 *
 * @param type {@code http}, a queue ({@code sqs}, {@code eventbridge}, {@code servicebus},
 *     {@code pubsub}, {@code oci_queue}), a warehouse ({@code s3}, {@code r2}, {@code gcs},
 *     {@code azure_blob}) or {@code bridge} (publishes each delivery as an outbound event)
 * @param url empty for queue, warehouse and bridge destinations
 * @param method {@code GET}, {@code POST}, {@code PUT}, {@code PATCH} or {@code DELETE}
 * @param headers sent as a name-to-value record
 * @param authType {@code none}, {@code basic}, {@code bearer}, {@code api_key} or {@code custom_header}
 * @param timeoutMs request timeout in milliseconds
 * @param config the queue or warehouse configuration (bucket, region, credentials, prefix, ...),
 *     or a bridge's {@link BridgeConfig} as stored; {@code null} for HTTP destinations
 * @param fieldMapping warehouse column mapping, or {@code null}
 * @param routeCount routes pointing at this destination
 * @param hasSigningSecret whether Hookbase signs deliveries to this destination. Only {@code http}
 *     destinations are signed: one is created with a secret, and one without (created before
 *     signing existed) gets one from {@code destinations().rotateSecret()}. The secret itself is
 *     behind {@code destinations().revealSecret()}
 * @param signingSecret the plaintext signing secret ({@code whsec_...}): set on the {@code create}
 *     response of an {@code http} destination only, and shown only that once; {@code null} on
 *     every other response
 * @param purpose {@code live} (production delivery, the default) or {@code shadow} (receives
 *     sampled, scrubbed copies of production events through shadow routes, and never production
 *     delivery). Fixed when the destination is created. Read as {@code live} when the API sends
 *     none; a value the API adds later is kept as sent
 */
public record Destination(
        String id,
        String organizationId,
        String name,
        String slug,
        String type,
        String url,
        String method,
        Map<String, String> headers,
        String authType,
        JsonNode authConfig,
        int timeoutMs,
        DestinationThrottle throttle,
        boolean isActive,
        boolean useStaticIp,
        JsonNode config,
        List<DestinationFieldMapping> fieldMapping,
        Integer batchSize,
        Integer batchWindowSeconds,
        long deliveryCount,
        Integer routeCount,
        Long successCount,
        Long failureCount,
        String createdAt,
        String updatedAt,
        boolean hasSigningSecret,
        String signingSecret,
        String purpose) {

    public Destination {
        purpose = purpose == null ? "live" : purpose;
    }

    /**
     * A {@code live} destination: the constructor this record had before shadow traffic, kept so
     * code that builds one (a test stub, say) still compiles.
     */
    public Destination(
            String id,
            String organizationId,
            String name,
            String slug,
            String type,
            String url,
            String method,
            Map<String, String> headers,
            String authType,
            JsonNode authConfig,
            int timeoutMs,
            DestinationThrottle throttle,
            boolean isActive,
            boolean useStaticIp,
            JsonNode config,
            List<DestinationFieldMapping> fieldMapping,
            Integer batchSize,
            Integer batchWindowSeconds,
            long deliveryCount,
            Integer routeCount,
            Long successCount,
            Long failureCount,
            String createdAt,
            String updatedAt,
            boolean hasSigningSecret,
            String signingSecret) {
        this(id, organizationId, name, slug, type, url, method, headers, authType, authConfig, timeoutMs, throttle,
                isActive, useStaticIp, config, fieldMapping, batchSize, batchWindowSeconds, deliveryCount, routeCount,
                successCount, failureCount, createdAt, updatedAt, hasSigningSecret, signingSecret, null);
    }

    /** Credentials are printed as {@code <redacted>}, so logging this record is safe. */
    @Override
    public String toString() {
        return Redact.toString(this, Map.of("headers", Redact.Rule.HEADERS, "authConfig", Redact.Rule.KEYS,
                "config", Redact.Rule.KEYS, "signingSecret", Redact.Rule.SECRET));
    }
}
