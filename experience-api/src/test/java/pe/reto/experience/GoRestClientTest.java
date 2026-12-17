package pe.reto.experience;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import pe.reto.common.ApiException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import static org.assertj.core.api.Assertions.assertThat;

/** Tests provider statuses, data integrity, decoding and timeout without internet access. */
class GoRestClientTest {
    private static final String JSON = "Content-Type";

    /** Accepts a valid external identity. */
    @Test
    void acceptsUser() {
        StepVerifier.create(client(HttpStatus.OK, "{\"id\":1,\"name\":\"Verified\"}").findUser(1L))
                .assertNext(user -> assertThat(user.name()).isEqualTo("Verified")).verifyComplete();
    }

    /** Maps missing, invalid and unavailable provider responses. */
    @Test
    void rejectsProviderFailures() {
        verifyError(client(HttpStatus.NOT_FOUND, "{}"), "USER_NOT_FOUND");
        verifyError(client(HttpStatus.TOO_MANY_REQUESTS, "{}"), "GOREST_ERROR");
        verifyError(client(HttpStatus.OK, "{\"id\":2,\"name\":\"Wrong\"}"), "GOREST_INVALID_RESPONSE");
        verifyError(client(HttpStatus.OK, "{\"id\":1,\"name\":\"\"}"), "GOREST_INVALID_RESPONSE");
        verifyError(client(HttpStatus.OK, "not-json"), "GOREST_INVALID_RESPONSE");
        verifyError(client(HttpStatus.OK, ""), "GOREST_INVALID_RESPONSE");
    }

    /** Maps a stalled dependency to a gateway timeout. */
    @Test
    void timesOut() {
        WebClient.Builder builder = WebClient.builder().exchangeFunction(request -> Mono.never());
        verifyError(new GoRestClient(builder, "http://localhost", Duration.ofMillis(20)), "GOREST_TIMEOUT");
    }

    /** Builds a deterministic client response without making an actual network request. */
    private GoRestClient client(HttpStatus status, String body) {
        WebClient.Builder builder = WebClient.builder().exchangeFunction(request -> Mono.just(
                ClientResponse.create(status).header(JSON, MediaType.APPLICATION_JSON_VALUE).body(body).build()));
        return new GoRestClient(builder, "http://localhost", Duration.ofSeconds(1));
    }

    /** Asserts the public failure code. */
    private void verifyError(GoRestClient client, String code) {
        StepVerifier.create(client.findUser(1L)).expectErrorSatisfies(error -> {
            assertThat(error).isInstanceOf(ApiException.class);
            assertThat(((ApiException) error).code()).isEqualTo(code);
        }).verify();
    }
}
