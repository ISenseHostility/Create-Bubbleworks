package dev.bubbleworks.client.ponder;

import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;

import dev.bubbleworks.Bubbleworks;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

public class BubblePonderPlugin implements PonderPlugin {

	private static final ResourceLocation MECHANICAL_BUBBLER = Bubbleworks.asResource("mechanical_bubbler");
	private static final ResourceLocation BUBBLE_CATCHER = Bubbleworks.asResource("bubble_catcher");

	@Override
	public String getModId() {
		return Bubbleworks.ID;
	}

	@Override
	public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
		helper.forComponents(MECHANICAL_BUBBLER)
			.addStoryBoard("mechanical_bubbler", BubbleScenes::mechanicalBubbler,
				AllCreatePonderTags.KINETIC_APPLIANCES);
		helper.forComponents(BUBBLE_CATCHER)
			.addStoryBoard("bubble_catcher", BubbleScenes::bubbleCatcher, AllCreatePonderTags.LOGISTICS);
	}

	@Override
	public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
		helper.addToTag(AllCreatePonderTags.KINETIC_APPLIANCES)
			.add(MECHANICAL_BUBBLER);
		helper.addToTag(AllCreatePonderTags.LOGISTICS)
			.add(BUBBLE_CATCHER);
	}
}
