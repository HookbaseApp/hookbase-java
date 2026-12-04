package app.hookbase.params;

import java.util.List;

/**
 * Body for {@code sources().create()}. {@code name} and {@code slug} are required.
 *
 * <p>The setters are exactly the fields {@code POST /api/sources} accepts; its schema is strict,
 * so an unknown key is a 400.
 */
public final class CreateSourceParams extends Params<CreateSourceParams> {
    public CreateSourceParams name(String name) {
        return set("name", name);
    }

    /** Forms the ingest URL, {@code /ingest/<org>/<slug>}, and cannot be changed later. */
    public CreateSourceParams slug(String slug) {
        return set("slug", slug);
    }

    /** Any string; see {@code KnownSourceProviders} for the values accepted today. */
    public CreateSourceParams provider(String provider) {
        return set("provider", provider);
    }

    public CreateSourceParams description(String description) {
        return set("description", description);
    }

    /**
     * What to supply depends on the provider (the catalog's
     * {@code signatureVerification.secretSource}; see {@code providers().get()}):
     *
     * <ul>
     *   <li>{@code provider}: the vendor issues it. Required for several ({@code standard-webhooks}
     *       and its aliases, {@code airtable}, {@code gitlab-signing-token},
     *       {@code supabase-auth-hooks}, {@code discord}, {@code sendgrid}); a missing or
     *       malformed one is a 400.
     *   <li>{@code operator}: omit it and the API generates one, returned once on the created source.
     *   <li>{@code either} ({@code tally}, {@code sumsub}, {@code launchdarkly}, {@code bitbucket},
     *       {@code jira}, {@code heroku}, {@code calendly}): the vendor issues a secret and also
     *       accepts one typed in. Omit it and the API generates one, returned once on the created
     *       source, to paste into the vendor; or paste the vendor's.
     *   <li>{@code public_key}: the vendor's public key (PEM or base64).
     *   <li>{@code built_in} ({@code wise}, {@code wise-sandbox}, {@code aws-sns}): send nothing;
     *       any secret is a 400.
     * </ul>
     */
    public CreateSourceParams signingSecret(String signingSecret) {
        return set("signingSecret", signingSecret);
    }

    /** Meta providers ({@code whatsapp}) only; a 400 for any other. Omit it and the API generates one. */
    public CreateSourceParams verifyToken(String verifyToken) {
        return set("verifyToken", verifyToken);
    }

    /** Reject events whose signature fails verification. Defaults to false. */
    public CreateSourceParams rejectInvalidSignatures(boolean rejectInvalidSignatures) {
        return set("rejectInvalidSignatures", rejectInvalidSignatures);
    }

    public CreateSourceParams rateLimitPerMinute(Integer rateLimitPerMinute) {
        return set("rateLimitPerMinute", rateLimitPerMinute);
    }

    /** {@code none}, {@code allowlist}, {@code denylist} or {@code both}. */
    public CreateSourceParams ipFilterMode(String ipFilterMode) {
        return set("ipFilterMode", ipFilterMode);
    }

    public CreateSourceParams ipAllowlist(List<String> ipAllowlist) {
        return set("ipAllowlist", ipAllowlist);
    }

    public CreateSourceParams ipDenylist(List<String> ipDenylist) {
        return set("ipDenylist", ipDenylist);
    }

    /** JSONPath expressions whose values are encrypted at rest. */
    public CreateSourceParams encryptFields(List<String> encryptFields) {
        return set("encryptFields", encryptFields);
    }

    /** JSONPath expressions whose values are masked in stored payloads. */
    public CreateSourceParams maskFields(List<String> maskFields) {
        return set("maskFields", maskFields);
    }

    public CreateSourceParams dedupEnabled(boolean dedupEnabled) {
        return set("dedupEnabled", dedupEnabled);
    }

    /** {@code auto} (the default), {@code provider_id}, {@code payload_hash}, {@code idempotency_key} or {@code none}. */
    public CreateSourceParams dedupStrategy(String dedupStrategy) {
        return set("dedupStrategy", dedupStrategy);
    }

    /** Deduplication window in hours, 1 to 168. */
    public CreateSourceParams dedupWindowHours(int dedupWindowHours) {
        return set("dedupWindowHours", dedupWindowHours);
    }

    /** Header to deduplicate on when {@code dedupStrategy} is {@code idempotency_key}. */
    public CreateSourceParams dedupCustomHeader(String dedupCustomHeader) {
        return set("dedupCustomHeader", dedupCustomHeader);
    }

    /** Payloads are never stored at rest. */
    public CreateSourceParams transientMode(boolean transientMode) {
        return set("transientMode", transientMode);
    }

    /**
     * Restrict the ingest endpoint to these HTTP verbs ({@code GET}, {@code POST}, {@code PUT},
     * {@code PATCH}, {@code DELETE}, {@code HEAD}). Omit or pass an empty list to accept any method.
     */
    public CreateSourceParams allowedMethods(List<String> allowedMethods) {
        return set("allowedMethods", allowedMethods);
    }

    /**
     * The provider-catalog entry this source is made from: an id from
     * {@code GET /api/catalog/providers} (at most 100 characters; anything else is a 400). The
     * dashboard's source templates set it. It is recorded on the source and cannot be changed later.
     * It tells a bridge destination that the sender is the vendor, whose addresses every customer
     * shares, so the source's IP allowlist does not count as verifying who sent an event.
     */
    public CreateSourceParams catalogProvider(String catalogProvider) {
        return set("catalogProvider", catalogProvider);
    }

    /**
     * How requests are checked: {@code signature} (the provider's own signature scheme, the
     * default), or a static credential instead: {@code bearer} ({@code Authorization: Bearer
     * <token>}), {@code basic} ({@code Authorization: Basic ...}) or {@code header} (the token in
     * the header named by {@link #verificationHeader}). The credential is {@code signingSecret}:
     * the token, or for {@code basic} {@code username:password} or its base64. Leave
     * {@code signingSecret} unset and the API generates one, returned once on the created source.
     * A typed credential must be 16 to 1024 visible ASCII characters with at least 8 different
     * ones. A header-auth source rejects requests without the credential unless
     * {@code rejectInvalidSignatures(false)} is set. Providers verified with a key they publish
     * ({@code wise}, {@code aws-sns}) can't use header auth.
     */
    public CreateSourceParams verificationMethod(String verificationMethod) {
        return set("verificationMethod", verificationMethod);
    }

    /**
     * For {@code verificationMethod("header")}, which needs it: the header the sender puts the token
     * in, e.g. {@code X-Webhook-Token}. Stored lowercase. A 400 with any other method, and for
     * headers Hookbase stores or reads itself ({@code content-type}, {@code webhook-id},
     * {@code cf-*}, {@code x-hookbase-*}...).
     */
    public CreateSourceParams verificationHeader(String verificationHeader) {
        return set("verificationHeader", verificationHeader);
    }
}
