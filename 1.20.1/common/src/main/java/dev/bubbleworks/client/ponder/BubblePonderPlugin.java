package dev.bubbleworks.client.ponder;

import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;

import dev.bubbleworks.Bubbleworks;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

public class BubblePonderPlugin implements PonderPlugin {

	private static final ResourceLocation MECHANICAL_BUBBLER = Bubbleworks.asResource("mechanical_bubbler");

	@Override
	public String getModId() {
		return Bubbleworks.ID;
	}

	@Override
	public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
		helper.forComponents(MECHANICAL_BUBBLER)
			.addStoryBoard("mechanical_bubbler", BubbleScenes::mechanicalBubbler,
				AllCreatePonderTags.KINETIC_APPLIANCES);
	}

	@Override
	public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
		helper.addToTag(AllCreatePonderTags.KINETIC_APPLIANCES)
			.add(MECHANICAL_BUBBLER);
	}
}
