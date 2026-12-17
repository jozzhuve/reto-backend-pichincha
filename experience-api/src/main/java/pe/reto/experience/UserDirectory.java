package pe.reto.experience;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import reactor.core.publisher.Mono;

/** Outbound port for validating an externally managed customer. */
public interface UserDirectory {
    /** Minimal immutable identity verified by the directory. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record User(Long id, String name) { }

    /** Finds an existing user or emits a functional failure. */
    Mono<User> findUser(Long id);
}
