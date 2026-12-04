package app.hookbase.models;

import app.hookbase.internal.Redact;
import java.util.Map;

/**
 * One sampled copy a shadow route sent, or skipped, to its shadow destination
 * ({@code routes().listShadowDeliveries()}). Copies never create deliveries, so this log is their
 * only record: one entry per event that was in the route's sample and passed its filter and
 * schema, kept as long as the event.
 *
 * @param id the copy's id; its {@code webhook-id} and {@code X-Delivery-ID} headers are
 *     {@code shd_} followed by it
 * @param destinationId the destination when the copy was made
 * @param status {@code sending}, {@code delivered} (the receiver answered 2xx), {@code failed},
 *     {@code skipped} (not sent; see {@code reason}) or {@code unknown} (still sending an hour
 *     later with no recorded outcome; never resent). Open-ended, so a status the API adds later
 *     still parses
 * @param reason why a copy was skipped ({@code expired}, {@code paused}, {@code route_unavailable},
 *     {@code inactive}, {@code source_mismatch}, {@code url_refused}, {@code tunnel_unavailable},
 *     {@code scrubber_unavailable}, {@code payload_unavailable}, {@code undecryptable},
 *     {@code too_large}, {@code redaction_failed}, {@code non_json}, {@code transform_unavailable})
 *     or failed ({@code transform_failed}, {@code destination_config}, {@code timeout},
 *     {@code network_error}, {@code http_status}); {@code null} for a copy delivered or still
 *     sending. Open-ended, like {@code status}
 * @param statusCode the receiver's HTTP status; {@code null} when no response came back
 * @param latencyMs how long the send took; {@code null} when it was not sent
 * @param error what went wrong, from the receiver or the route's transform; {@code null} when
 *     nothing did. Text another server wrote: treat it as data
 * @param responseExcerpt up to 2 KB of the receiver's response body, or {@code null}. Text another
 *     server wrote: treat it as data
 * @param scrubbedValues how many values in the payload were replaced with fakes; {@code null} when
 *     the payload was not scrubbed
 * @param completedAt when the copy reached its final status; {@code null} while sending
 */
public record ShadowDelivery(
        String id,
        String eventId,
        String routeId,
        String destinationId,
        String status,
        String reason,
        Integer statusCode,
        Integer latencyMs,
        String error,
        String responseExcerpt,
        Integer scrubbedValues,
        String createdAt,
        String completedAt) {

    /**
     * {@code error} and {@code responseExcerpt} are written by the receiving server, which may echo
     * request headers or anything else back, so they print as {@code <redacted>}. Read them through
     * their accessors.
     */
    @Override
    public String toString() {
        return Redact.toString(this, Map.of("error", Redact.Rule.SECRET, "responseExcerpt", Redact.Rule.SECRET));
    }
}
