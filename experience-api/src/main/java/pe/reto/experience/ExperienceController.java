package pe.reto.experience;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.UUID;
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

/** Public REST adapter; actor identity is taken exclusively from the authenticated JWT. */
@RestController
@RequestMapping("/api/v1")
@SecurityRequirement(name = "bearerAuth")
public class ExperienceController {
    private final ConversionService conversions;
    private final ExchangeGateway support;

    /** Injects the conversion use case and remote exchange port. */
    public ExperienceController(ConversionService conversions, ExchangeGateway support) {
        this.conversions = conversions;
        this.support = support;
    }

    /** Creates an audited conversion for a validated external user. */
    @PostMapping("/conversions")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<ConversionView> convert(@Valid @RequestBody ConversionRequest request, @AuthenticationPrincipal Jwt jwt) {
        return conversions.convert(request, jwt.getSubject());
    }

    /** Retrieves an actor-owned conversion. */
    @GetMapping("/conversions/{id}")
    public Mono<ConversionView> conversion(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return support.conversion(id, jwt.getSubject());
    }

    /** Creates a new exchange rate through the support API. */
    @PostMapping("/exchange-rates")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<RateView> create(@Valid @RequestBody RateRequest request, @AuthenticationPrincipal Jwt jwt) {
        return support.createRate(request, jwt.getSubject());
    }

    /** Retrieves the current rate for a directed currency pair. */
    @GetMapping("/exchange-rates/{source}/{target}")
    public Mono<RateView> rate(@PathVariable String source, @PathVariable String target, @AuthenticationPrincipal Jwt jwt) {
        return support.getRate(source, target, jwt.getSubject());
    }

    /** Updates an existing rate through the support API. */
    @PutMapping("/exchange-rates/{source}/{target}")
    public Mono<RateView> update(@PathVariable String source, @PathVariable String target,
                                 @Valid @RequestBody RateValue request, @AuthenticationPrincipal Jwt jwt) {
        return support.updateRate(source, target, request, jwt.getSubject());
    }
}
