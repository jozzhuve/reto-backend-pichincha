package pe.reto.experience;

import org.springframework.stereotype.Service;
import pe.reto.common.Contracts.ConversionCommand;
import pe.reto.common.Contracts.ConversionRequest;
import pe.reto.common.Contracts.ConversionView;
import pe.reto.common.Money;
import reactor.core.publisher.Mono;

/**
 * Coordina la validación monetaria, la consulta de usuarios y la persistencia remota mediante puertos de salida.
 */
@Service
public class ConversionService {
    private final UserDirectory users;
    private final ExchangeGateway support;

    /**
     * Inyecta los puertos de aplicación sin depender de HTTP ni de persistencia.
     */
    public ConversionService(UserDirectory users, ExchangeGateway support) {
        this.users = users;
        this.support = support;
    }

    /**
     * Rechaza solicitudes inválidas antes de consultar el proveedor y envía solo datos verificados del usuario.
     */
    public Mono<ConversionView> convert(ConversionRequest request, String actor) {
        return Mono.fromCallable(() -> {
                Money.validatePair(request.sourceCurrency(), request.targetCurrency());
                return request;
            }).flatMap(valid -> users.findUser(valid.userId()))
            .flatMap(user -> support.convert(new ConversionCommand(user.id(), user.name(), request.amount(),
                request.sourceCurrency(), request.targetCurrency()), actor));
    }
}
