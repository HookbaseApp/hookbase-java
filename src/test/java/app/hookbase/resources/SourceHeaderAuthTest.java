package app.hookbase.resources;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.hookbase.Hookbase;
import app.hookbase.errors.ValidationException;
import app.hookbase.models.Source;
import app.hookbase.models.SourceWithSecret;
import app.hookbase.params.CreateSourceParams;
import app.hookbase.params.UpdateSourceParams;
import app.hookbase.testing.MockServer;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Source header auth: {@code verificationMethod} and {@code verificationHeader} on create, update
 * and the source models. The method is an open set, unset fields are never sent, {@code null}
 * clears the header, and the credential (the signing secret) is never printed.
 */
class SourceHeaderAuthTest {

    static final String TOKEN = "tok_9fK2mQ7xL4pR8vZ1";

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

    @Test
    void createSendsTheMethodAndHeaderAndReadsThemBack() {
        server.enqueue(201, """
                {"source":{"id":"src_h","slug":"hdr","provider":"custom","verificationMethod":"header",
                 "verificationHeader":"x-webhook-token","hasSigningSecret":true,"signingSecretLast4":"...Z1",
                 "rejectInvalidSignatures":true,"signingSecret":"%s"}}""".formatted(TOKEN));
        SourceWithSecret s = hookbase.sources().create(new CreateSourceParams()
                .name("Header").slug("hdr").provider("custom")
                .verificationMethod("header").verificationHeader("X-Webhook-Token").signingSecret(TOKEN));

        assertThat(server.last().body()).isEqualTo(MockServer.json("""
                {"name":"Header","slug":"hdr","provider":"custom","verificationMethod":"header",
                 "verificationHeader":"X-Webhook-Token","signingSecret":"%s"}""".formatted(TOKEN)));
        assertThat(s.verificationMethod()).isEqualTo("header");
        assertThat(s.verificationHeader()).isEqualTo("x-webhook-token");
        assertThat(s.signingSecret()).isEqualTo(TOKEN);
        assertThat(s.rejectInvalidSignatures()).isTrue();

        Source plain = s.toSource();
        assertThat(plain.verificationMethod()).isEqualTo("header");
        assertThat(plain.verificationHeader()).isEqualTo("x-webhook-token");
        assertThat(plain.connection()).isNull();

        assertThat(s.toString()).doesNotContain(TOKEN).contains("signingSecret=<redacted>")
                .contains("verificationMethod=header").contains("verificationHeader=x-webhook-token");
        assertThat(plain.toString()).doesNotContain(TOKEN);
    }

    @Test
    void neitherFieldIsSentUnlessSetAndTheMethodReadsAsSignatureWhenAbsent() {
        server.enqueue(201, "{\"source\":{\"id\":\"src_1\",\"slug\":\"gh\",\"provider\":\"github\"}}");
        SourceWithSecret s = hookbase.sources().create(new CreateSourceParams().name("GH").slug("gh").provider("github"));
        assertThat(server.last().body().has("verificationMethod")).isFalse();
        assertThat(server.last().body().has("verificationHeader")).isFalse();
        assertThat(s.verificationMethod()).isEqualTo("signature");
        assertThat(s.verificationHeader()).isNull();
        assertThat(s.toSource().verificationMethod()).isEqualTo("signature");

        server.enqueue(200, "{\"success\":true}");
        hookbase.sources().update("src_1", new UpdateSourceParams().name("GitHub"));
        assertThat(server.last().rawBody()).isEqualTo("{\"name\":\"GitHub\"}");
    }

    @Test
    void updateSendsTheMethodAloneAndNullClearsTheHeader() {
        server.enqueue(200, "{\"success\":true}");
        hookbase.sources().update("src_h", new UpdateSourceParams().verificationMethod("bearer"));
        assertThat(server.last().method()).isEqualTo("PATCH");
        assertThat(server.last().path()).isEqualTo("/api/sources/src_h");
        assertThat(server.last().rawBody()).isEqualTo("{\"verificationMethod\":\"bearer\"}");

        server.enqueue(200, "{\"success\":true}");
        hookbase.sources().update("src_h", new UpdateSourceParams().verificationMethod("signature")
                .verificationHeader(null).signingSecret("whsec_vendor"));
        assertThat(server.last().rawBody()).isEqualTo(
                "{\"verificationMethod\":\"signature\",\"verificationHeader\":null,\"signingSecret\":\"whsec_vendor\"}");

        server.enqueue(200, "{\"success\":true}");
        hookbase.sources().update("src_h", new UpdateSourceParams().verificationHeader("X-Other-Token"));
        assertThat(server.last().rawBody()).isEqualTo("{\"verificationHeader\":\"X-Other-Token\"}");
    }

