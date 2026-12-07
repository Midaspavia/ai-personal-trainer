package ch.zhaw.it.pm3.aipersonaltrainer.strategy;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for {@link StrategyFactory}.
 *
 * Verifies:
 * - Known names / aliases produce the correct Strategy types
 * - createAll(...) produces a list with the requested strategies
 * - Unknown names result in IllegalArgumentException
 */
class StrategyFactoryTest {

    @Test
    void testCreateAllStrategies() {
        // Einzel-Erzeugung
        Strategy squat = StrategyFactory.create("SquatStrategy");
        Strategy pushup = StrategyFactory.create("PushUpStrategy");
        Strategy jumpingJacks = StrategyFactory.create("JumpingJacksStrategy"); // ggf. Alias anpassen

        assertEquals(SquatStrategy.class, squat.getClass());
        assertEquals(PushUpStrategy.class, pushup.getClass());
        assertEquals(JumpingJacksStrategy.class, jumpingJacks.getClass());

        // Sammel-Erzeugung
        List<Strategy> strategies = StrategyFactory.createAll(
                List.of("SquatStrategy", "PushUpStrategy", "JumpingJacksStrategy") // ggf. Aliases anpassen
        );

        assertEquals(3, strategies.size(), "createAll should create exactly 3 strategies");
        assertTrue(strategies.stream().anyMatch(s -> s instanceof SquatStrategy));
        assertTrue(strategies.stream().anyMatch(s -> s instanceof PushUpStrategy));
        assertTrue(strategies.stream().anyMatch(s -> s instanceof JumpingJacksStrategy));
    }

    @Test
    void testUnknownStrategy() {
        assertThrows(IllegalArgumentException.class,
                () -> StrategyFactory.create("unknown_exercise"),
                "Unknown strategy name should throw IllegalArgumentException");

        assertThrows(IllegalArgumentException.class,
                () -> StrategyFactory.createAll(List.of("squat", "does_not_exist")),
                "createAll should also fail when any name is unknown");
    }
}