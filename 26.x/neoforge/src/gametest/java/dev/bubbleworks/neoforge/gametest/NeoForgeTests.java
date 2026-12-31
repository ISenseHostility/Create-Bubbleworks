package dev.bubbleworks.neoforge.gametest;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import dev.bubbleworks.Bubbleworks;
import dev.bubbleworks.gametest.BubbleTests;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Fabric finds the shared tests by itself, but here each one has to be registered. */
@Mod("bubbleworks_gametest")
public class NeoForgeTests {

	private static final List<Method> TESTS = Arrays.stream(BubbleTests.class.getDeclaredMethods())
		.filter(method -> method.isAnnotationPresent(GameTest.class))
		.toList();

	public NeoForgeTests(IEventBus modBus) {
		DeferredRegister<Consumer<GameTestHelper>> functions =
			DeferredRegister.create(Registries.TEST_FUNCTION, Bubbleworks.ID);
		TESTS.forEach(test -> functions.register(name(test), () -> helper -> run(test, helper)));
		functions.register(modBus);
		modBus.addListener(NeoForgeTests::registerTests);
	}

	private static void registerTests(RegisterGameTestsEvent event) {
		var environment = event.registerEnvironment(Bubbleworks.asResource("tests"),
			new TestEnvironmentDefinition.AllOf(List.of()));
		for (Method test : TESTS) {
			GameTest settings = test.getAnnotation(GameTest.class);
			Identifier id = Bubbleworks.asResource(name(test));
			event.registerTest(id, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id),
				new TestData<>(environment, Identifier.parse(settings.structure()), settings.maxTicks(), 0, true)));
		}
	}

	private static String name(Method test) {
		return test.getName()
			.toLowerCase(Locale.ROOT);
	}

	private static void run(Method test, GameTestHelper helper) {
		try {
			test.invoke(new BubbleTests(), helper);
		} catch (InvocationTargetException e) {
			throw e.getCause() instanceof RuntimeException cause ? cause : new RuntimeException(e.getCause());
		} catch (IllegalAccessException e) {
			throw new RuntimeException(e);
		}
	}
}
