package app.hookbase.models;

import java.util.List;

/**
 * An inbound source as the API returns it.
 *
 * <p>The signing secret is never included: responses carry {@code hasSigningSecret} and the last
 * four characters instead. The full value comes back exactly twice, from {@code sources().create()}
 * (a {@link SourceWithSecret}) and from {@code sources().revealSecret()}.
 *
 * <p>{@code hasSigningSecret == false} is not always a problem; check the two flags beside it.
 *
 * @param provider any string; see {@link KnownSourceProviders} for the values accepted today
 * @param signingSecretLast4 last four characters of the signing secret prefixed with {@code ...},
 *     or {@code null} when none is set
 * @param verifiesWithoutSecret the provider verifies with a key Hookbase already holds ({@code wise},
 *     {@code wise-sandbox}, {@code aws-sns}): there is no secret to set, and {@code hasSigningSecret}
 *     stays false on a fully verified source
 * @param awaitingSigningSecret the vendor issues the secret only once this URL is registered with it
 *     ({@code asana}, {@code notion}) and it has not been set yet; events are unverified until it is.
 *     For Notion, see {@code sources().getPendingVerification()}
 * @param rejectInvalidSignatures reject events whose signature fails verification; when false a
 *     failing event is flagged {@code signatureValid: false} and delivered anyway
 * @param ipFilterMode {@code none}, {@code allowlist}, {@code denylist} or {@code both}
 * @param encryptFields JSONPath expressions whose values are encrypted at rest
 * @param maskFields JSONPath expressions whose values are masked in stored payloads
 * @param dedupStrategy {@code auto} (the default), {@code provider_id}, {@code payload_hash},
 *     {@code idempotency_key} or {@code none}
 * @param dedupCustomHeader header to deduplicate on when {@code dedupStrategy} is
 *     {@code idempotency_key}
 * @param transientMode payloads are never stored at rest
 * @param allowedMethods HTTP verbs the ingest endpoint accepts ({@code GET}, {@code POST},
 *     {@code PUT}, {@code PATCH}, {@code DELETE}, {@code HEAD}); empty means any method
 * @param ingestUrl returned by {@code get()} and {@code create()}, not by {@code list()}
 * @param catalogProvider the provider-catalog entry ({@code GET /api/catalog/providers/:id}) the
 *     source was created from, e.g. a dashboard template; {@code null} when it was not created from
 *     one. Set only on create
 * @param connection the source's connection to its provider (Stripe, GitHub or Paddle), on
 *     {@code list()} and {@code get()}; {@code null} when it is not connected.
 *     {@code sources().getConnection()} has the whole of it
 * @param verificationMethod how requests are checked: {@code signature} (the provider's own
 *     signature scheme, the default), or a static credential, which is the source's signing
 *     secret: {@code bearer} ({@code Authorization: Bearer <secret>}), {@code basic}
 *     ({@code Authorization: Basic <base64(username:password)>}) or {@code header} (the secret
 *     in the header named by {@code verificationHeader}). Read as {@code signature} when the API
 *     sends none; a value the API adds later is kept as sent
 * @param verificationHeader for {@code header}: the header the sender puts the token in, stored
 *     lowercase; {@code null} for every other method
 */
