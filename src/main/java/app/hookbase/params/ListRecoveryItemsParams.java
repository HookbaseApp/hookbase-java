package app.hookbase.params;

/** Filters for {@code sources().listRecoveryItems()}. */
public final class ListRecoveryItemsParams extends Params<ListRecoveryItemsParams> {
    /** Only items with this status: {@code pending}, {@code recovered} or {@code gave_up}. Leave it out for all. */
    public ListRecoveryItemsParams status(String status) {
        return set("status", status);
    }

    /** 1 to 100; the API defaults to 50. */
    public ListRecoveryItemsParams limit(int limit) {
        return set("limit", limit);
    }
}
