package com.company.payroll;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import org.springframework.stereotype.Service;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "com.company.payroll", importOptions = ImportOption.DoNotIncludeTests.class)
public class HexagonalBoundaryTest {

    @ArchTest
    static final ArchRule domain_is_pure_java = noClasses().that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..adapter..", "..application..", "..config..", "..ui..",
                    "org.springframework..", "jakarta.persistence..",
                    "com.baomidou..", "org.apache.ibatis..",
                    "com.fasterxml.jackson..", "com.alibaba..");

    @ArchTest
    static final ArchRule application_does_not_see_adapters = noClasses().that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAnyPackage("..adapter..", "..ui..");

    @ArchTest
    static final ArchRule driving_adapters_do_not_see_driven_adapters = noClasses().that()
            .resideInAPackage("..adapter.driving..")
            .should().dependOnClassesThat().resideInAPackage("..adapter.driven..");

    private static final DescribedPredicate<JavaClass> DOMAIN_REPOSITORY =
            DescribedPredicate.describe("领域仓库接口", clazz -> clazz.isInterface()
                    && clazz.getSimpleName().endsWith("Repository")
                    && clazz.getPackageName().contains(".domain."));

    @ArchTest
    static final ArchRule driving_adapters_do_not_touch_repositories = noClasses().that()
            .resideInAPackage("..adapter.driving..")
            .should().dependOnClassesThat(DOMAIN_REPOSITORY);

    @ArchTest
    static final ArchRule query_side_does_not_touch_repositories = noClasses().that()
            .haveSimpleNameEndingWith("QueryService")
            .or().haveSimpleNameContaining("QueryDao")
            .should().dependOnClassesThat(DOMAIN_REPOSITORY);

    @ArchTest
    static final ArchRule application_services_are_command_or_query_services = classes().that()
            .areAnnotatedWith(Service.class)
            .should(new ArchCondition<JavaClass>("以 CommandService 或 QueryService 结尾") {
                @Override
                public void check(JavaClass item, ConditionEvents events) {
                    String name = item.getSimpleName();
                    if (!name.endsWith("CommandService") && !name.endsWith("QueryService")) {
                        events.add(SimpleConditionEvent.violated(item,
                                name + " 应以 CommandService 或 QueryService 结尾"));
                    }
                }
            });
}
