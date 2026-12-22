package com.fifteenminutecity;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Fails the build when a package uses something it is not allowed to. */
@AnalyzeClasses(packages = "com.fifteenminutecity", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final String DOMAIN = "com.fifteenminutecity.domain..";
    private static final String APPLICATION = "com.fifteenminutecity.application..";

    @ArchTest
    static final ArchRule domainIsPureJava = classes()
            .that().resideInAPackage(DOMAIN)
            .should().onlyDependOnClassesThat().resideInAnyPackage("java..", DOMAIN);

    // allowEmptyShould: these packages have no classes until Stage 2
    @ArchTest
    static final ArchRule applicationKnowsOnlyTheDomainAndSpring = classes()
            .that().resideInAPackage(APPLICATION)
            .should().onlyDependOnClassesThat()
            .resideInAnyPackage("java..", "org.springframework..", DOMAIN, APPLICATION)
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule adaptersDoNotKnowEachOther = slices()
            .matching("com.fifteenminutecity.adapter.(*).(*)..")
            .should().notDependOnEachOther()
            .allowEmptyShould(true);
}
