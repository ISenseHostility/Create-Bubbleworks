package dev.bubbleworks.gametest;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collection;

import dev.bubbleworks.Bubbleworks;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.neoforged.neoforge.gametest.GameTestHolder;

/** NeoForge would add its own prefixes to the name of the template, so the shared tests can't be registered directly. */
@GameTestHolder(Bubbleworks.ID)
public class NeoForgeTests {
    @GameTestGenerator
    public static Collection<TestFunction> sharedTests() {
        return Arrays.stream(BubbleTests.class.getDeclaredMethods())
            .filter(method -> method.isAnnotationPresent(GameTest.class))
            .map(NeoForgeTests::toFunction)
            .toList();
    }

    private static TestFunction toFunction(Method method) {
        GameTest test = method.getAnnotation(GameTest.class);
        return new TestFunction(test.batch(), method.getName().toLowerCase(), test.template(), test.timeoutTicks(),
            test.setupTicks(), test.required(), helper -> run(method, helper));
    }

    private static void run(Method method, GameTestHelper helper) {
        try {
            method.invoke(null, helper);
        } catch (InvocationTargetException e) {
            throw e.getCause() instanceof RuntimeException cause ? cause : new RuntimeException(e.getCause());
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }
}
