package com.scout;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/** Modules may use only each other's api packages, marked with @NamedInterface. The shared package is open to all. */
class ModularityTests {

	@Test
	void modulesUseOnlyExposedPackagesAndHaveNoCycles() {
		ApplicationModules.of(ScoutApplication.class).verify();
	}

	/** Spring Modulith exposes public classes placed directly in a module's package, so we do not allow any. */
	@Test
	void modulesExposeNothingOutsideTheirApiPackage() {
		noClasses().that().resideInAPackage("com.scout.*").and().resideOutsideOfPackage("com.scout.shared")
				.should().bePublic()
				.allowEmptyShould(true)
				.check(new ClassFileImporter().importPackages("com.scout"));
	}

}
