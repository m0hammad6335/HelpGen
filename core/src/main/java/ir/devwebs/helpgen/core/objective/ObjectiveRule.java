package ir.devwebs.helpgen.core.objective;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Normalized event matcher. The adapter supplies the observed material   |
 * | or command.                                                            |
 * >------------------------------------------------------------------------<
 */
public final class ObjectiveRule {
    private static final Set<String> TYPES =
            new HashSet<>(
                    Arrays.asList(
                            "",
                            "break",
                            "place",
                            "kill",
                            "inventory",
                            "wear",
                            "pickup",
                            "click",
                            "craft",
                            "region",
                            "open",
                            "close",
                            "menu",
                            "button",
                            "exit",
                            "applied",
                            "command",
                            "custom"));
    private final String kind, target;
    private final int required;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize ObjectiveRule with rule, required.                          |
     * >------------------------------------------------------------------------<
     */
    public ObjectiveRule(String rule, int required) {
        String[] parts = rule.trim().split("\\s+", 2);
        this.kind = parts[0].toLowerCase(Locale.ROOT);
        this.target = parts.length == 2 ? parts[1] : "";
        if (!TYPES.contains(kind) || required < 1)
            throw new IllegalArgumentException("Invalid objective " + rule);
        this.required = required;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Match event names and optional targets without case sensitivity.       |
     * >------------------------------------------------------------------------<
     */
    public boolean accepts(String event, String value) {
        if (kind.equals("applied"))
            return kind.equalsIgnoreCase(event)
                    && (target.isEmpty()
                            || TaskRule.command(target).equals(TaskRule.command(value)));
        return !kind.isEmpty()
                && kind.equalsIgnoreCase(event)
                && (target.isEmpty() || target.equalsIgnoreCase(value));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Saturate at the required amount even for very large external credit    |
     * | values.                                                                |
     * >------------------------------------------------------------------------<
     */
    public int credit(int previous, int amount) {
        if (amount < 1 || previous < 0)
            throw new IllegalArgumentException("Invalid objective credit");
        return (int) Math.min(required, (long) previous + amount);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the kind for this objective rule.                               |
     * >------------------------------------------------------------------------<
     */
    public String kind() {
        return kind;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the target for this objective rule.                             |
     * >------------------------------------------------------------------------<
     */
    public String target() {
        return target;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the required for this objective rule.                           |
     * >------------------------------------------------------------------------<
     */
    public int required() {
        return required;
    }
}
