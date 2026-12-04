package app.hookbase.resources;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.hookbase.Hookbase;
import app.hookbase.Page;
import app.hookbase.errors.ConflictException;
import app.hookbase.errors.ForbiddenException;
import app.hookbase.errors.HookbaseApiException;
import app.hookbase.errors.NotFoundException;
import app.hookbase.errors.ValidationException;
import app.hookbase.models.Destination;
import app.hookbase.models.EventDebugInfo;
import app.hookbase.models.Route;
import app.hookbase.models.ShadowDelivery;
import app.hookbase.params.CreateDestinationParams;
import app.hookbase.params.CreateRouteParams;
import app.hookbase.params.ListShadowDeliveriesParams;
import app.hookbase.params.ReplayDeliveryParams;
import app.hookbase.params.UpdateDestinationParams;
import app.hookbase.params.UpdateRouteParams;
import app.hookbase.testing.MockServer;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Shadow traffic: a destination's {@code purpose}, a route's {@code mode} and {@code sampleRate},
 * and {@code GET /api/routes/:id/shadow-deliveries}. The string sets are open, unset fields are
 * never sent, and the receiver's text in a copy is never printed.
 */
class ShadowTrafficTest {

    static final String COPY = """
            {"id":"9b2f0000-0000-4000-8000-000000000001","eventId":"evt_1","routeId":"rt_1","destinationId":"dst_s",
             "status":"failed","reason":"http_status","statusCode":503,"latencyMs":812,"error":"HTTP 503",
             "responseExcerpt":"upstream says Authorization: Bearer leaked","scrubbedValues":4,
             "createdAt":"2026-12-04T10:00:00.123456Z","completedAt":"2026-12-04T10:00:01Z","someFutureField":true}""";

    private MockServer server;
    private Hookbase hookbase;

    @BeforeEach
    void start() {
        server = new MockServer();
        hookbase = server.client();
    }

    @AfterEach
    void stop() {
        server.close();
    }

    // ---- destinations: purpose -----------------------------------------------------------------

    @Test
    void createSendsPurposeAndReadsItBack() {
        server.enqueue(201, "{\"destination\":{\"id\":\"dst_s\",\"type\":\"http\",\"purpose\":\"shadow\",\"hasSigningSecret\":true}}");
        Destination d = hookbase.destinations().create(new CreateDestinationParams()
                .name("Preview").url("https://shadow-sdk-test.invalid/hook").purpose("shadow"));
        assertThat(server.last().body()).isEqualTo(MockServer.json(
                "{\"name\":\"Preview\",\"url\":\"https://shadow-sdk-test.invalid/hook\",\"purpose\":\"shadow\",\"slug\":\"preview\"}"));
        assertThat(d.purpose()).isEqualTo("shadow");
    }

    @Test
    void purposeIsNotSentUnlessSetAndReadsAsLiveWhenAbsent() {
        server.enqueue(201, "{\"destination\":{\"id\":\"dst_1\",\"type\":\"http\"}}");
        Destination d = hookbase.destinations().create(new CreateDestinationParams().name("Live").url("https://example.com"));
        assertThat(server.last().body().has("purpose")).isFalse();
        assertThat(d.purpose()).isEqualTo("live");

        server.enqueue(200, "{\"success\":true}");
        hookbase.destinations().update("dst_1", new UpdateDestinationParams().name("Renamed"));
        assertThat(server.last().rawBody()).isEqualTo("{\"name\":\"Renamed\"}");
    }

    @Test
    void purposeOnUpdateIsSentOnlyWhenSetAndAChangeIsAConflict() {
        server.enqueue(200, "{\"success\":true}");
        hookbase.destinations().update("dst_s", new UpdateDestinationParams().url("https://b.example").purpose("shadow"));
        assertThat(server.last().rawBody()).isEqualTo("{\"url\":\"https://b.example\",\"purpose\":\"shadow\"}");

        server.enqueue(409, """
                {"error":"A destination's purpose can't change (this one is \\"shadow\\"). Create a new destination instead.",
                 "code":"PURPOSE_IMMUTABLE"}""");
        assertThatThrownBy(() -> hookbase.destinations().update("dst_s", new UpdateDestinationParams().purpose("live")))
                .isInstanceOfSatisfying(ConflictException.class, e -> {
                    assertThat(e.errorCode()).isEqualTo("PURPOSE_IMMUTABLE");
                    assertThat(e.getMessage()).contains("purpose can't change");
                });
    }

