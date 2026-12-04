package app.hookbase.params;

/** Paging for {@code routes().listShadowDeliveries()} / {@code listAllShadowDeliveries()}. */
public final class ListShadowDeliveriesParams extends Params<ListShadowDeliveriesParams> {
    /** Entries per page, 1 to 100 (default 50 on {@code listShadowDeliveries}, 100 on {@code listAllShadowDeliveries}). */
    public ListShadowDeliveriesParams limit(int limit) {
        return set("limit", limit);
    }

    /** The {@code cursor} from the previous page. */
    public ListShadowDeliveriesParams cursor(String cursor) {
        return set("cursor", cursor);
    }
}
