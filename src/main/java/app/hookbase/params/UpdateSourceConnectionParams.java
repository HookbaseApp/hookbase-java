package app.hookbase.params;

/**
 * Body for {@code sources().updateConnection()}: set {@code credential}, {@code reconcileEnabled}
 * or both (at least one, or the API answers 400). Its schema is strict, so an unknown key is a
 * 400. {@link #toString()} names the keys that are set and never their values.
 */
public final class UpdateSourceConnectionParams extends Params<UpdateSourceConnectionParams> {
    /**
     * A replacement API key (1-300 characters) for the same provider account and environment, with
     * the permissions connect needs. Saving one sets the status back to {@code active}, clears
     * {@code lastError} and schedules a recovery run. A request carrying a key is sent at most
     * once (see {@code sources().updateConnection()}).
     */
    public UpdateSourceConnectionParams credential(String credential) {
        return set("credential", credential);
    }

    /** Turn recovery on or off. {@code true} needs a Pro or Business plan (a 403 otherwise). */
    public UpdateSourceConnectionParams reconcileEnabled(boolean reconcileEnabled) {
        return set("reconcileEnabled", reconcileEnabled);
    }
}
