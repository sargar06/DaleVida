package es.dalevida.api;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Vigila que se respete la estructura por capas de Acceso a Datos.
 * Si alguien llama desde un controlador directamente a un repositorio, este test falla.
 */
@AnalyzeClasses(packages = "es.dalevida.api", importOptions = ImportOption.DoNotIncludeTests.class)
class ArquitecturaTest {

    @ArchTest
    static final ArchRule capas = layeredArchitecture().consideringOnlyDependenciesInLayers()
            .layer("DTO").definedBy("..o0dto..")
            .layer("Controller").definedBy("..o1controller..")
            .layer("Service").definedBy("..o3service..")
            .layer("Repository").definedBy("..o4repository", "..o4repository.entidades..",
                    "..o4repository.consultas..")
            // Las excepciones de o4repository viajan hacia arriba (como en clase) y el
            // manejador de errores de o1controller las convierte en 404: pueden usarse en todas partes.
            .layer("Excepciones").definedBy("..o4repository.exceptions..")
            // APIs externas (Ministerio, OSM…): otra fuente de datos, como o4file en clase.
            .layer("Externo").definedBy("..o4externo..")
            .whereLayer("Controller").mayNotBeAccessedByAnyLayer()
            .whereLayer("Service").mayOnlyBeAccessedByLayers("Controller")
            .whereLayer("Repository").mayOnlyBeAccessedByLayers("Service", "DTO")
            .whereLayer("Externo").mayOnlyBeAccessedByLayers("Service");

    @ArchTest
    static final ArchRule controladores_sin_jpa = noClasses()
            .that().resideInAPackage("..o1controller..")
            .should().dependOnClassesThat().resideInAPackage("jakarta.persistence..")
            .because("las entidades nunca salen ni entran por HTTP: siempre un record de o0dto");

    @ArchTest
    static final ArchRule nada_de_sql_en_servicios = noClasses()
            .that().resideInAPackage("..o3service..")
            .should().dependOnClassesThat().resideInAnyPackage("java.sql..", "org.springframework.jdbc..")
            .because("el SQL solo vive en o4repository");
}
