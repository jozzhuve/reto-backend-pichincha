package pe.reto.experience;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import pe.reto.common.ApiException;
import pe.reto.common.Contracts.ConversionCommand;
import pe.reto.common.Contracts.ConversionRequest;
import pe.reto.common.ConversionValidationException;
import pe.reto.experience.UserDirectory.User;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Tests that external user identity is verified before persistence is requested. */
class ConversionServiceTest {
    private final UserDirectory users = mock(UserDirectory.class);
    private final ExchangeGateway support = mock(ExchangeGateway.class);
    private final ConversionService service = new ConversionService(users, support);

    /** Forwards verified identity and authenticated actor to the gateway. */
    @Test
    void forwardsVerifiedIdentity() {
        when(users.findUser(1L)).thenReturn(Mono.just(new User(1L, "Verified User")));
        when(support.convert(any(ConversionCommand.class), eq("actor"))).thenReturn(Mono.empty());
        StepVerifier.create(service.convert(new ConversionRequest(1L, BigDecimal.TEN, "USD", "PEN"), "actor"))
                .verifyComplete();
        verify(support).convert(new ConversionCommand(1L, "Verified User", BigDecimal.TEN, "USD", "PEN"), "actor");
    }

    /** Stops before remote calls when the currency pair is invalid. */
    @Test
    void rejectsInvalidPair() {
        StepVerifier.create(service.convert(new ConversionRequest(1L, BigDecimal.ONE, "USD", "USD"), "actor"))
                .expectError(ConversionValidationException.class).verify();
        verifyNoInteractions(users, support);
    }

    /** Stops before persistence when external identity is absent. */
    @Test
    void rejectsMissingUser() {
        when(users.findUser(1L)).thenReturn(Mono.error(ApiException.missing("USER_NOT_FOUND", "No existe")));
        StepVerifier.create(service.convert(new ConversionRequest(1L, BigDecimal.ONE, "USD", "PEN"), "actor"))
                .expectError(ApiException.class).verify();
        verifyNoInteractions(support);
    }
}
