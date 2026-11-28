package app.hookbase.params;

import java.util.List;

/**
 * Body for {@code sources().connect()}. {@code provider} and {@code credential} are required.
 *
 * <p>The setters are exactly the fields {@code PUT /api/sources/:id/connection} accepts; its schema
 * is strict, so an unknown key is a 400. Like every params class, {@link #toString()} names the
 * keys that are set and never their values, so printing one does not print the key.
 */
public final class ConnectSourceParams extends Params<ConnectSourceParams> {
    /**
     * {@code stripe}, {@code github} or {@code paddle}. It must match the source's own provider
     * when the source has one (a 400 otherwise: create a new source for another provider).
     */
    public ConnectSourceParams provider(String provider) {
        return set("provider", provider);
    }

    /**
     * The provider API key, 1-300 characters. Its prefix sets the connection's environment.
     *
     * <ul>
     *   <li>Stripe: a restricted key ({@code rk_live_} or {@code rk_test_}) with Webhook Endpoints:
     *       Write and Events: Read. A full secret key ({@code sk_}) is refused.
     *   <li>GitHub: a fine-grained personal access token ({@code github_pat_}) limited to the
     *       repository or organization, with Webhooks: Read and write.
     *   <li>Paddle: an API key ({@code pdl_live_apikey_} or {@code pdl_sdbx_apikey_}) with
     *       {@code notification_setting.write} and {@code notification.write}.
     * </ul>
     *
     * <p>Hookbase stores it encrypted and never returns it; the connection shows
     * {@code credentialHint} instead.
     */
    public ConnectSourceParams credential(String credential) {
        return set("credential", credential);
    }

    /**
     * Event types to subscribe the webhook to (1-300, each up to 100 characters), in the provider's
     * names: {@code invoice.paid} (Stripe), {@code pull_request} (GitHub),
     * {@code transaction.completed} (Paddle). Leave it out, or send {@code ["*"]} alone, for every
     * event.
     */
    public ConnectSourceParams events(List<String> events) {
        return set("events", events);
    }

    /** GitHub only: {@code "owner/repo"} (at most 140 characters). Set this or {@link #githubOrganization}, not both. */
    public ConnectSourceParams githubRepository(String githubRepository) {
        return set("githubRepository", githubRepository);
    }

    /** GitHub only: an organization name (at most 39 characters), for a webhook on all its repositories. */
    public ConnectSourceParams githubOrganization(String githubOrganization) {
        return set("githubOrganization", githubOrganization);
    }
}
