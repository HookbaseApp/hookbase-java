package app.hookbase.models;

import java.util.List;

/**
 * What {@code sources().connect()} returns.
 *
 * @param warnings anything to fix at the provider or on the source: other webhooks that already
 *     deliver to this source (they sign with a different secret, so their deliveries now fail
 *     verification), or a Stripe source's IP allowlist, which would block recovered events. Empty
 *     when there is nothing to fix
 */
public record ConnectSourceResult(SourceConnection connection, List<String> warnings) {
    public ConnectSourceResult {
        warnings = warnings == null ? List.of() : List.copyOf(warnings);
    }
}
