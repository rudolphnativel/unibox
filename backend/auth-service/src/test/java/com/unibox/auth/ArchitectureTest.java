package com.unibox.auth;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "com.unibox.auth", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule controllers_do_not_touch_persistence =
            noClasses()
                    .that()
                    .resideInAPackage("..controller..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage("..entity..", "..repository..");

    @ArchTest
    static final ArchRule repositories_are_used_by_services_only =
            classes()
                    .that()
                    .resideInAPackage("..repository..")
                    .should()
                    .onlyBeAccessed()
                    .byAnyPackage("..repository..", "..service..", "..security..");

    @ArchTest
    static final ArchRule entities_stay_out_of_dtos =
            noClasses()
                    .that()
                    .resideInAPackage("..dto..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAPackage("..entity..");

    @ArchTest
    static final ArchRule services_do_not_depend_on_controllers =
            noClasses()
                    .that()
                    .resideInAPackage("..service..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAPackage("..controller..");

    @ArchTest static final ArchRule no_field_injection = NO_CLASSES_SHOULD_USE_FIELD_INJECTION;

    @ArchTest
    static final ArchRule no_package_cycles =
            slices().matching("com.unibox.auth.(*)..").should().beFreeOfCycles();
}
