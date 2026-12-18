package pe.reto.support;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.reto.common.Contracts.ConversionCommand;
import pe.reto.common.Contracts.ConversionView;
import pe.reto.common.Contracts.RateRequest;
import pe.reto.common.Contracts.RateValue;
import pe.reto.common.Contracts.RateView;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Adaptador REST interno accesible únicamente con un JWT cuya audiencia sea Soporte.
 */
@RestController
@RequestMapping("/internal/v1")
@SecurityRequirement(name = "bearerAuth")
public class ExchangeController {
    private final ExchangeService service;

    /**
     * Inyecta los casos de uso de Soporte.
     */
    public ExchangeController(ExchangeService service) {
        this.service = service;
    }

    /**
     * Registra un tipo de cambio con su solicitante autenticado.
     */
    @PostMapping("/exchange-rates")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<RateView> create(@Valid @RequestBody RateRequest request, @AuthenticationPrincipal Jwt jwt) {
        return service.createRate(request, jwt.getSubject());
    }

    /**
     * Consulta un tipo de cambio sin modificarlo.
     */
    @GetMapping("/exchange-rates/{source}/{target}")
    public Mono<RateView> get(@PathVariable String source, @PathVariable String target) {
        return service.getRate(source, target);
    }

    /**
     * Reemplaza un tipo de cambio existente y registra la auditoría.
     */
    @PutMapping("/exchange-rates/{source}/{target}")
    public Mono<RateView> update(@PathVariable String source, @PathVariable String target,
                                 @Valid @RequestBody RateValue request, @AuthenticationPrincipal Jwt jwt) {
        return service.updateRate(source, target, request, jwt.getSubject());
    }

    /**
     * Calcula y registra una conversión junto con su auditoría funcional.
     */
    @PostMapping("/conversions")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<ConversionView> convert(@Valid @RequestBody ConversionCommand command, @AuthenticationPrincipal Jwt jwt) {
        return service.convert(command, jwt.getSubject());
    }

    /**
     * Consulta el histórico inmutable de conversiones del solicitante autenticado.
     */
    @GetMapping("/conversions/{id}")
    public Mono<ConversionView> conversion(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return service.getConversion(id, jwt.getSubject());
    }
}
