package app.hookbase.models;

/**
 * What a {@link Source} shows of its provider connection ({@link Source#connection()}).
 * {@code sources().getConnection()} has the whole of it.
 *
 * @param provider {@code stripe}, {@code github} or {@code paddle}
 * @param status as on {@link SourceConnection#status()}
 * @param environment as on {@link SourceConnection#environment()}
 * @param reconcileEnabled recovery is on
 */
public record SourceConnectionSummary(String provider, String status, String environment, boolean reconcileEnabled) {}
