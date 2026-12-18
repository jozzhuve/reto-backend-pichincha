package pe.reto.experience;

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
import pe.reto.common.Contracts.ConversionRequest;
import pe.reto.common.Contracts.ConversionView;
import pe.reto.common.Contracts.RateRequest;
import pe.reto.common.Contracts.RateValue;
import pe.reto.common.Contracts.RateView;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Adaptador REST público; la identidad del solicitante proviene exclusivamente del JWT autenticado.
 */
@RestController
@RequestMapping("/api/v1")
@SecurityRequirement(name = "bearerAuth")
public class ExperienceController {
    private final ConversionService conversions;
    private final ExchangeGateway support;

    /**
     * Inyecta el caso de uso de conversión y el puerto de cambio remoto.
     */
    public ExperienceController(ConversionService conversions, ExchangeGateway support) {
        this.conversions = conversions;
        this.support = support;
    }

    /**
     * Crea una conversión con auditoría para un usuario externo validado.
     */
    @PostMapping("/conversions")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<ConversionView> convert(@Valid @RequestBody ConversionRequest request, @AuthenticationPrincipal Jwt jwt) {
        return conversions.convert(request, jwt.getSubject());
    }

    /**
     * Consulta una conversión perteneciente al solicitante.
     */
    @GetMapping("/conversions/{id}")
    public Mono<ConversionView> conversion(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return support.conversion(id, jwt.getSubject());
    }

    /**
     * Crea un tipo de cambio mediante la API de Soporte.
     */
    @PostMapping("/exchange-rates")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<RateView> create(@Valid @RequestBody RateRequest request, @AuthenticationPrincipal Jwt jwt) {
        return support.createRate(request, jwt.getSubject());
    }

    /**
     * Consulta el tipo de cambio vigente de un par de monedas en una dirección.
     */
    @GetMapping("/exchange-rates/{source}/{target}")
    public Mono<RateView> rate(@PathVariable String source, @PathVariable String target, @AuthenticationPrincipal Jwt jwt) {
        return support.getRate(source, target, jwt.getSubject());
    }

    /**
     * Actualiza un tipo de cambio existente mediante la API de Soporte.
     */
    @PutMapping("/exchange-rates/{source}/{target}")
    public Mono<RateView> update(@PathVariable String source, @PathVariable String target,
                                 @Valid @RequestBody RateValue request, @AuthenticationPrincipal Jwt jwt) {
        return support.updateRate(source, target, request, jwt.getSubject());
    }
}