    @Test
    void purposeOnListAndGetKeepsAValueNewerThanThisSdk() {
        server.enqueue(200, """
                {"destinations":[{"id":"a","purpose":"live"},{"id":"b","purpose":"shadow"},{"id":"c","purpose":"canary"},{"id":"d"}],
                 "pagination":{"total":4,"page":1,"pageSize":20}}""");
        assertThat(hookbase.destinations().list().data()).extracting(Destination::purpose)
                .containsExactly("live", "shadow", "canary", "live");

        server.enqueue(200, "{\"destination\":{\"id\":\"b\",\"purpose\":\"shadow\"}}");
        assertThat(hookbase.destinations().get("b").purpose()).isEqualTo("shadow");
    }

    @Test
    void shadowRefusalsKeepTheirCodes() {
        server.enqueue(400, "{\"error\":\"A shadow destination must be an HTTP destination (type \\\"http\\\")\",\"code\":\"SHADOW_DESTINATION_HTTP_ONLY\"}");
        assertThatThrownBy(() -> hookbase.destinations().create(new CreateDestinationParams()
                .name("Q").type("sqs").purpose("shadow")))
                .isInstanceOfSatisfying(ValidationException.class, e -> assertThat(e.errorCode()).isEqualTo("SHADOW_DESTINATION_HTTP_ONLY"));

        server.enqueue(403, "{\"error\":\"Shadow traffic is available on Pro and Business plans\",\"code\":\"FEATURE_DISABLED\"}");
        assertThatThrownBy(() -> hookbase.destinations().create(new CreateDestinationParams()
                .name("P").url("https://p.example").purpose("shadow")))
                .isInstanceOfSatisfying(ForbiddenException.class, e -> assertThat(e.errorCode()).isEqualTo("FEATURE_DISABLED"));

        server.enqueue(400, "{\"error\":\"Replays can't target a shadow destination\",\"code\":\"SHADOW_DESTINATION_NOT_ALLOWED\"}");
        assertThatThrownBy(() -> hookbase.deliveries().replay("del_1", new ReplayDeliveryParams().destinationOverride("dst_s")))
                .isInstanceOfSatisfying(HookbaseApiException.class, e -> {
                    assertThat(e.status()).isEqualTo(400);
                    assertThat(e.errorCode()).isEqualTo("SHADOW_DESTINATION_NOT_ALLOWED");
                });
    }

    @Test
    void theDestinationConstructorFromBeforeShadowTrafficMakesALiveOne() {
        Destination d = new Destination("dst_1", "org_1", "D", "d", "http", "https://e.example", "POST", Map.of(), "none",
                null, 30000, null, true, false, null, List.of(), null, null, 0, 0, 0L, 0L, "c", "u", true, null);
        assertThat(d.purpose()).isEqualTo("live");
        assertThat(d.signingSecret()).isNull();
    }

    // ---- routes: mode and sampleRate -----------------------------------------------------------

    @Test
    void createSendsSampleRateAndModeAndReadsThemBack() {
        server.enqueue(201, "{\"route\":{\"id\":\"rt_s\",\"name\":\"Shadow\",\"mode\":\"shadow\",\"sampleRate\":0.25}}");
        Route r = hookbase.routes().create(new CreateRouteParams()
                .name("Shadow").sourceId("src_1").destinationId("dst_s").sampleRate(0.25).mode("shadow"));
        assertThat(server.last().rawBody()).isEqualTo(
                "{\"name\":\"Shadow\",\"sourceId\":\"src_1\",\"destinationId\":\"dst_s\",\"sampleRate\":0.25,\"mode\":\"shadow\"}");
        assertThat(r.mode()).isEqualTo("shadow");
        assertThat(r.sampleRate()).isEqualTo(0.25);
    }

