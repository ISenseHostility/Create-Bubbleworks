package dev.bubbleworks.client;

import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;

import dev.bubbleworks.Bubbleworks;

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
