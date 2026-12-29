package dev.bubbleworks.client;

import java.util.List;

import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.KineticTooltipBehaviour;

import dev.bubbleworks.MechanicalBubblerBlockEntity;
import net.minecraft.network.chat.Component;

/** What Engineer's Goggles show: the stress, and the soap in the tank. */
public class MechanicalBubblerTooltip extends KineticTooltipBehaviour<MechanicalBubblerBlockEntity> {

	public MechanicalBubblerTooltip(MechanicalBubblerBlockEntity be) {
		super(be);
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		boolean addedStress = super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		boolean addedSoap = containedFluidTooltip(tooltip, isPlayerSneaking, blockEntity.tank.getCapability());
		return addedStress || addedSoap;
	}
}