    @Test
    void methodsNewerThanThisSdkRoundTripOnListAndGet() {
        server.enqueue(200, """
                {"sources":[{"id":"a","verificationMethod":"signature","verificationHeader":null},
                            {"id":"b","verificationMethod":"bearer"},
                            {"id":"c","verificationMethod":"header","verificationHeader":"x-token"},
                            {"id":"d","verificationMethod":"mtls"},
                            {"id":"e"}],
                 "pagination":{"total":5,"page":1,"pageSize":20}}""");
        List<Source> list = hookbase.sources().list().data();
        assertThat(list).extracting(Source::verificationMethod).containsExactly("signature", "bearer", "header", "mtls", "signature");
        assertThat(list).extracting(Source::verificationHeader).containsExactly(null, null, "x-token", null, null);

        server.enqueue(200, "{\"source\":{\"id\":\"b\",\"verificationMethod\":\"basic\",\"verificationHeader\":null}}");
        Source got = hookbase.sources().get("b");
        assertThat(got.verificationMethod()).isEqualTo("basic");
        assertThat(got.verificationHeader()).isNull();
    }

    @Test
    void theApisRefusalsSurface() {
        server.enqueue(400, "{\"error\":\"wise is verified with the key it publishes, so it can't use header auth. Keep verificationMethod \\\"signature\\\".\"}");
        assertThatThrownBy(() -> hookbase.sources().create(new CreateSourceParams().name("W").slug("w").provider("wise")
                .verificationMethod("header").verificationHeader("X-Token")))
                .isInstanceOfSatisfying(ValidationException.class, e -> assertThat(e.getMessage()).contains("can't use header auth"));

        server.enqueue(400, "{\"error\":\"Switching back to stripe signature needs its signing secret in the same update: send it as signingSecret.\"}");
        assertThatThrownBy(() -> hookbase.sources().update("src_s", new UpdateSourceParams().verificationMethod("signature")))
                .isInstanceOf(ValidationException.class).hasMessageContaining("needs its signing secret");
    }

    @Test
    void importPassesTheFieldsThrough() {
        server.enqueue(200, "{\"success\":true,\"imported\":[\"hdr\"],\"skipped\":[],\"errors\":[]}");
        hookbase.sources().importSources(List.of(Map.of("name", "Header", "slug", "hdr",
                "verificationMethod", "header", "verificationHeader", "X-Webhook-Token")));
        assertThat(server.last().body().get("sources").get(0).get("verificationMethod").asText()).isEqualTo("header");
        assertThat(server.last().body().get("sources").get(0).get("verificationHeader").asText()).isEqualTo("X-Webhook-Token");
    }

    @Test
    void theConstructorsFromBeforeHeaderAuthMakeSignatureSources() {
        List<String> none = List.of();
        Source v12 = new Source("s", "o", "n", "sl", "github", null, true, "...1234", false, false, true, null, true, null,
                "none", none, none, none, none, false, null, 24, null, false, none, 0, 0, null, "c", "u", null);
        Source v13 = new Source("s", "o", "n", "sl", "github", null, true, "...1234", false, false, true, null, true, null,
                "none", none, none, none, none, false, null, 24, null, false, none, 0, 0, null, "c", "u", null, null);
        SourceWithSecret withSecret = new SourceWithSecret("s", "o", "n", "sl", "github", null, true, "...1234", false,
                false, true, null, true, null, "none", none, none, none, none, false, null, 24, null, false, none, 0, 0,
                null, "c", "u", "whsec_x", null, null);
        assertThat(v12.verificationMethod()).isEqualTo("signature");
        assertThat(v12.verificationHeader()).isNull();
        assertThat(v13.verificationMethod()).isEqualTo("signature");
        assertThat(v13).isEqualTo(v12);
        assertThat(withSecret.verificationMethod()).isEqualTo("signature");
        assertThat(withSecret.toSource()).isEqualTo(v12);
    }
}
