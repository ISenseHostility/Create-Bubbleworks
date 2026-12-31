package dev.bubbleworks.neoforge.gametest;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Marks an in-game test. NeoForge has nothing like this, and on Fabric its own annotation takes the place of this one. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface GameTest {

	String structure();

	int maxTicks();
}
