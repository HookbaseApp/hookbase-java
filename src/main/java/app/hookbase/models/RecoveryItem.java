package app.hookbase.models;

/**
 * An event recovery found missing for a source, and what became of it
 * ({@code sources().listRecoveryItems()}). Items are kept for 35 days after their last change.
 *
 * @param providerEventId the provider's event id: {@code evt_...} (Stripe), the delivery guid
 *     (GitHub), the event id (Paddle)
 * @param method {@code self_ingest} (Hookbase fetched the Stripe event and ingested it),
 *     {@code redelivery} (GitHub was asked to redeliver) or {@code replay} (Paddle was asked to
 *     replay the notification)
 * @param status {@code pending} (requested or to be retried, not arrived yet), {@code recovered}
 *     (it reached the source) or {@code gave_up} (3 attempts failed, or the provider no longer has
 *     it)
 * @param providerRef the provider's id for the delivery (GitHub) or notification (Paddle) that was
 *     retried; {@code null} for Stripe
 * @param eventId the Hookbase event it arrived as, when known
 */
public record RecoveryItem(
        String providerEventId,
        String method,
        String status,
        int attempts,
        String providerRef,
        String eventId,
        String firstSeenAt,
        String lastAttemptAt,
        String recoveredAt) {}
