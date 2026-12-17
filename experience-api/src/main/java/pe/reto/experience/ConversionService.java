package pe.reto.experience;

import org.springframework.stereotype.Service;
import pe.reto.common.Contracts.ConversionCommand;
import pe.reto.common.Contracts.ConversionRequest;
import pe.reto.common.Contracts.ConversionView;
import pe.reto.common.Money;
import reactor.core.publisher.Mono;

/** Orchestrates monetary validation, directory lookup and remote persistence through outbound ports. */
@Service
public class ConversionService {
    private final UserDirectory users;
    private final ExchangeGateway support;

    /** Injects application ports independently of HTTP and persistence. */
    public ConversionService(UserDirectory users, ExchangeGateway support) {
        this.users = users;
        this.support = support;
    }

    /** Rejects invalid requests before remote lookup and forwards only verified user data. */
    public Mono<ConversionView> convert(ConversionRequest request, String actor) {
        return Mono.fromCallable(() -> {
            Money.validatePair(request.sourceCurrency(), request.targetCurrency());
            return request;
        }).flatMap(valid -> users.findUser(valid.userId()))
                .flatMap(user -> support.convert(new ConversionCommand(user.id(), user.name(), request.amount(),
                        request.sourceCurrency(), request.targetCurrency()), actor));
    }
}
