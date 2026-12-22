package app.hookbase.params;

import java.util.List;

/** Body for {@code filters().update()}. Only the fields you set are changed; set {@code description} to {@code null} to clear it. */
public final class UpdateFilterParams extends Params<UpdateFilterParams> {
    public UpdateFilterParams name(String name) {
        return set("name", name);
    }

    public UpdateFilterParams description(String description) {
        return set("description", description);
    }

    /** Replaces all conditions; see {@link CreateFilterParams#conditions(List)}. */
    public UpdateFilterParams conditions(List<?> conditions) {
        return set("conditions", conditions);
    }

    /** {@code AND} or {@code OR}. */
    public UpdateFilterParams logic(String logic) {
        return set("logic", logic);
    }

    /**
     * Turn the filter off or back on (a filter is always created on). While it is off, routes that
     * use it by filter id forward every event that passes their schema, which can mean more
     * deliveries; inline route conditions are unaffected. {@code true} re-checks the saved
     * conditions and is a 400 if a saved regex is unsafe: send new {@link #conditions(List)} with it.
     */
    public UpdateFilterParams isActive(boolean isActive) {
        return set("isActive", isActive);
    }
}
