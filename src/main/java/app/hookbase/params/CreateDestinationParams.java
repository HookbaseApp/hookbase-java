package app.hookbase.params;

import app.hookbase.models.DestinationFieldMapping;
import app.hookbase.models.DestinationThrottle;
import java.util.List;
import java.util.Map;

/**
 * Body for {@code destinations().create()}. {@code name} is required, and {@code url} for
 * {@code http} destinations. A {@code bridge} destination takes a {@code config} and no
 * {@code url}, {@code headers}, {@code authType} or {@code useStaticIp}.
 */
public final class CreateDestinationParams extends Params<CreateDestinationParams> {
    public CreateDestinationParams name(String name) {
        return set("name", name);
    }

    /**
     * URL-safe identifier, {@code ^[a-z0-9-]+$}, max 50 characters. Required by the API; leave it
     * unset (or blank) and one is derived from {@code name}, the same way every Hookbase SDK
     * derives it ({@code "Café EU"} gives {@code "cafe-eu"}). Set it explicitly whenever the slug
     * matters: it cannot be changed afterwards. A slug you set is sent unchanged.
     */
    public CreateDestinationParams slug(String slug) {
        return set("slug", slug);
    }

    /**
     * {@code http} (the default), a queue ({@code sqs}, {@code eventbridge}, {@code servicebus},
     * {@code pubsub}, {@code oci_queue}), a warehouse ({@code s3}, {@code r2}, {@code gcs},
     * {@code azure_blob}) or {@code bridge}, which publishes each delivery as an outbound event
     * (configure it with {@link app.hookbase.models.BridgeConfig}).
     */
    public CreateDestinationParams type(String type) {
        return set("type", type);
    }

    /** Required for {@code http}; queue, warehouse and bridge destinations leave it unset. */
    public CreateDestinationParams url(String url) {
        return set("url", url);
    }

    /** {@code GET}, {@code POST} (the default), {@code PUT}, {@code PATCH} or {@code DELETE}. */
    public CreateDestinationParams method(String method) {
        return set("method", method);
    }

    /** Sent as a name-to-value record, the shape the destinations API takes. */
    public CreateDestinationParams headers(Map<String, String> headers) {
        return set("headers", headers);
    }

    /** {@code none}, {@code basic}, {@code bearer}, {@code api_key} or {@code custom_header}. */
    public CreateDestinationParams authType(String authType) {
        return set("authType", authType);
    }

    /** Credentials for {@code authType}, e.g. {@code {"token": "..."}}. String values only. */
    public CreateDestinationParams authConfig(Map<String, String> authConfig) {
        return set("authConfig", authConfig);
    }

    /** Request timeout in milliseconds, 1000-60000. The API defaults to 30000. */
    public CreateDestinationParams timeoutMs(int timeoutMs) {
        return set("timeoutMs", timeoutMs);
    }

    public CreateDestinationParams throttle(DestinationThrottle throttle) {
        return set("throttle", throttle);
    }

    /**
     * Queue or warehouse configuration: for {@code s3} {@code bucket}, {@code region},
     * {@code accessKeyId}, {@code secretAccessKey}; for {@code r2} {@code bucket}; for {@code gcs}
     * {@code bucket}, {@code projectId}, {@code serviceAccountKey}; for {@code azure_blob}
     * {@code accountName}, {@code accountKey}, {@code containerName}; warehouses also take
     * {@code prefix}, {@code fileFormat} ({@code json}/{@code jsonl}) and {@code partitionBy}
     * ({@code date}/{@code hour}/{@code source}). For {@code bridge}, pass
     * {@link app.hookbase.models.BridgeConfig#toMap()}.
     */
    public CreateDestinationParams config(Map<String, ?> config) {
        return set("config", config);
    }

    /** Warehouse column mapping, at most 50 entries. */
    public CreateDestinationParams fieldMapping(List<DestinationFieldMapping> fieldMapping) {
        return set("fieldMapping", fieldMapping);
    }

    public CreateDestinationParams useStaticIp(boolean useStaticIp) {
        return set("useStaticIp", useStaticIp);
    }

    /** Warehouse batch size, 1-1000. */
    public CreateDestinationParams batchSize(int batchSize) {
        return set("batchSize", batchSize);
    }

    /** Warehouse batch window in seconds, 0-300. */
    public CreateDestinationParams batchWindowSeconds(int batchWindowSeconds) {
        return set("batchWindowSeconds", batchWindowSeconds);
    }

    /**
     * {@code live} (the default when unset) or {@code shadow}. A shadow destination receives only
     * sampled copies of production events, with personal data replaced by fakes, through shadow
     * routes, and never production delivery: point one at a dev tunnel or a preview deployment.
     * Pro and Business plans ({@code ForbiddenException} otherwise). It must be an {@code http}
     * destination without a static IP, and its URL an external host or exactly one of the
     * organization's own tunnel URLs ({@code .../t/<subdomain>...}); the API answers 400 otherwise
     * (e.g. {@code errorCode()} {@code SHADOW_DESTINATION_HTTP_ONLY}). The purpose cannot be
     * changed later.
     */
    public CreateDestinationParams purpose(String purpose) {
        return set("purpose", purpose);
    }
}
