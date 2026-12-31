package dev.bubbleworks.fabric;

import java.util.List;

import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.KineticTooltipBehaviour;
import com.zurrtum.create.client.foundation.utility.CreateLang;

import dev.bubbleworks.MechanicalBubblerBlockEntity;
import net.minecraft.network.chat.Component;

/** What Engineer's Goggles show: the stress, the soap in the tank, and the next bubble. */
class MechanicalBubblerTooltip extends KineticTooltipBehaviour<MechanicalBubblerBlockEntity> {

	MechanicalBubblerTooltip(MechanicalBubblerBlockEntity be) {
		super(be);
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		boolean addedStress = super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		boolean addedSoap = containedFluidTooltip(tooltip, isPlayerSneaking, blockEntity.tank.getCapability());
		List<Component> bubble = blockEntity.describeNextBubble();
		for (int line = 0; line < bubble.size(); line++)
			CreateLang.builder()
				.add(bubble.get(line))
				.forGoggles(tooltip, line == 0 ? 0 : 1);
		return addedStress || addedSoap || !bubble.isEmpty();
	}
}
