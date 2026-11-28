package app.hookbase.models;

/**
 * The source's settings before connect changed them ({@link SourceConnection#priorSourceSettings()}).
 * Disconnecting does not restore them.
 *
 * @param provider the source's provider before connect, or {@code null} when it had none
 * @param hadSigningSecret the source had a signing secret before connect replaced it
 */
public record SourceConnectionPriorSettings(
        String provider,
        boolean hadSigningSecret,
        Boolean rejectInvalidSignatures,
        Boolean dedupEnabled,
        String dedupStrategy,
        Integer dedupWindowHours,
        String dedupCustomHeader) {}
