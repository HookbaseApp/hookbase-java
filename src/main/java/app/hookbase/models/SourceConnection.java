package app.hookbase.models;

import java.util.List;

/**
 * A source's connection to its provider ({@code sources().getConnection()}): the webhook Hookbase
 * registered with the stored API key, and the state of recovery. The key itself is never returned.
 *
 * <p>The enum-like fields are plain strings, so a value newer than this SDK still parses.
 *
 * @param provider {@code stripe}, {@code github} or {@code paddle}
 * @param environment from the key: {@code live} or {@code test} (Stripe), {@code live} (GitHub),
 *     {@code live} or {@code sandbox} (Paddle)
 * @param status {@code pending} (a connect is in progress), {@code active} (registered and in use),
 *     {@code error} (the last recovery run failed; see {@code lastError}) or
 *     {@code credential_invalid} (the provider refused the stored key; replace it with
 *     {@code sources().updateConnection()})
 * @param credentialHint the key's prefix and its last 4 characters, e.g. {@code rk_live_…a1b2}
 * @param credentialExpiresAt when the key expires, where the provider says (GitHub fine-grained
 *     tokens); {@code null} otherwise
 * @param accountLabel the provider account: {@code Stripe (live mode)}, the GitHub
 *     {@code owner/repo} or organization, {@code Paddle (sandbox)}; {@code null} while a connect is
 *     pending
 * @param remoteId the provider's id for the webhook Hookbase created; {@code null} until it is
 *     registered
 * @param events the event types the webhook was registered with; {@code ["*"]} for every event (for
 *     Paddle, {@code "*"} is stored as the list of event names it stood for)
 * @param priorSourceSettings the source's settings before connect changed them; {@code null} while
 *     a connect is pending
 * @param githubTarget GitHub only: where the webhook is; {@code null} for other providers
 * @param reconcileEnabled recovery is on. On from connect; it runs only on Pro and Business plans
 * @param running a recovery run (or a cleanup attempt) is in progress
 * @param nextRunAt when recovery is next due; {@code null} when recovery is off or the status is
 *     {@code pending} or {@code credential_invalid}
 * @param lastRun the last recovery run's result; {@code null} before the first run
 * @param lastError why the last run failed, while the status is {@code error} or
 *     {@code credential_invalid}
 * @param recoveredTotal events recovery has got to the source since connect
 */
public record SourceConnection(
        String id,
        String provider,
        String environment,
        String status,
        String credentialHint,
        String credentialExpiresAt,
        String accountLabel,
        String remoteId,
        List<String> events,
        SourceConnectionPriorSettings priorSourceSettings,
        SourceConnectionGithubTarget githubTarget,
        boolean reconcileEnabled,
        boolean running,
        String nextRunAt,
        String lastRunAt,
        RecoveryRun lastRun,
        String lastError,
        int consecutiveFailures,
        long recoveredTotal,
        String createdAt,
        String updatedAt) {

    public SourceConnection {
        events = events == null ? List.of() : List.copyOf(events);
    }
}
