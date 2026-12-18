package pe.reto.support;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Garantiza la propiedad de la base de datos por Soporte y la separación de los puertos de persistencia.
 */
class SupportArchitectureTest {
    /**
     * Impide que los casos de uso dependan de adaptadores de persistencia o de componentes internos de Experiencia.
     */
    @Test
    void enforcesBoundaries() {
        var classes = new ClassFileImporter().importPackages("pe.reto.support");
        noClasses().that().resideInAPackage("pe.reto.support..").should()
            .dependOnClassesThat().resideInAPackage("pe.reto.experience..").check(classes);
        noClasses().that().haveSimpleName("ExchangeService").should()
            .dependOnClassesThat().haveSimpleName("ExchangeRepository").check(classes);
    }
}
