package dev.bubbleworks.client;

import dev.bubbleworks.Bubbleworks;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;

public class BubblePartialModels {

	/** The wheel of wand loops inside the Mechanical Bubbler. Modelled to spin around the X axis. */
	public static final PartialModel WAND_WHEEL =
		PartialModel.of(Bubbleworks.asResource("block/mechanical_bubbler/wand_wheel"));

	/** Loads this class, so the models above are known before models get baked. */
	static void init() {
	}

	private BubblePartialModels() {
	}
}
