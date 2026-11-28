package app.hookbase.resources;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.hookbase.Hookbase;
import app.hookbase.RequestOptions;
import app.hookbase.errors.ConflictException;
import app.hookbase.errors.HookbaseApiException;
import app.hookbase.errors.HookbaseTimeoutException;
import app.hookbase.errors.NotFoundException;
import app.hookbase.errors.RateLimitException;
import app.hookbase.errors.ValidationException;
import app.hookbase.internal.HttpTransport;
import app.hookbase.models.ConnectSourceResult;
import app.hookbase.models.DisconnectSourceResult;
import app.hookbase.models.EventDebugInfo;
import app.hookbase.models.EventDetail;
import app.hookbase.models.RecoveryItem;
import app.hookbase.models.Source;
import app.hookbase.models.SourceConnection;
import app.hookbase.params.ConnectSourceParams;
import app.hookbase.params.ListRecoveryItemsParams;
import app.hookbase.params.UpdateSourceConnectionParams;
import app.hookbase.testing.MockServer;
import app.hookbase.testing.TestClients;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Connected sources: {@code /api/sources/:id/connection}, its reconcile and items sub-paths, the
 * {@code connection} summary on a source and {@code recovery} on an event. Connecting (and
 * replacing the key) must never be resent after an ambiguous failure, and the key must never be
 * printed.
 */
class SourceConnectionTest {

    static final String KEY = "rk_live_51SuperSecretKeyValue";

    static final String CONNECTION = """
            {"id":"6f1c3c1e-0000-4000-8000-000000000001","provider":"stripe","environment":"live","status":"active",
             "credentialHint":"rk_live_…alue","credentialExpiresAt":null,"accountLabel":"Stripe (live mode)",
             "remoteId":"we_123","events":["invoice.paid","checkout.session.completed"],
             "priorSourceSettings":{"provider":null,"hadSigningSecret":true,"rejectInvalidSignatures":false,
                                    "dedupEnabled":null,"dedupStrategy":null,"dedupWindowHours":24,"dedupCustomHeader":null},
             "githubTarget":null,"reconcileEnabled":true,"running":false,
             "nextRunAt":"2026-11-27T12:15:00Z","lastRunAt":"2026-11-27T12:00:00Z",
             "lastRun":{"startedAt":"2026-11-27T12:00:00Z","finishedAt":"2026-11-27T12:00:03Z","found":4,
                        "alreadyReceived":1,"recovered":3,"requested":0,"gaveUp":0,"behind":false,
                        "stoppedReason":"caught_up","someFutureField":true},
             "lastError":null,"consecutiveFailures":0,"recoveredTotal":17,
             "createdAt":"2026-11-20T00:00:00Z","updatedAt":"2026-11-27T12:00:03Z","someFutureField":1}""";

    private MockServer server;
    private SourcesResource sources;
    private final List<Duration> sleeps = new ArrayList<>();

    @BeforeEach
    void start() {
        server = new MockServer();
        sources = TestClients.withSleeper(server.url(), 3, sleeps::add).sources();
    }

    @AfterEach
    void stop() {
        server.close();
    }

    // ---- the endpoints ---------------------------------------------------------------------------

    @Test
    void getConnectionUnwrapsTheConnectionAndEncodesTheId() {
        server.enqueue(200, "{\"connection\":" + CONNECTION + "}");
        SourceConnection c = sources.getConnection("my stripe");

        assertThat(server.last().method()).isEqualTo("GET");
        assertThat(server.last().path()).isEqualTo("/api/sources/my%20stripe/connection");
        assertThat(c.provider()).isEqualTo("stripe");
        assertThat(c.environment()).isEqualTo("live");
        assertThat(c.status()).isEqualTo("active");
        assertThat(c.credentialHint()).isEqualTo("rk_live_…alue");
        assertThat(c.credentialExpiresAt()).isNull();
        assertThat(c.accountLabel()).isEqualTo("Stripe (live mode)");
        assertThat(c.remoteId()).isEqualTo("we_123");
        assertThat(c.events()).containsExactly("invoice.paid", "checkout.session.completed");
        assertThat(c.priorSourceSettings().hadSigningSecret()).isTrue();
        assertThat(c.priorSourceSettings().rejectInvalidSignatures()).isFalse();
        assertThat(c.priorSourceSettings().dedupEnabled()).isNull();
        assertThat(c.priorSourceSettings().dedupWindowHours()).isEqualTo(24);
        assertThat(c.githubTarget()).isNull();
        assertThat(c.reconcileEnabled()).isTrue();
        assertThat(c.running()).isFalse();
        assertThat(c.nextRunAt()).isEqualTo("2026-11-27T12:15:00Z");
        assertThat(c.lastRun().found()).isEqualTo(4);
        assertThat(c.lastRun().recovered()).isEqualTo(3);
        assertThat(c.lastRun().stoppedReason()).isEqualTo("caught_up");
        assertThat(c.lastRun().droppedBefore()).isNull();
        assertThat(c.recoveredTotal()).isEqualTo(17);
        assertThat(c.updatedAt()).isEqualTo("2026-11-27T12:00:03Z");
    }

