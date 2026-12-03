package ${package}.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

class LayeringTest {
    private static final ArchRule SHARED =
            noClasses()
                    .that()
                    .resideInAnyPackage(
                            "${package}.common..",
                            "${package}.plugin..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                            "${package}.service..",
                            "${package}.gateway..",
                            "${package}.management..")
                    .allowEmptyShould(true);
    private static final ArchRule FACADE =
            noClasses()
                    .that()
                    .resideInAPackage("..facade..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAPackage("..server..")
                    .allowEmptyShould(true);
    private static final ArchRule DOMAIN =
            noClasses()
                    .that()
                    .resideInAPackage("..domain..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                            "org.springframework..",
                            "..interfaces..",
                            "..application..",
                            "..infrastructure..")
                    .allowEmptyShould(true);

    @Test
    void productionLayersRespectBoundaries() {
        JavaClasses classes =
                new ClassFileImporter()
                        .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                        .importPackages("${package}");
        SHARED.check(classes);
        FACADE.check(classes);
        DOMAIN.check(classes);
    }

    @Test
    void rulesRejectIntentionalViolations() {
        JavaClasses fixture =
                new ClassFileImporter()
                        .importPackages(
                                "${package}.architecture.fixture",
                                "${package}.common.fixture");
        assertThat(SHARED.evaluate(fixture).hasViolation()).isTrue();
        assertThat(FACADE.evaluate(fixture).hasViolation()).isTrue();
        assertThat(DOMAIN.evaluate(fixture).hasViolation()).isTrue();
    }
}
