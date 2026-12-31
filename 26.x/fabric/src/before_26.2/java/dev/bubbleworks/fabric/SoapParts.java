package dev.bubbleworks.fabric;

import com.zurrtum.create.infrastructure.fluids.FlowableFluid;
import com.zurrtum.create.infrastructure.fluids.FluidEntry;

class SoapParts {

	/** Create's class for a fluid starts out empty in this version. */
	static FluidEntry create() {
		FluidEntry parts = new FluidEntry();
		parts.still = new FlowableFluid.Still(parts);
		parts.flowing = new FlowableFluid.Flowing(parts);
		return parts;
	}

	private SoapParts() {
	}
}
