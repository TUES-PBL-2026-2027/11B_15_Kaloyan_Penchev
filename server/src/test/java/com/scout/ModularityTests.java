package com.scout;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularityTests {

	@Test
	void modulesUseOnlyExposedPackagesAndHaveNoCycles() {
		ApplicationModules.of(ScoutApplication.class).verify();
	}

	@Test
	void modulesExposeNothingDirectlyInTheirOwnPackage() {
		noClasses().that().resideInAPackage("com.scout.*").and().resideOutsideOfPackage("com.scout.shared")
				.should().bePublic()
				.allowEmptyShould(true)
				.check(new ClassFileImporter().importPackages("com.scout"));
	}

}