    @Test
    void getConnectionIsNullWhenTheSourceIsNotConnected() {
        server.enqueue(200, "{\"connection\":null}");
        assertThat(sources.getConnection("src_1")).isNull();
    }

    @Test
    void enumLikeValuesNewerThanThisSdkStillParse() {
        server.enqueue(200, """
                {"connection":{"provider":"shopify","environment":"staging","status":"paused",
                 "githubTarget":{"kind":"enterprise","org":"acme"},
                 "lastRun":{"stoppedReason":"maintenance"}}}""");
        SourceConnection c = sources.getConnection("src_1");
        assertThat(c.provider()).isEqualTo("shopify");
        assertThat(c.status()).isEqualTo("paused");
        assertThat(c.githubTarget().kind()).isEqualTo("enterprise");
        assertThat(c.githubTarget().org()).isEqualTo("acme");
        assertThat(c.lastRun().stoppedReason()).isEqualTo("maintenance");
        assertThat(c.events()).isEmpty();
    }

    @Test
    void connectPutsTheExactBodyAndReturnsTheConnectionAndWarnings() {
        server.enqueue(201, "{\"connection\":" + CONNECTION + ",\"warnings\":[\"Another webhook already delivers here.\"]}");
        ConnectSourceResult result = sources.connect("stripe", new ConnectSourceParams()
                .provider("stripe").credential(KEY).events(List.of("invoice.paid", "checkout.session.completed")));

        MockServer.Request req = server.last();
        assertThat(req.method()).isEqualTo("PUT");
        assertThat(req.path()).isEqualTo("/api/sources/stripe/connection");
        assertThat(req.body()).isEqualTo(MockServer.json("{\"provider\":\"stripe\",\"credential\":\"" + KEY
                + "\",\"events\":[\"invoice.paid\",\"checkout.session.completed\"]}"));
        assertThat(result.connection().id()).isEqualTo("6f1c3c1e-0000-4000-8000-000000000001");
        assertThat(result.warnings()).containsExactly("Another webhook already delivers here.");
    }

    @Test
    void connectToGithubSendsTheTargetAndToleratesMissingWarnings() {
        server.enqueue(201, """
                {"connection":{"provider":"github","environment":"live","status":"active",
                 "githubTarget":{"kind":"repo","owner":"acme","repo":"api"}}}""");
        ConnectSourceResult result = sources.connect("gh", new ConnectSourceParams()
                .provider("github").credential("github_pat_x").githubRepository("acme/api"));

        assertThat(server.last().body()).isEqualTo(MockServer.json(
                "{\"provider\":\"github\",\"credential\":\"github_pat_x\",\"githubRepository\":\"acme/api\"}"));
        assertThat(result.connection().githubTarget().owner()).isEqualTo("acme");
        assertThat(result.connection().githubTarget().repo()).isEqualTo("api");
        assertThat(result.warnings()).isEmpty();
    }

    @Test
    void updateConnectionPatchesAndUnwraps() {
        server.enqueue(200, "{\"connection\":" + CONNECTION + "}");
        SourceConnection c = sources.updateConnection("src_1", new UpdateSourceConnectionParams().reconcileEnabled(false));
        assertThat(server.last().method()).isEqualTo("PATCH");
        assertThat(server.last().path()).isEqualTo("/api/sources/src_1/connection");
        assertThat(server.last().rawBody()).isEqualTo("{\"reconcileEnabled\":false}");
        assertThat(c.credentialHint()).isEqualTo("rk_live_…alue");

        server.enqueue(200, "{\"connection\":" + CONNECTION + "}");
        sources.updateConnection("src_1", new UpdateSourceConnectionParams().credential(KEY).reconcileEnabled(true));
        assertThat(server.last().rawBody()).isEqualTo("{\"credential\":\"" + KEY + "\",\"reconcileEnabled\":true}");
    }

