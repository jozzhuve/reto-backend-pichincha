package pe.reto.experience;

import org.junit.jupiter.api.Test;
import pe.reto.common.ApiException;
import pe.reto.common.Contracts.ConversionCommand;
import pe.reto.common.Contracts.ConversionRequest;
import pe.reto.common.ConversionValidationException;
import pe.reto.experience.UserDirectory.User;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Prueba que la identidad externa se verifique antes de solicitar la persistencia.
 */
class ConversionServiceTest {
    private final UserDirectory users = mock(UserDirectory.class);
    private final ExchangeGateway support = mock(ExchangeGateway.class);
    private final ConversionService service = new ConversionService(users, support);

    /**
     * Envía la identidad verificada y el solicitante autenticado al puerto remoto.
     */
    @Test
    void forwardsVerifiedIdentity() {
        when(users.findUser(1L)).thenReturn(Mono.just(new User(1L, "Verified User")));
        when(support.convert(any(ConversionCommand.class), eq("actor"))).thenReturn(Mono.empty());
        StepVerifier.create(service.convert(new ConversionRequest(1L, BigDecimal.TEN, "USD", "PEN"), "actor"))
            .verifyComplete();
        verify(support).convert(new ConversionCommand(1L, "Verified User", BigDecimal.TEN, "USD", "PEN"), "actor");
    }

    /**
     * Detiene el flujo antes de las llamadas remotas si el par de monedas es inválido.
     */
    @Test
    void rejectsInvalidPair() {
        StepVerifier.create(service.convert(new ConversionRequest(1L, BigDecimal.ONE, "USD", "USD"), "actor"))
            .expectError(ConversionValidationException.class).verify();
        verifyNoInteractions(users, support);
    }

    /**
     * Detiene el flujo antes de persistir si no existe la identidad externa.
     */
    @Test
    void rejectsMissingUser() {
        when(users.findUser(1L)).thenReturn(Mono.error(ApiException.missing("USER_NOT_FOUND", "No existe")));
        StepVerifier.create(service.convert(new ConversionRequest(1L, BigDecimal.ONE, "USD", "PEN"), "actor"))
            .expectError(ApiException.class).verify();
        verifyNoInteractions(support);
    }
}
