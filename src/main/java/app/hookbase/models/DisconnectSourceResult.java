package app.hookbase.models;

/**
 * What {@code sources().disconnect()} returns. A provider failure does not fail the disconnect;
 * these fields say what became of the webhook.
 *
 * @param remoteRemoved the provider's webhook is gone (or already was)
 * @param retrying the webhook could not be removed now (the provider was unreachable or
 *     rate-limited, or a stalled connect is being cleaned up); Hookbase keeps trying in the
 *     background
 * @param message what happened to the webhook when it was not removed, e.g. that it must be
 *     deleted at the provider; {@code null} when it was removed
 */
public record DisconnectSourceResult(boolean success, boolean remoteRemoved, boolean retrying, String message) {}
