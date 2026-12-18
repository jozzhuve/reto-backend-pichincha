package pe.reto.experience;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import reactor.core.publisher.Mono;

/**
 * Puerto de salida para validar un cliente gestionado por un proveedor externo.
 */
public interface UserDirectory {
    /**
     * Identidad mínima e inmutable verificada por el directorio.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record User(Long id, String name) {
    }

    /**
     * Busca un usuario existente o emite una falla funcional.
     */
    Mono<User> findUser(Long id);
}