    @Test
    void sampleRateAndModeAreNotSentUnlessSet() {
        server.enqueue(201, "{\"route\":{\"id\":\"rt_1\",\"mode\":\"live\",\"sampleRate\":null}}");
        Route r = hookbase.routes().create(new CreateRouteParams().name("Live").sourceId("src_1").destinationId("dst_1"));
        assertThat(server.last().body().has("sampleRate")).isFalse();
        assertThat(server.last().body().has("mode")).isFalse();
        assertThat(r.mode()).isEqualTo("live");
        assertThat(r.sampleRate()).isNull();

        server.enqueue(200, "{\"success\":true}");
        hookbase.routes().update("rt_1", new UpdateRouteParams().priority(3));
        assertThat(server.last().rawBody()).isEqualTo("{\"priority\":3}");
    }

    @Test
    void updateSendsSampleRateAsANumber() {
        server.enqueue(200, "{\"success\":true}");
        hookbase.routes().update("rt_s", new UpdateRouteParams().sampleRate(0.0001));
        assertThat(server.last().method()).isEqualTo("PATCH");
        assertThat(server.last().body().get("sampleRate").isNumber()).isTrue();
        assertThat(server.last().body().get("sampleRate").asDouble()).isEqualTo(0.0001);
        assertThat(server.last().body().size()).isEqualTo(1);

        server.enqueue(200, "{\"success\":true}");
        hookbase.routes().update("rt_s", new UpdateRouteParams().sampleRate(1));
        assertThat(server.last().rawBody()).isEqualTo("{\"sampleRate\":1.0}");
    }

    @Test
    void routeRefusalsKeepTheirCodes() {
        server.enqueue(400, "{\"error\":\"sampleRate applies only to a route to a shadow destination\",\"code\":\"SAMPLE_RATE_NOT_ALLOWED\"}");
        assertThatThrownBy(() -> hookbase.routes().update("rt_1", new UpdateRouteParams().sampleRate(0.5)))
                .isInstanceOfSatisfying(ValidationException.class, e -> assertThat(e.errorCode()).isEqualTo("SAMPLE_RATE_NOT_ALLOWED"));

        server.enqueue(400, "{\"error\":\"sampleRate must be a number from 0.0001 to 1\",\"code\":\"SAMPLE_RATE_INVALID\"}");
        assertThatThrownBy(() -> hookbase.routes().create(new CreateRouteParams().name("x").sourceId("s").destinationId("d").sampleRate(2)))
                .isInstanceOfSatisfying(ValidationException.class, e -> assertThat(e.errorCode()).isEqualTo("SAMPLE_RATE_INVALID"));

        server.enqueue(409, "{\"error\":\"A route can't move between a live and a shadow destination\",\"code\":\"ROUTE_PURPOSE_CONFLICT\"}");
        assertThatThrownBy(() -> hookbase.routes().update("rt_1", new UpdateRouteParams().destinationId("dst_s")))
                .isInstanceOfSatisfying(ConflictException.class, e -> assertThat(e.errorCode()).isEqualTo("ROUTE_PURPOSE_CONFLICT"));
    }

    @Test
    void modeAndSampleRateOnListAndGet() {
        server.enqueue(200, """
                {"routes":[{"id":"live","mode":"live","sampleRate":null},
                           {"id":"shadow","mode":"shadow","sampleRate":1},
                           {"id":"future","mode":"mirror","sampleRate":0.5},
                           {"id":"old"}],
                 "pagination":{"total":4,"page":1,"pageSize":20}}""");
        List<Route> routes = hookbase.routes().list().data();
        assertThat(routes).extracting(Route::mode).containsExactly("live", "shadow", "mirror", "live");
        assertThat(routes).extracting(Route::sampleRate).containsExactly(null, 1.0, 0.5, null);

        server.enqueue(200, "{\"route\":{\"id\":\"shadow\",\"mode\":\"shadow\",\"sampleRate\":0.0001,\"heldCount\":0}}");
        Route got = hookbase.routes().get("shadow");
        assertThat(got.mode()).isEqualTo("shadow");
        assertThat(got.sampleRate()).isEqualTo(0.0001);
    }

