package dev.bubbleworks.client.ponder;

import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;

import dev.bubbleworks.Bubbleworks;
import net.createmod.ponder.api.client.registration.PonderPlugin;
import net.createmod.ponder.api.client.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.client.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.Identifier;

public class BubblePonderPlugin implements PonderPlugin {

	private static final Identifier BUBBLER = Bubbleworks.asResource("mechanical_bubbler");
	private static final Identifier CATCHER = Bubbleworks.asResource("bubble_catcher");

	@Override
	public String getModId() {
		return Bubbleworks.ID;
	}

	@Override
	public void registerScenes(PonderSceneRegistrationHelper<Identifier> helper) {
		helper.addStoryBoard(BUBBLER, "mechanical_bubbler", BubbleScenes::mechanicalBubbler,
			AllCreatePonderTags.KINETIC_APPLIANCES);
		helper.addStoryBoard(CATCHER, "bubble_catcher", BubbleScenes::bubbleCatcher,
			AllCreatePonderTags.LOGISTICS);
	}

	@Override
	public void registerTags(PonderTagRegistrationHelper<Identifier> helper) {
		helper.addToTag(AllCreatePonderTags.KINETIC_APPLIANCES)
			.add(BUBBLER);
		helper.addToTag(AllCreatePonderTags.LOGISTICS)
			.add(CATCHER);
	}
}
