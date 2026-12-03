package ${package}.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

class DddArchitectureTest {
    private static final ArchRule DOMAIN =
            noClasses()
                    .that()
                    .resideInAPackage("..domain..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                            "org.springframework..",
                            "..application..",
                            "..infrastructure..",
                            "..interfaces..",
                            "..starter..")
                    .allowEmptyShould(true);
    private static final ArchRule APPLICATION =
            noClasses()
                    .that()
                    .resideInAPackage("..application..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage("..infrastructure..", "..interfaces..", "..starter..")
                    .allowEmptyShould(true);

    @Test
    void productionDependenciesPointInward() {
        JavaClasses classes =
                new ClassFileImporter()
                        .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                        .importPackages("${package}");
        DOMAIN.check(classes);
        APPLICATION.check(classes);
    }

    @Test
    void rulesRejectIntentionalViolations() {
        JavaClasses fixtures =
                new ClassFileImporter()
                        .importPackages("${package}.architecture.fixture");
        assertThat(DOMAIN.evaluate(fixtures).hasViolation()).isTrue();
        assertThat(APPLICATION.evaluate(fixtures).hasViolation()).isTrue();
    }
}
