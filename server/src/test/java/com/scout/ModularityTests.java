package com.scout;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularityTests {

	/** Fails if a module uses another module's internal classes, or if modules depend on each other in a circle. */
	@Test
	void modulesRespectTheirBoundaries() {
		ApplicationModules.of(ScoutApplication.class).verify();
	}

}
