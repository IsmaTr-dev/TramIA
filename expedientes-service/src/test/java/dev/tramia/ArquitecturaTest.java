package dev.tramia;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Los límites entre paquetes. Al separar en subcarpetas, Java ya no puede impedir estos accesos con
 * la visibilidad de paquete: los vigila este test.
 */
@AnalyzeClasses(packages = "dev.tramia", importOptions = ImportOption.DoNotIncludeTests.class)
class ArquitecturaTest {

  @ArchTest
  static final ArchRule noHayCiclosEntreFuncionalidades =
      slices().matching("dev.tramia.(*)..").should().beFreeOfCycles();

  @ArchTest
  static final ArchRule lasEntidadesYRepositoriosDeExpedienteNoSeUsanDesdeFuera =
      noClasses()
          .that()
          .resideOutsideOfPackage("dev.tramia.expediente..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "dev.tramia.expediente.model..",
              "dev.tramia.expediente.repository..",
              "dev.tramia.expediente.internal..");

  @ArchTest
  static final ArchRule losServiciosEstanEncimaDelRestoDeExpediente =
      noClasses()
          .that()
          .resideInAnyPackage(
              "dev.tramia.expediente.dto..",
              "dev.tramia.expediente.model..",
              "dev.tramia.expediente.repository..",
              "dev.tramia.expediente.internal..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("dev.tramia.expediente.service..")
          // Mientras no haya subcarpetas, no hay clases que comprobar
          .allowEmptyShould(true);

  @ArchTest
  static final ArchRule comunNoDependeDeNadaDelProyecto =
      noClasses()
          .that()
          .resideInAPackage("dev.tramia.comun..")
          .should()
          .dependOnClassesThat(
              resideInAPackage("dev.tramia..").and(not(resideInAPackage("dev.tramia.comun.."))));
}
