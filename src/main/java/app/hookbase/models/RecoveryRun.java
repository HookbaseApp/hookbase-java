package app.hookbase.models;

/**
 * The result of one recovery run ({@link SourceConnection#lastRun()}).
 *
 * @param found events the provider listed as not delivered
 * @param alreadyReceived events the source turned out to have received after all
 * @param recovered events that reached the source: Stripe events Hookbase ingested, and earlier
 *     redeliveries or replays that have since arrived
 * @param requested redeliveries (GitHub) and replays (Paddle) requested
 * @param gaveUp events given up on: 3 attempts failed, or the provider no longer has them
 * @param behind there is more to scan; the next run is due within 2 minutes instead of 15
 * @param stoppedReason why the run ended: {@code caught_up}, {@code behind}, {@code rate_limited},
 *     {@code credential_invalid}, {@code provider_error}, {@code needs_action} (something on the
 *     provider or source has to change; {@code lastError} says what), {@code source_unavailable}
 *     (the source is disabled), {@code ingest_error} or {@code internal_error}. Any other string
 *     may appear later
 * @param droppedBefore Stripe only: the scan skipped events from before this time, which were past
 *     the lookback window; {@code null} otherwise
 */
public record RecoveryRun(
        String startedAt,
        String finishedAt,
        int found,
        int alreadyReceived,
        int recovered,
        int requested,
        int gaveUp,
        boolean behind,
        String stoppedReason,
        String droppedBefore) {}