    @Test
    void disconnectReturnsWhatBecameOfTheWebhook() {
        server.enqueue(200, "{\"success\":true,\"remoteRemoved\":false,\"retrying\":true,"
                + "\"message\":\"Stripe could not be reached, so Hookbase will keep trying to remove the webhook.\"}");
        DisconnectSourceResult result = sources.disconnect("src_1");
        assertThat(server.last().method()).isEqualTo("DELETE");
        assertThat(server.last().path()).isEqualTo("/api/sources/src_1/connection");
        assertThat(server.last().rawBody()).isNull();
        assertThat(result).isEqualTo(new DisconnectSourceResult(true, false, true,
                "Stripe could not be reached, so Hookbase will keep trying to remove the webhook."));

        server.enqueue(404, "{\"error\":\"Source is not connected\"}");
        assertThatThrownBy(() -> sources.disconnect("src_1")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void runRecoveryPostsWithNoBody() {
        server.enqueue(202, "{\"queued\":true}");
        assertThat(sources.runRecovery("src_1")).isTrue();
        assertThat(server.last().method()).isEqualTo("POST");
        assertThat(server.last().path()).isEqualTo("/api/sources/src_1/connection/reconcile");
        assertThat(server.last().rawBody()).isNull();
    }

    @Test
    void aRefusedRecoveryRunCarriesItsCodeAndReason() {
        server.enqueue(409, "{\"error\":\"A run finished less than 5 minutes ago\",\"code\":\"RECONCILE_REFUSED\",\"reason\":\"too_soon\"}");
        assertThatThrownBy(() -> sources.runRecovery("src_1"))
                .isInstanceOfSatisfying(ConflictException.class, e -> {
                    assertThat(e.code()).isEqualTo("conflict"); // unchanged
                    assertThat(e.errorCode()).isEqualTo("RECONCILE_REFUSED");
                    assertThat(e.reason()).isEqualTo("too_soon");
                    assertThat(e.body()).containsEntry("reason", "too_soon");
                });
        // POST, and a 409 besides: never resent.
        assertThat(server.requests()).hasSize(1);
    }

    @Test
    void listRecoveryItemsSendsTheFiltersAndReadsItems() {
        server.enqueue(200, """
                {"items":[{"providerEventId":"evt_1","method":"self_ingest","status":"recovered","attempts":1,
                           "providerRef":null,"eventId":"6f1c3c1e-0000-4000-8000-0000000000e1",
                           "firstSeenAt":"2026-11-27T11:00:00Z","lastAttemptAt":"2026-11-27T11:00:01Z",
                           "recoveredAt":"2026-11-27T11:00:02Z"}]}""");
        List<RecoveryItem> items = sources.listRecoveryItems("src_1", new ListRecoveryItemsParams().status("recovered").limit(10));

        assertThat(server.last().method()).isEqualTo("GET");
        assertThat(server.last().path()).isEqualTo("/api/sources/src_1/connection/items");
        assertThat(server.last().query()).containsExactlyInAnyOrderEntriesOf(Map.of("status", "recovered", "limit", "10"));
        assertThat(items).containsExactly(new RecoveryItem("evt_1", "self_ingest", "recovered", 1, null,
                "6f1c3c1e-0000-4000-8000-0000000000e1", "2026-11-27T11:00:00Z", "2026-11-27T11:00:01Z", "2026-11-27T11:00:02Z"));

        server.enqueue(200, "{\"items\":[]}");
        assertThat(sources.listRecoveryItems("src_1")).isEmpty();
        assertThat(server.last().query()).isEmpty();
    }

    @Test
    void aSourceCarriesItsConnectionSummary() {
        String connected = SourcesResourceTest.SOURCE.replace("\"someFutureField\":1",
                "\"connection\":{\"provider\":\"stripe\",\"status\":\"credential_invalid\",\"environment\":\"test\",\"reconcileEnabled\":false}");
        server.enqueue(200, "{\"source\":" + connected + "}");
        Source s = sources.get("src_1");
        assertThat(s.connection().provider()).isEqualTo("stripe");
        assertThat(s.connection().status()).isEqualTo("credential_invalid");
        assertThat(s.connection().environment()).isEqualTo("test");
        assertThat(s.connection().reconcileEnabled()).isFalse();

        server.enqueue(200, "{\"sources\":[" + SourcesResourceTest.SOURCE + "],\"pagination\":{\"total\":1,\"page\":1,\"pageSize\":20}}");
        assertThat(sources.list().data().getFirst().connection()).isNull();
    }

    @Test
    void anEventCarriesHowRecoveryGotItThere() {
        Hookbase hookbase = TestClients.noSleep(server.url(), 0);
        server.enqueue(200, """
                {"event":{"id":"evt_1","status":"delivered",
                          "recovery":{"method":"redelivery","recoveredAt":"2026-11-27T11:00:02Z"}},
                 "payload":{},"transient":false,"deliveries":[]}""");
        EventDetail detail = hookbase.events().get("evt_1");
        assertThat(detail.recovery().method()).isEqualTo("redelivery");
        assertThat(detail.recovery().recoveredAt()).isEqualTo("2026-11-27T11:00:02Z");

        server.enqueue(200, """
                {"event":{"id":"evt_1","recovery":{"method":"replay","recoveredAt":"2026-11-27T11:00:02Z"}},
                 "payload":null,"transient":false,"deliveries":[]}""");
        EventDebugInfo info = hookbase.events().debug("evt_1");
        assertThat(info.event().recovery().method()).isEqualTo("replay");

        server.enqueue(200, "{\"event\":{\"id\":\"evt_2\",\"recovery\":null},\"payload\":null,\"transient\":false}");
        assertThat(hookbase.events().get("evt_2").recovery()).isNull();
    }

    // ---- errors ----------------------------------------------------------------------------------

    @Test
    void providerRefusalsAreValidationErrorsWithTheProviderCode() {
        server.enqueue(422, "{\"error\":\"Stripe refused the key: it lacks Webhook Endpoints: Write.\",\"code\":\"PROVIDER_PERMISSION_DENIED\"}");
        assertThatThrownBy(() -> sources.connect("src_1", new ConnectSourceParams().provider("stripe").credential(KEY)))
                .isInstanceOfSatisfying(ValidationException.class, e -> {
                    assertThat(e.status()).isEqualTo(422);
                    assertThat(e.code()).isEqualTo("validation_error"); // unchanged
                    assertThat(e.errorCode()).isEqualTo("PROVIDER_PERMISSION_DENIED");
                    assertThat(e.reason()).isNull();
                    assertThat(e.getMessage()).doesNotContain(KEY);
                    assertThat(e.toString()).doesNotContain(KEY);
                });

        server.enqueue(400, "{\"error\":\"Invalid input\",\"details\":{\"fieldErrors\":{\"credential\":[\"Required\"]}}}");
        assertThatThrownBy(() -> sources.connect("src_1", new ConnectSourceParams().provider("stripe")))
                .isInstanceOfSatisfying(ValidationException.class, e -> {
                    assertThat(e.errorCode()).isNull();
                    assertThat(e.fieldErrors()).containsEntry("credential", List.of("Required"));
                });
    }

    @Test
    void aConnectRateLimitExposesTheBodysRetryAfter() {
        server.enqueue(429, "{\"error\":\"Too many connect attempts\",\"code\":\"RATE_LIMITED\",\"retryAfter\":1800}",
                Map.of("Retry-After", "1800"));
        assertThatThrownBy(() -> sources.connect("src_1", new ConnectSourceParams().provider("stripe").credential(KEY)))
                .isInstanceOfSatisfying(RateLimitException.class, e -> {
                    assertThat(e.errorCode()).isEqualTo("RATE_LIMITED");
                    assertThat(e.retryAfter()).isEqualTo(Duration.ofSeconds(1800));
                    assertThat(e.body().get("retryAfter")).isEqualTo(1800);
                });
        // Longer than the SDK waits for, so thrown at once.
        assertThat(server.requests()).hasSize(1);
    }

    // ---- sent at most once -----------------------------------------------------------------------

    @Test
    void connectIsNotResentAfterA503() {
        server.otherwise(503, "{\"error\":\"Hookbase could not confirm the connect finished\",\"code\":\"CONNECT_OUTCOME_UNKNOWN\"}");
        assertThatThrownBy(() -> sources.connect("src_1", new ConnectSourceParams().provider("stripe").credential(KEY)))
                .isInstanceOfSatisfying(HookbaseApiException.class, e -> {
                    assertThat(e.status()).isEqualTo(503);
                    assertThat(e.code()).isEqualTo("CONNECT_OUTCOME_UNKNOWN");
                    assertThat(e.errorCode()).isEqualTo("CONNECT_OUTCOME_UNKNOWN");
                });
        assertThat(server.requests()).hasSize(1);
        assertThat(sleeps).isEmpty();
    }

    @Test
    void connectIsNotResentAfterA502EvenWithRetriesSetExplicitly() {
        server.otherwise(502, "{\"error\":\"Stripe timed out\",\"code\":\"PROVIDER_UNAVAILABLE\"}");
        assertThatThrownBy(() -> sources.connect("src_1", new ConnectSourceParams().provider("stripe").credential(KEY),
                RequestOptions.builder().retries(5).build()))
                .isInstanceOf(HookbaseApiException.class);
        assertThat(server.requests()).hasSize(1);
    }

    @Test
    void connectIsNotResentAfterATimeout() throws IOException {
        try (ServerSocket silent = new ServerSocket(0)) {
            SourcesResource s = TestClients.withSleeper("http://127.0.0.1:" + silent.getLocalPort(), 3, sleeps::add).sources();
            RequestOptions fast = RequestOptions.builder().timeout(Duration.ofMillis(200)).build();

            assertThatThrownBy(() -> s.connect("src_1", new ConnectSourceParams().provider("stripe").credential(KEY), fast))
                    .isInstanceOf(HookbaseTimeoutException.class);
            assertThat(sleeps).isEmpty();

            assertThatThrownBy(() -> s.updateConnection("src_1", new UpdateSourceConnectionParams().credential(KEY), fast))
                    .isInstanceOf(HookbaseTimeoutException.class);
            assertThat(sleeps).isEmpty();

            // Reads keep their retries.
            assertThatThrownBy(() -> s.getConnection("src_1", fast)).isInstanceOf(HookbaseTimeoutException.class);
            assertThat(sleeps).hasSize(3);
        }
    }

    @Test
    void connectIsStillRetriedAfterA429() {
        server.enqueue(429, "{\"error\":\"Slow down\",\"code\":\"RATE_LIMITED\",\"retryAfter\":0}", Map.of("Retry-After", "0"))
                .enqueue(201, "{\"connection\":" + CONNECTION + ",\"warnings\":[]}");
        ConnectSourceResult result = sources.connect("src_1", new ConnectSourceParams().provider("stripe").credential(KEY));
        assertThat(result.connection().status()).isEqualTo("active");
        assertThat(server.requests()).hasSize(2);
        assertThat(server.requests()).allSatisfy(r -> assertThat(r.method()).isEqualTo("PUT"));
        assertThat(sleeps).containsExactly(Duration.ZERO);
    }

    @Test
    void getConnectionIsStillRetriedAfterA503() {
        server.enqueue(503, "{\"error\":\"unavailable\"}").enqueue(200, "{\"connection\":" + CONNECTION + "}");
        assertThat(sources.getConnection("src_1").provider()).isEqualTo("stripe");
        assertThat(server.requests()).hasSize(2);
        assertThat(sleeps).hasSize(1);
    }

    @Test
    void anUpdateCarryingAKeyIsNotResentButAReconcileToggleIs() {
        server.enqueue(503, "{\"error\":\"unavailable\",\"code\":\"RATE_LIMIT_UNAVAILABLE\"}");
        assertThatThrownBy(() -> sources.updateConnection("src_1", new UpdateSourceConnectionParams().credential(KEY).reconcileEnabled(true)))
                .isInstanceOfSatisfying(HookbaseApiException.class, e -> assertThat(e.errorCode()).isEqualTo("RATE_LIMIT_UNAVAILABLE"));
        assertThat(server.requests()).hasSize(1);
        assertThat(sleeps).isEmpty();

        server.enqueue(503, "{\"error\":\"unavailable\"}").enqueue(200, "{\"connection\":" + CONNECTION + "}");
        sources.updateConnection("src_1", new UpdateSourceConnectionParams().reconcileEnabled(false));
        assertThat(server.requests()).hasSize(3);
        assertThat(sleeps).hasSize(1);
    }

    @Test
    void disconnectAndRecoveryReadsKeepTheUsualPolicy() {
        server.enqueue(503, "{}").enqueue(200, "{\"success\":true,\"remoteRemoved\":true,\"retrying\":false,\"message\":null}");
        assertThat(sources.disconnect("src_1").remoteRemoved()).isTrue();
        assertThat(server.requests()).hasSize(2);

        server.enqueue(503, "{}").enqueue(200, "{\"items\":[]}");
        assertThat(sources.listRecoveryItems("src_1")).isEmpty();
        assertThat(server.requests()).hasSize(4);
    }

    /** A test stub client gets the request as any other: the flag is the SDK transport's alone. */
    @Test
    void aStubApiClientStillReceivesConnect() {
        List<String> seen = new ArrayList<>();
        SourcesResource stubbed = new SourcesResource((method, path, query, body, options) -> {
            seen.add(method + " " + path);
            return MockServer.json("{\"connection\":{\"provider\":\"paddle\"},\"warnings\":[]}");
        });
        assertThat(stubbed.connect("src_1", new ConnectSourceParams().provider("paddle").credential("pdl_sdbx_apikey_x"))
                .connection().provider()).isEqualTo("paddle");
        assertThat(seen).containsExactly("PUT /api/sources/src_1/connection");
    }

    // ---- the key is never printed ----------------------------------------------------------------

    @Test
    void paramsNeverPrintTheKey() {
        ConnectSourceParams connect = new ConnectSourceParams().provider("stripe").credential(KEY).events(List.of("*"));
        assertThat(connect.toString()).doesNotContain(KEY).contains("credential").startsWith("ConnectSourceParams[");
        assertThat(String.valueOf(connect)).doesNotContain(KEY);

        UpdateSourceConnectionParams update = new UpdateSourceConnectionParams().credential(KEY).reconcileEnabled(true);
        assertThat(update.toString()).doesNotContain(KEY).contains("credential");
    }

    @Test
    void debugLoggingNeverWritesTheKey() {
        Logger logger = Logger.getLogger("app.hookbase");
        List<String> lines = new ArrayList<>();
        Handler handler = new Handler() {
            @Override
            public void publish(LogRecord record) {
                Object[] params = record.getParameters();
                lines.add(params == null ? record.getMessage() : java.text.MessageFormat.format(record.getMessage(), params));
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        };
        Level previous = logger.getLevel();
        logger.setLevel(Level.ALL);
        logger.addHandler(handler);
        try {
            HttpTransport debug = new HttpTransport("whr_secret", server.url(), Duration.ofSeconds(5), 2,
                    HttpClient.newHttpClient(), true, d -> {});
            SourcesResource s = new SourcesResource(debug);
            // A retried 429, then a provider refusal and an unknown outcome: every log line the SDK writes.
            server.enqueue(429, "{\"error\":\"Slow down\",\"code\":\"RATE_LIMITED\"}", Map.of("Retry-After", "0"))
                    .enqueue(201, "{\"connection\":" + CONNECTION + ",\"warnings\":[]}");
            s.connect("src_1", new ConnectSourceParams().provider("stripe").credential(KEY));
            server.enqueue(422, "{\"error\":\"Stripe refused the key\",\"code\":\"PROVIDER_CREDENTIAL_INVALID\"}");
            assertThatThrownBy(() -> s.updateConnection("src_1", new UpdateSourceConnectionParams().credential(KEY)))
                    .isInstanceOf(ValidationException.class);
            server.enqueue(503, "{\"error\":\"Hookbase could not confirm the connect finished\",\"code\":\"CONNECT_OUTCOME_UNKNOWN\"}");
            assertThatThrownBy(() -> s.connect("src_1", new ConnectSourceParams().provider("stripe").credential(KEY)))
                    .isInstanceOf(HookbaseApiException.class);
        } finally {
            logger.removeHandler(handler);
            logger.setLevel(previous);
        }
        assertThat(lines).anySatisfy(l -> assertThat(l).contains("PUT").contains("/api/sources/src_1/connection"));
        assertThat(lines).anySatisfy(l -> assertThat(l).contains("retrying"));
        assertThat(String.join("\n", lines)).doesNotContain(KEY).doesNotContain("whr_secret");
        // The key did go over the wire: the test would pass vacuously otherwise.
        assertThat(server.requests()).allSatisfy(r -> assertThat(r.rawBody()).contains(KEY));
    }
}