public record Source(
        String id,
        String organizationId,
        String name,
        String slug,
        String provider,
        String description,
        boolean hasSigningSecret,
        String signingSecretLast4,
        boolean verifiesWithoutSecret,
        boolean awaitingSigningSecret,
        boolean rejectInvalidSignatures,
        Integer rateLimitPerMinute,
        boolean isActive,
        String customDomainId,
        String ipFilterMode,
        List<String> ipAllowlist,
        List<String> ipDenylist,
        List<String> encryptFields,
        List<String> maskFields,
        boolean dedupEnabled,
        String dedupStrategy,
        int dedupWindowHours,
        String dedupCustomHeader,
        boolean transientMode,
        List<String> allowedMethods,
        long eventCount,
        long routeCount,
        String ingestUrl,
        String createdAt,
        String updatedAt,
        String catalogProvider,
        SourceConnectionSummary connection,
        String verificationMethod,
        String verificationHeader) {

    /**
     * A {@code signature} source: the constructor this record had in 1.3, before header auth, kept
     * so code that builds one (a test stub, say) still compiles.
     */
    public Source(
            String id,
            String organizationId,
            String name,
            String slug,
            String provider,
            String description,
            boolean hasSigningSecret,
            String signingSecretLast4,
            boolean verifiesWithoutSecret,
            boolean awaitingSigningSecret,
            boolean rejectInvalidSignatures,
            Integer rateLimitPerMinute,
            boolean isActive,
            String customDomainId,
            String ipFilterMode,
            List<String> ipAllowlist,
            List<String> ipDenylist,
            List<String> encryptFields,
            List<String> maskFields,
            boolean dedupEnabled,
            String dedupStrategy,
            int dedupWindowHours,
            String dedupCustomHeader,
            boolean transientMode,
            List<String> allowedMethods,
            long eventCount,
            long routeCount,
            String ingestUrl,
            String createdAt,
            String updatedAt,
            String catalogProvider,
            SourceConnectionSummary connection) {
        this(id, organizationId, name, slug, provider, description, hasSigningSecret, signingSecretLast4,
                verifiesWithoutSecret, awaitingSigningSecret, rejectInvalidSignatures, rateLimitPerMinute, isActive,
                customDomainId, ipFilterMode, ipAllowlist, ipDenylist, encryptFields, maskFields, dedupEnabled,
                dedupStrategy, dedupWindowHours, dedupCustomHeader, transientMode, allowedMethods, eventCount,
                routeCount, ingestUrl, createdAt, updatedAt, catalogProvider, connection, null, null);
    }

    /**
     * A source with no connection: the constructor this record had before connected sources, kept
     * so code that builds one (a test stub, say) still compiles.
     */
    public Source(
            String id,
            String organizationId,
            String name,
            String slug,
            String provider,
            String description,
            boolean hasSigningSecret,
            String signingSecretLast4,
            boolean verifiesWithoutSecret,
            boolean awaitingSigningSecret,
            boolean rejectInvalidSignatures,
            Integer rateLimitPerMinute,
            boolean isActive,
            String customDomainId,
            String ipFilterMode,
            List<String> ipAllowlist,
            List<String> ipDenylist,
            List<String> encryptFields,
            List<String> maskFields,
            boolean dedupEnabled,
            String dedupStrategy,
            int dedupWindowHours,
            String dedupCustomHeader,
            boolean transientMode,
            List<String> allowedMethods,
            long eventCount,
            long routeCount,
            String ingestUrl,
            String createdAt,
            String updatedAt,
            String catalogProvider) {
        this(id, organizationId, name, slug, provider, description, hasSigningSecret, signingSecretLast4,
                verifiesWithoutSecret, awaitingSigningSecret, rejectInvalidSignatures, rateLimitPerMinute, isActive,
                customDomainId, ipFilterMode, ipAllowlist, ipDenylist, encryptFields, maskFields, dedupEnabled,
                dedupStrategy, dedupWindowHours, dedupCustomHeader, transientMode, allowedMethods, eventCount,
                routeCount, ingestUrl, createdAt, updatedAt, catalogProvider, null, null, null);
    }

    public Source {
        verificationMethod = verificationMethod == null ? "signature" : verificationMethod;
        ipAllowlist = ipAllowlist == null ? List.of() : List.copyOf(ipAllowlist);
        ipDenylist = ipDenylist == null ? List.of() : List.copyOf(ipDenylist);
        encryptFields = encryptFields == null ? List.of() : List.copyOf(encryptFields);
        maskFields = maskFields == null ? List.of() : List.copyOf(maskFields);
        allowedMethods = allowedMethods == null ? List.of() : List.copyOf(allowedMethods);
    }
}
