package app.hookbase.models;

/**
 * How connected-source recovery got an event to its source, after the provider had failed to
 * deliver it ({@link EventDetail#recovery()}, {@link EventDebugEvent#recovery()}).
 *
 * @param method {@code self_ingest} (Stripe), {@code redelivery} (GitHub) or {@code replay} (Paddle)
 */
public record EventRecovery(String method, String recoveredAt) {}
