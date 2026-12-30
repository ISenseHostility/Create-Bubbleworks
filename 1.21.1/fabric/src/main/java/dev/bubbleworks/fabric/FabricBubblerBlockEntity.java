package dev.bubbleworks.fabric;

import java.util.List;

import com.simibubi.create.foundation.utility.CreateLang;

import dev.bubbleworks.BubbleTags;
import dev.bubbleworks.MechanicalBubblerBlockEntity;
import dev.bubbleworks.Platform;
import net.createmod.catnip.lang.LangBuilder;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SidedStorageBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

class FabricBubblerBlockEntity extends MechanicalBubblerBlockEntity implements SidedStorageBlockEntity {

	/** Items can only be put in. The way out is a bubble. */
	private final Storage<ItemVariant> itemInput =
		FilteringStorage.insertOnlyOf(InventoryStorage.of(inventory, null));

	FabricBubblerBlockEntity(BlockPos pos, BlockState state) {
		super(pos, state);
	}

	@Override
	public Storage<ItemVariant> getItemStorage(Direction side) {
		return itemInput;
	}

	@Override
	public Storage<FluidVariant> getFluidStorage(Direction side) {
		return new FilteringStorage<>(tank.getCapability()) {
			@Override
			protected boolean canInsert(FluidVariant resource) {
				return resource.getFluid()
					.is(BubbleTags.SOAP);
			}
		};
	}

	/** Says the same as Create's own method for this, which shows the unit untranslated in this port. */
	@Override
	protected boolean addSoapTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		CreateLang.translate("gui.goggles.fluid_container")
			.forGoggles(tooltip);
		int soap = Platform.INSTANCE.getSoap(tank);
		if (soap == 0) {
			CreateLang.translate("gui.goggles.fluid_container.capacity")
				.add(millibuckets(TANK_CAPACITY).style(ChatFormatting.GOLD))
				.style(ChatFormatting.GRAY)
				.forGoggles(tooltip, 1);
			return true;
		}
		CreateLang.fluidName(tank.getPrimaryHandler()
			.getFluid())
			.style(ChatFormatting.GRAY)
			.forGoggles(tooltip, 1);
		CreateLang.builder()
			.add(millibuckets(soap).style(ChatFormatting.GOLD))
			.text(ChatFormatting.GRAY, " / ")
			.add(millibuckets(TANK_CAPACITY).style(ChatFormatting.DARK_GRAY))
			.forGoggles(tooltip, 1);
		return true;
	}

	private static LangBuilder millibuckets(int amount) {
		return CreateLang.number(amount)
			.add(CreateLang.translate("generic.unit.millibuckets"));
	}
}
