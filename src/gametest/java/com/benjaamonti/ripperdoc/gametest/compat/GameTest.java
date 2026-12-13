//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.gametest.compat;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// Minecraft 26.3 has no test annotations any more; tests are registry entries. The tests keep the
// 1.21.1 annotation, and GameTestRegistration turns each one into a test function and a test.
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface GameTest {
    String template() default "";

    String batch() default "defaultBatch";

    int timeoutTicks() default 100;
}
*///?}
