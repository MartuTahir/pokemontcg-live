package ar.edu.utn.frc.tup.piii.engine;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Guards the Game Engine's transport/persistence isolation (AGENTS.md §6,
 * roadmap Fase 2). The engine encodes pure TCG rules; if it ever imports
 * Spring web/messaging or JPA, the domain stops being unit-testable in
 * isolation and the architecture invariant is broken. These rules fail the
 * build (`mvn verify`) before that can land on develop.
 */
class EngineIsolationArchTest {

    private static final String ENGINE_PACKAGE = "ar.edu.utn.frc.tup.piii.engine..";

    private static JavaClasses engineClasses;

    @BeforeAll
    static void importEngineClasses() {
        engineClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("ar.edu.utn.frc.tup.piii");
    }

    @Test
    void engine_doesNotDependOnSpringWeb() {
        ArchRule rule = noClasses()
                .that().resideInAPackage(ENGINE_PACKAGE)
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework.web..",
                        "org.springframework.http..",
                        "org.springframework.stereotype..")
                .because("the engine must stay decoupled from the HTTP transport (REST/MVC)");

        rule.check(engineClasses);
    }

    @Test
    void engine_doesNotDependOnSpringMessaging() {
        ArchRule rule = noClasses()
                .that().resideInAPackage(ENGINE_PACKAGE)
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework.messaging..",
                        "org.springframework.web.socket..")
                .because("the engine must stay decoupled from the WebSocket/STOMP transport");

        rule.check(engineClasses);
    }

    @Test
    void engine_doesNotDependOnJpaOrPersistence() {
        ArchRule rule = noClasses()
                .that().resideInAPackage(ENGINE_PACKAGE)
                .should().dependOnClassesThat().resideInAnyPackage(
                        "jakarta.persistence..",
                        "org.springframework.data..",
                        "org.hibernate..")
                .because("the engine encodes pure rules and must not know about JPA/Hibernate or repositories");

        rule.check(engineClasses);
    }

    @Test
    void engine_doesNotDependOnProjectAdapters() {
        ArchRule rule = noClasses()
                .that().resideInAPackage(ENGINE_PACKAGE)
                .should().dependOnClassesThat().resideInAnyPackage(
                        "ar.edu.utn.frc.tup.piii.controllers..",
                        "ar.edu.utn.frc.tup.piii.repositories..",
                        "ar.edu.utn.frc.tup.piii.entities..",
                        "ar.edu.utn.frc.tup.piii.dtos..",
                        "ar.edu.utn.frc.tup.piii.services..",
                        "ar.edu.utn.frc.tup.piii.configs..")
                .because("the engine is the inner hexagon; adapters (web, persistence, DTOs) depend on it, not the other way around");

        rule.check(engineClasses);
    }
}
