package dev.bubbleworks.fabric;

import java.util.List;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import com.zurrtum.create.client.foundation.utility.CreateLang;

import dev.bubbleworks.BubbleCatcherBlockEntity;
import net.minecraft.network.chat.Component;

/** What Engineer's Goggles show: where the items go, or why they can't. */
class BubbleCatcherTooltip extends TooltipBehaviour<BubbleCatcherBlockEntity> implements IHaveGoggleInformation {

	BubbleCatcherTooltip(BubbleCatcherBlockEntity be) {
		super(be);
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		List<Component> lines = blockEntity.describe();
		for (int line = 0; line < lines.size(); line++)
			CreateLang.builder()
				.add(lines.get(line))
				.forGoggles(tooltip, line == 0 ? 0 : 1);
		return true;
	}
}
