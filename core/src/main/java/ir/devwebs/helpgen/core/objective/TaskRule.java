package ir.devwebs.helpgen.core.objective;

import ir.devwebs.helpgen.api.model.Pose;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | One ordered requirement. Block targets use integer positions and       |
 * | visits use a sphere.                                                   |
 * >------------------------------------------------------------------------<
 */
public final class TaskRule {
    private static final Set<String> LOCATED =
            new HashSet<>(
                    Arrays.asList("open", "close", "click", "break", "place", "kill", "pickup"));
    private final String kind, target, hint;
    private final int amount;
    private final Pose point;
    private final double radius;

    /**
     * <------------------------------------------------------------------------>
     * | Parse an optional count, event and target, position and player-facing  |
     * | hint.                                                                  |
     * >------------------------------------------------------------------------<
     */
    public TaskRule(String line) {
        String[] parts = line.trim().split("\\s+=>\\s+", 2);
        hint = parts.length == 2 ? parts[1] : parts[0];
        String[] count = parts[0].split("\\s*\\*\\s+", 2);
        boolean counted = count.length == 2 && count[0].matches("\\d+");
        amount = counted ? Integer.parseInt(count[0]) : 1;
        if (amount < 1) throw new IllegalArgumentException("Positive task count required");
        String[] fields = (counted ? count[1] : parts[0]).split("\\s+", 2);
        if (fields.length != 2)
            throw new IllegalArgumentException("Expected task and target: " + line);
        kind = fields[0].toLowerCase(Locale.ROOT);
        if (kind.equals("visit")) {
            String[] xyz = fields[1].split("\\s+");
            int end = xyz.length - 1;
            if (end < 4 || amount != 1)
                throw new IllegalArgumentException("visit world x y z radius");
            radius = Double.parseDouble(xyz[end]);
            if (!(radius > 0 && radius <= 30000000))
                throw new IllegalArgumentException("Invalid visit radius");
            point = location(xyz, end, false);
            target = "";
        } else {
            radius = 0;
            String[] data =
                    LOCATED.contains(kind)
                            ? fields[1].split("\\s+@\\s+", 2)
                            : new String[] {fields[1]};
            target = normalize(kind, data[0]);
            if (target.isEmpty()) throw new IllegalArgumentException("Missing task target");
            if (!kind.equals("signal")) new ObjectiveRule(kind + " " + target, amount);
            if (data.length == 2) {
                String[] xyz = data[1].split("\\s+");
                point = location(xyz, xyz.length, true);
            } else point = null;
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Use stable menu keys and zero-based slots, independent of translated   |
     * | inventory titles.                                                      |
     * >------------------------------------------------------------------------<
     */
    private static String normalize(String kind, String raw) {
        String text = raw.trim();
        switch (kind) {
            case "command":
            case "applied":
                return command(text);
            case "menu":
            case "exit":
                if (!text.matches("[a-zA-Z0-9_-]+"))
                    throw new IllegalArgumentException("Expected a menu key");
                return text.toLowerCase(Locale.ROOT);
            case "button":
                String[] pair = text.split("\\s+");
                if (pair.length != 2
                        || !pair[1].matches("[0-9]{1,2}")
                        || Integer.parseInt(pair[1]) >= 54)
                    throw new IllegalArgumentException("Expected menu key and slot 0 to 53");
                return normalize("menu", pair[0]) + " " + Integer.parseInt(pair[1]);
            default:
                return text;
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Parse numbers from the right so a world name may contain spaces.       |
     * >------------------------------------------------------------------------<
     */
    private static Pose location(String[] values, int end, boolean block) {
        if (end < 4) throw new IllegalArgumentException("Expected world x y z");
        double[] xyz = new double[3];
        for (int i = 0; i < 3; i++) {
            double n = Double.parseDouble(values[end - 3 + i]);
            if (!Double.isFinite(n) || Math.abs(n) > 30000000 || block && n != Math.floor(n))
                throw new IllegalArgumentException("Invalid coordinates");
            xyz[i] = n;
        }
        return new Pose(
                String.join(" ", Arrays.copyOf(values, end - 3)), xyz[0], xyz[1], xyz[2], 0, 0);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Normalize whitespace and the label, preserving case-sensitive command  |
     * | arguments.                                                             |
     * >------------------------------------------------------------------------<
     */
    static String command(String input) {
        String[] tokens = input.trim().replaceFirst("^/", "").split("\\s+");
        tokens[0] = tokens[0].toLowerCase(Locale.ROOT);
        return String.join(" ", tokens);
    }

    /**
     * <------------------------------------------------------------------------>
     * | A missing world location can never satisfy a targeted inventory        |
     * | requirement.                                                           |
     * >------------------------------------------------------------------------<
     */
    public boolean matches(String event, String value, Pose at) {
        if (!kind.equalsIgnoreCase(event)) return false;
        if (kind.equals("command") || kind.equals("applied")) return target.equals(command(value));
        if (!kind.equals("visit") && !target.equalsIgnoreCase(value)) return false;
        if (point == null) return true;
        if (at == null || !point.world().equals(at.world())) return false;
        if (radius == 0)
            return Math.floor(at.x()) == point.x()
                    && Math.floor(at.y()) == point.y()
                    && Math.floor(at.z()) == point.z();
        double dx = at.x() - point.x(), dy = at.y() - point.y(), dz = at.z() - point.z();
        return dx * dx + dy * dy + dz * dz <= radius * radius;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the kind for this task rule.                                    |
     * >------------------------------------------------------------------------<
     */
    public String kind() {
        return kind;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the target for this task rule.                                  |
     * >------------------------------------------------------------------------<
     */
    public String target() {
        return target;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the hint for this task rule.                                    |
     * >------------------------------------------------------------------------<
     */
    public String hint() {
        return hint;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the amount for this task rule.                                  |
     * >------------------------------------------------------------------------<
     */
    public int amount() {
        return amount;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Include the exact world target in the portable status without exposing |
     * | mutable state.                                                         |
     * >------------------------------------------------------------------------<
     */
    public Optional<Pose> location() {
        return Optional.ofNullable(point);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the positive visit radius or zero for an exact or unlocated     |
     * | match.                                                                 |
     * >------------------------------------------------------------------------<
     */
    public double radius() {
        return radius;
    }
}
