package dev.bubbleworks.client.ponder;

import com.zurrtum.create.client.infrastructure.ponder.AllCreatePonderTags;
import com.zurrtum.create.client.ponder.api.registration.PonderPlugin;
import com.zurrtum.create.client.ponder.api.registration.PonderSceneRegistrationHelper;
import com.zurrtum.create.client.ponder.api.registration.PonderTagRegistrationHelper;

import dev.bubbleworks.Bubbleworks;
import net.minecraft.resources.Identifier;

public class BubblePonderPlugin implements PonderPlugin {

	private static final Identifier BUBBLER = Bubbleworks.asResource("mechanical_bubbler");

	@Override
	public String getModId() {
		return Bubbleworks.ID;
	}

	@Override
	public void registerScenes(PonderSceneRegistrationHelper<Identifier> helper) {
		helper.addStoryBoard(BUBBLER, "mechanical_bubbler", BubbleScenes::mechanicalBubbler,
			AllCreatePonderTags.KINETIC_APPLIANCES);
	}

	@Override
	public void registerTags(PonderTagRegistrationHelper<Identifier> helper) {
		helper.addToTag(AllCreatePonderTags.KINETIC_APPLIANCES)
			.add(BUBBLER);
	}
}
