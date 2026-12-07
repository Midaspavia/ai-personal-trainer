package ch.zhaw.it.pm3.aipersonaltrainer.strategy;

import java.util.ArrayList;
import java.util.List;

/**
 * Factory for creating Strategy instances by name.
 * Supports multiple aliases for the same strategy type.
 */
public class StrategyFactory {

    /**
     * Creates a Strategy instance based on the given name.
     * Supports multiple aliases for each strategy type.
     *
     * @param name the strategy name or alias
     * @return the corresponding strategy instance
     * @throws IllegalArgumentException if the strategy name is unknown
     */
    public static Strategy create(String name) {
        switch (name) {

            // === Squat ===
            case "SquatStrategy":
            case "BendingLegsStrategy":
                return new SquatStrategy();

            // === Push-ups ===
            case "PushUpStrategy":
                return new PushUpStrategy();

            // === Jumping Jacks ===
            case "JumpingJacksStrategy":
            case "JumpingJackStrategy":
                return new JumpingJacksStrategy();


            default:
                throw new IllegalArgumentException("Unknown strategy: " + name);
        }
    }

    /**
     * Creates a list of Strategy instances from a list of strategy names.
     *
     * @param names the list of strategy names
     * @return list of strategy instances, empty if names is null
     * @throws IllegalArgumentException if any strategy name is unknown
     */
    public static List<Strategy> createAll(List<String> names) {
        List<Strategy> list = new ArrayList<>();
        if (names == null) {
            return list;
        }
        for (String n : names) {
            list.add(create(n));
        }
        return list;
    }
}