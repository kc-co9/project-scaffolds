package ${package}.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

class AnemicArchitectureTest {
    private static final ArchRule CONTROLLER_BOUNDARY =
            noClasses()
                    .that()
                    .resideInAPackage("..controller..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                            "..repository..", "..dao..", "..mapper..", "..entity..", "..manager..")
                    .allowEmptyShould(true);

    private static final ArchRule MANAGER_BOUNDARY =
            noClasses()
                    .that()
                    .resideInAPackage("..manager..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                            "${package}.provider..",
                            "${package}.repository..")
                    .allowEmptyShould(true);

    @Test
    void productionDependenciesRespectAnemicLayers() {
        JavaClasses classes =
                new ClassFileImporter()
                        .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                        .importPackages("${package}");
        CONTROLLER_BOUNDARY.check(classes);
        MANAGER_BOUNDARY.check(classes);
        noClasses()
                .that()
                .resideInAPackage("${package}.provider.app..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("${package}.provider.admin..")
                .allowEmptyShould(true)
                .check(classes);
        noClasses()
                .that()
                .resideInAPackage("${package}.provider.admin..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("${package}.provider.app..")
                .allowEmptyShould(true)
                .check(classes);
        noClasses()
                .that()
                .resideInAPackage("..service..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("..controller..")
                .allowEmptyShould(true)
                .check(classes);
        noClasses()
                .that()
                .resideInAnyPackage(
                        "${package}.repository..",
                        "${package}.common..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("${package}.provider..")
                .allowEmptyShould(true)
                .check(classes);
    }

    @Test
    void controllerRuleRejectsDirectDaoAccess() {
        JavaClasses fixture =
                new ClassFileImporter()
                        .importPackages("${package}.architecture.fixture");
        assertThat(CONTROLLER_BOUNDARY.evaluate(fixture).hasViolation()).isTrue();
        assertThat(MANAGER_BOUNDARY.evaluate(fixture).hasViolation()).isTrue();
    }
}
