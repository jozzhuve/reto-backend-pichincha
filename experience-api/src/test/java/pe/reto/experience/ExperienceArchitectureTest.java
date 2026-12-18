package pe.reto.experience;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Impide dependencias de persistencia o de la implementación de Soporte en el módulo de Experiencia.
 */
class ExperienceArchitectureTest {
    /**
     * Valida la separación de servicios y la coordinación mediante puertos.
     */
    @Test
    void enforcesBoundaries() {
        var classes = new ClassFileImporter().importPackages("pe.reto.experience");
        noClasses().that().resideInAPackage("pe.reto.experience..").should()
            .dependOnClassesThat().resideInAnyPackage("pe.reto.support..", "org.springframework.r2dbc..", "io.r2dbc..")
            .check(classes);
        noClasses().that().haveSimpleName("ConversionService").should()
            .dependOnClassesThat().haveSimpleName("SupportClient").check(classes);
        noClasses().that().haveSimpleName("ConversionService").should()
            .dependOnClassesThat().haveSimpleName("GoRestClient").check(classes);
    }
}
