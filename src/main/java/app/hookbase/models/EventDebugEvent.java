package app.hookbase.models;

/**
 * The event summary inside {@link EventDebugInfo}.
 *
 * @param signatureIssue {@code unsigned} when the sender attached no signature at all (as opposed
 *     to one that did not match), otherwise {@code null}
 * @param recovery set when the provider had failed to deliver the event and connected-source
 *     recovery got it to the source; otherwise {@code null}
 */
public record EventDebugEvent(
        String id,
        String sourceId,
        String sourceName,
        String sourceSlug,
        String provider,
        String eventType,
        String payloadHash,
        String ipAddress,
        Boolean signatureValid,
        String receivedAt,
        String signatureIssue,
        EventRecovery recovery) {

    /**
     * An event with no {@code recovery}: the constructor this record had before connected sources,
     * kept so code that builds one (a test stub, say) still compiles.
     */
    public EventDebugEvent(
            String id,
            String sourceId,
            String sourceName,
            String sourceSlug,
            String provider,
            String eventType,
            String payloadHash,
            String ipAddress,
            Boolean signatureValid,
            String receivedAt,
            String signatureIssue) {
        this(id, sourceId, sourceName, sourceSlug, provider, eventType, payloadHash, ipAddress, signatureValid,
                receivedAt, signatureIssue, null);
    }
}
