package com.joshsoftware.templateDrivenDocumentService.engine;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideOutsideOfPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

// engine/config (template admin) and engine/generator (generate path) share only engine/common,
// and the whole engine stays plain Java so template-generator can reuse it
class EngineArchitectureTest {

    private static final String ENGINE = "com.joshsoftware.templateDrivenDocumentService.engine";
    private static final String COMMON = ENGINE + ".common..";
    private static final String CONFIG = ENGINE + ".config..";
    private static final String GENERATOR = ENGINE + ".generator..";

    private static JavaClasses engine;

    @BeforeAll
    static void importEngine() {
        engine = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages(ENGINE);
    }

    @Test
    void commonDependsOnNeitherConfigNorGenerator() {
        noClasses().that().resideInAPackage(COMMON)
                .should().dependOnClassesThat().resideInAnyPackage(CONFIG, GENERATOR)
                .check(engine);
    }

    @Test
    void configDoesNotDependOnGenerator() {
        noClasses().that().resideInAPackage(CONFIG)
                .should().dependOnClassesThat().resideInAPackage(GENERATOR)
                .allowEmptyShould(true)
                .check(engine);
    }

    @Test
    void generatorDoesNotDependOnConfig() {
        noClasses().that().resideInAPackage(GENERATOR)
                .should().dependOnClassesThat().resideInAPackage(CONFIG)
                .check(engine);
    }

    @Test
    void engineOnlyUsesEngineClasses() {
        noClasses().that().resideInAPackage(ENGINE + "..")
                .should().dependOnClassesThat(resideInAPackage("com.joshsoftware.templateDrivenDocumentService..")
                        .and(resideOutsideOfPackage(ENGINE + "..")))
                .check(engine);
    }

    @Test
    void engineIsFreeOfSpringJpaAndLogging() {
        noClasses().that().resideInAPackage(ENGINE + "..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework..", "jakarta.persistence..", "org.hibernate..",
                        "org.slf4j..", "lombok.extern..")
                .check(engine);
    }
}