    @Test
    void theRouteConstructorFromBeforeShadowTrafficMakesALiveOne() {
        Route r = new Route("rt_1", "org_1", "R", "src_1", "dst_1", null, null, null, null, null, 0, true, null, null,
                null, null, null, false, false, false, null, null, List.of(), null, null, "c", "u", true, null, null);
        assertThat(r.mode()).isEqualTo("live");
        assertThat(r.sampleRate()).isNull();
    }

    @Test
    void eventDebugRouteEntriesCarryModeAndSampleRate() {
        server.enqueue(200, """
                {"event":{"id":"evt_1"},"filterEvaluations":[
                  {"routeId":"rt_1","routeName":"Live","hasFilter":false,"evaluation":null,"mode":"live","sampleRate":null},
                  {"routeId":"rt_s","routeName":"Shadow","hasFilter":false,"evaluation":null,"mode":"shadow","sampleRate":0.25,
                   "shadow":{"inSample":true,"note":"Shadow route, 25% sampled."}}]}""");
        EventDebugInfo info = hookbase.events().debug("evt_1");
        JsonNode live = info.filterEvaluations().get(0);
        JsonNode shadow = info.filterEvaluations().get(1);
        assertThat(live.get("mode").asText()).isEqualTo("live");
        assertThat(live.get("sampleRate").isNull()).isTrue();
        assertThat(shadow.get("sampleRate").asDouble()).isEqualTo(0.25);
        assertThat(shadow.path("shadow").path("inSample").asBoolean()).isTrue();
    }

    // ---- shadow deliveries ---------------------------------------------------------------------

    @Test
    void listShadowDeliveriesSendsLimitAndCursorAndBindsEveryField() {
        server.enqueue(200, "{\"shadowDeliveries\":[" + COPY + "],\"nextCursor\":\"c2\"}");
        Page<ShadowDelivery> page = hookbase.routes().listShadowDeliveries("rt 1",
                new ListShadowDeliveriesParams().limit(1).cursor("c1"));

        assertThat(server.last().method()).isEqualTo("GET");
        assertThat(server.last().path()).isEqualTo("/api/routes/rt%201/shadow-deliveries");
        assertThat(server.last().query()).isEqualTo(Map.of("limit", "1", "cursor", "c1"));
        assertThat(page.hasMore()).isTrue();
        assertThat(page.cursor()).isEqualTo("c2");
        assertThat(page.limit()).isEqualTo(1);
        assertThat(page.total()).isEqualTo(1);

        ShadowDelivery d = page.data().getFirst();
        assertThat(d.id()).isEqualTo("9b2f0000-0000-4000-8000-000000000001");
        assertThat(d.eventId()).isEqualTo("evt_1");
        assertThat(d.routeId()).isEqualTo("rt_1");
        assertThat(d.destinationId()).isEqualTo("dst_s");
        assertThat(d.status()).isEqualTo("failed");
        assertThat(d.reason()).isEqualTo("http_status");
        assertThat(d.statusCode()).isEqualTo(503);
        assertThat(d.latencyMs()).isEqualTo(812);
        assertThat(d.error()).isEqualTo("HTTP 503");
        assertThat(d.responseExcerpt()).contains("leaked");
        assertThat(d.scrubbedValues()).isEqualTo(4);
        assertThat(d.createdAt()).isEqualTo("2026-12-04T10:00:00.123456Z");
        assertThat(d.completedAt()).isEqualTo("2026-12-04T10:00:01Z");
    }

    @Test
    void statusesAndReasonsNewerThanThisSdkAndNullsParse() {
        server.enqueue(200, """
                {"shadowDeliveries":[
                  {"id":"a","eventId":"e","routeId":"r","destinationId":"d","status":"quarantined","reason":"new_reason",
                   "statusCode":null,"latencyMs":null,"error":null,"responseExcerpt":null,"scrubbedValues":null,
                   "createdAt":"2026-12-04T10:00:00Z","completedAt":null},
                  {"id":"b","eventId":"e","routeId":"r","destinationId":"d","status":"sending","reason":null,
                   "createdAt":"2026-12-04T10:00:00Z"}],
                 "nextCursor":null}""");
        Page<ShadowDelivery> page = hookbase.routes().listShadowDeliveries("r");
        assertThat(server.last().query()).isEmpty();
        assertThat(page.hasMore()).isFalse();
        assertThat(page.cursor()).isNull();
        assertThat(page.limit()).isEqualTo(50);
        ShadowDelivery a = page.data().get(0);
        assertThat(a.status()).isEqualTo("quarantined");
        assertThat(a.reason()).isEqualTo("new_reason");
        assertThat(a.statusCode()).isNull();
        assertThat(a.latencyMs()).isNull();
        assertThat(a.error()).isNull();
        assertThat(a.responseExcerpt()).isNull();
        assertThat(a.scrubbedValues()).isNull();
        assertThat(a.completedAt()).isNull();
        assertThat(page.data().get(1).status()).isEqualTo("sending");
    }

