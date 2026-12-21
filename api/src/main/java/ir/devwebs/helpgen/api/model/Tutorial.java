package ir.devwebs.helpgen.api.model;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Portable lesson definition. Extension settings are scalar values or    |
 * | lists of strings.                                                      |
 * >------------------------------------------------------------------------<
 */
public final class Tutorial {
    private final String id;
    private final Mode mode;
    private final List<Stage> stages;
    private final Map<String, Object> settings;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize Tutorial with id, mode, stages.                             |
     * >------------------------------------------------------------------------<
     */
    public Tutorial(String id, Mode mode, List<Stage> stages) {
        this(id, mode, stages, Collections.emptyMap());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Initialize Tutorial with id, mode, stages, settings.                   |
     * >------------------------------------------------------------------------<
     */
    public Tutorial(String id, Mode mode, List<Stage> stages, Map<String, ?> settings) {
        this.id = Objects.requireNonNull(id);
        this.mode = Objects.requireNonNull(mode);
        this.stages = Collections.unmodifiableList(new ArrayList<>(stages));
        Map<String, Object> copy = new LinkedHashMap<>();
        for (Map.Entry<String, ?> entry : settings.entrySet()) {
            Object value = entry.getValue();
            if (value instanceof List) {
                List<?> values = (List<?>) value;
                if (!values.stream().allMatch(String.class::isInstance))
                    throw new IllegalArgumentException("String list required");
                value = Collections.unmodifiableList(new ArrayList<>(values));
            } else if (!(value instanceof String
                    || value instanceof Boolean
                    || value instanceof Number)) {
                throw new IllegalArgumentException("Invalid setting " + entry.getKey());
            }
            copy.put(entry.getKey(), value);
        }
        this.settings = Collections.unmodifiableMap(copy);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the id for this tutorial.                                       |
     * >------------------------------------------------------------------------<
     */
    public String id() {
        return id;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the mode for this tutorial.                                     |
     * >------------------------------------------------------------------------<
     */
    public Mode mode() {
        return mode;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the stages for this tutorial.                                   |
     * >------------------------------------------------------------------------<
     */
    public List<Stage> stages() {
        return stages;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the settings for this tutorial.                                 |
     * >------------------------------------------------------------------------<
     */
    public Map<String, Object> settings() {
        return settings;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Find a named stage without exposing mutable lesson state.              |
     * >------------------------------------------------------------------------<
     */
    public Optional<Stage> stage(String id) {
        return stages.stream().filter(s -> s.id().equals(id)).findFirst();
    }
}
