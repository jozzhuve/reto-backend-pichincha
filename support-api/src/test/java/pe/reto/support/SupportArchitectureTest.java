package pe.reto.support;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/** Enforces support service ownership and persistence-port separation. */
class SupportArchitectureTest {
    /** Prevents application use cases from depending on persistence adapters or experience internals. */
    @Test
    void enforcesBoundaries() {
        var classes = new ClassFileImporter().importPackages("pe.reto.support");
        noClasses().that().resideInAPackage("pe.reto.support..").should()
                .dependOnClassesThat().resideInAPackage("pe.reto.experience..").check(classes);
        noClasses().that().haveSimpleName("ExchangeService").should()
                .dependOnClassesThat().haveSimpleName("ExchangeRepository").check(classes);
    }
}