    @Test
    void anEmptyPageHasNoMore() {
        server.enqueue(200, "{\"shadowDeliveries\":[],\"nextCursor\":null}");
        Page<ShadowDelivery> page = hookbase.routes().listShadowDeliveries("rt_live", new ListShadowDeliveriesParams().limit(10));
        assertThat(page.data()).isEmpty();
        assertThat(page.hasMore()).isFalse();
        assertThat(page.cursor()).isNull();
        assertThat(hookbase.routes().listAllShadowDeliveries("rt_live").stream().toList()).isEmpty();
    }

    @Test
    void listAllShadowDeliveriesFollowsTheCursorUntilItIsNull() {
        server.enqueue(200, "{\"shadowDeliveries\":[{\"id\":\"1\"},{\"id\":\"2\"}],\"nextCursor\":\"k2\"}");
        server.enqueue(200, "{\"shadowDeliveries\":[{\"id\":\"3\"}],\"nextCursor\":null}");
        List<String> ids = hookbase.routes().listAllShadowDeliveries("rt_s").stream().map(ShadowDelivery::id).toList();

        assertThat(ids).containsExactly("1", "2", "3");
        assertThat(server.requests()).hasSize(2);
        assertThat(server.requests().get(0).path()).isEqualTo("/api/routes/rt_s/shadow-deliveries");
        assertThat(server.requests().get(0).query()).isEqualTo(Map.of("limit", "100"));
        assertThat(server.requests().get(1).query()).isEqualTo(Map.of("limit", "100", "cursor", "k2"));
    }

    @Test
    void listAllShadowDeliveriesStartsAtTheGivenCursorAndLimit() {
        server.enqueue(200, "{\"shadowDeliveries\":[{\"id\":\"9\"}],\"nextCursor\":null}");
        var all = hookbase.routes().listAllShadowDeliveries("rt_s", new ListShadowDeliveriesParams().limit(5).cursor("k7"));
        assertThat(all.stream().map(ShadowDelivery::id).toList()).containsExactly("9");
        assertThat(server.last().query()).isEqualTo(Map.of("limit", "5", "cursor", "k7"));
    }

    @Test
    void anUnknownRouteAndABadCursorAreTypedErrors() {
        server.enqueue(404, "{\"error\":\"Route not found\"}");
        assertThatThrownBy(() -> hookbase.routes().listShadowDeliveries("nope")).isInstanceOf(NotFoundException.class);

        server.enqueue(400, "{\"error\":\"Invalid cursor\",\"code\":\"INVALID_CURSOR\"}");
        assertThatThrownBy(() -> hookbase.routes().listShadowDeliveries("rt_s", new ListShadowDeliveriesParams().cursor("bogus")))
                .isInstanceOfSatisfying(ValidationException.class, e -> assertThat(e.errorCode()).isEqualTo("INVALID_CURSOR"));
    }

    @Test
    void theReceiversTextIsNeverPrinted() throws Exception {
        ShadowDelivery d = app.hookbase.internal.Json.MAPPER.readValue(COPY, ShadowDelivery.class);
        assertThat(d.toString())
                .doesNotContain("leaked").doesNotContain("HTTP 503")
                .contains("error=<redacted>").contains("responseExcerpt=<redacted>")
                .contains("status=failed").contains("reason=http_status").startsWith("ShadowDelivery[");
        assertThat(new ShadowDelivery("a", "e", "r", "d", "sending", null, null, null, null, null, null, "c", null).toString())
                .contains("error=null").contains("responseExcerpt=null");
    }
}
