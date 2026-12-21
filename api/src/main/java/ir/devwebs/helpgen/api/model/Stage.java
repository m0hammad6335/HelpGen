package ir.devwebs.helpgen.api.model;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Immutable stage definition. A missing mode inherits the tutorial's     |
 * | renderer.                                                              |
 * >------------------------------------------------------------------------<
 */
public final class Stage {
    private final String id, location, next, objective;
    private final Mode mode;
    private final int amount;
    private final List<String> tasks;

    /**
     * <------------------------------------------------------------------------>
     * | Ordered event requirements, in addition to the original single         |
     * | objective.                                                             |
     * >------------------------------------------------------------------------<
     */
    public List<String> tasks() {
        return tasks;
    }

    private final List<Caption> captions;
    private final List<Keyframe> frames;
    private final List<String> branches;

    /**
     * <------------------------------------------------------------------------>
     * | Initialize Stage with builder.                                         |
     * >------------------------------------------------------------------------<
     */
    private Stage(Builder builder) {
        id = Objects.requireNonNull(builder.id);
        location = Objects.requireNonNull(builder.location);
        mode = builder.mode;
        next = Objects.requireNonNull(builder.next);
        objective = Objects.requireNonNull(builder.objective);
        amount = builder.amount;
        tasks = Collections.unmodifiableList(new ArrayList<>(builder.tasks));
        captions = Collections.unmodifiableList(new ArrayList<>(builder.captions));
        frames = Collections.unmodifiableList(new ArrayList<>(builder.frames));
        branches = Collections.unmodifiableList(new ArrayList<>(builder.branches));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the id for this stage.                                          |
     * >------------------------------------------------------------------------<
     */
    public String id() {
        return id;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the location for this stage.                                    |
     * >------------------------------------------------------------------------<
     */
    public String location() {
        return location;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the optional renderer override for this stage.                  |
     * >------------------------------------------------------------------------<
     */
    public Optional<Mode> mode() {
        return Optional.ofNullable(mode);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the next for this stage.                                        |
     * >------------------------------------------------------------------------<
     */
    public String next() {
        return next;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the objective for this stage.                                   |
     * >------------------------------------------------------------------------<
     */
    public String objective() {
        return objective;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the amount for this stage.                                      |
     * >------------------------------------------------------------------------<
     */
    public int amount() {
        return amount;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the captions for this stage.                                    |
     * >------------------------------------------------------------------------<
     */
    public List<Caption> captions() {
        return captions;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the frames for this stage.                                      |
     * >------------------------------------------------------------------------<
     */
    public List<Keyframe> frames() {
        return frames;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the branches for this stage.                                    |
     * >------------------------------------------------------------------------<
     */
    public List<String> branches() {
        return branches;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Start a stage definition with the supplied unique ID.                  |
     * >------------------------------------------------------------------------<
     */
    public static Builder builder(String id) {
        return new Builder(id);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Builds stages without depending on server objects or a YAML parser.    |
     * >------------------------------------------------------------------------<
     */
    public static final class Builder {
        private final String id;
        private String location = "here", next = "", objective = "";
        private int amount = 1;
        private final List<String> tasks = new ArrayList<>();

        /**
         * <------------------------------------------------------------------------>
         * | Append a requirement without changing the order of previous events.    |
         * >------------------------------------------------------------------------<
         */
        public Builder task(String rule) {
            tasks.add(Objects.requireNonNull(rule));
            return this;
        }

        private Mode mode;
        private final List<Caption> captions = new ArrayList<>();
        private final List<Keyframe> frames = new ArrayList<>();
        private final List<String> branches = new ArrayList<>();

        /**
         * <------------------------------------------------------------------------>
         * | Initialize Builder with id.                                            |
         * >------------------------------------------------------------------------<
         */
        private Builder(String id) {
            this.id = id;
        }

        /**
         * <------------------------------------------------------------------------>
         * | Choose a destination for this stage, including the player's starting   |
         * | pose.                                                                  |
         * >------------------------------------------------------------------------<
         */
        public Builder location(String pose) {
            location = pose;
            return this;
        }

        /**
         * <------------------------------------------------------------------------>
         * | Choose a destination for this stage, including the player's starting   |
         * | pose.                                                                  |
         * >------------------------------------------------------------------------<
         */
        public Builder location(Pose pose) {
            return location(pose.encode());
        }

        /**
         * <------------------------------------------------------------------------>
         * | Override the lesson renderer for this stage.                           |
         * >------------------------------------------------------------------------<
         */
        public Builder mode(Mode mode) {
            this.mode = mode;
            return this;
        }

        /**
         * <------------------------------------------------------------------------>
         * | Append a timed caption in playback order.                              |
         * >------------------------------------------------------------------------<
         */
        public Builder caption(Caption caption) {
            captions.add(Objects.requireNonNull(caption));
            return this;
        }

        /**
         * <------------------------------------------------------------------------>
         * | Append a timed caption in playback order.                              |
         * >------------------------------------------------------------------------<
         */
        public Builder caption(String text, String time) {
            return caption(new Caption(text, time));
        }

        /**
         * <------------------------------------------------------------------------>
         * | Append a movement segment before the first caption.                    |
         * >------------------------------------------------------------------------<
         */
        public Builder frame(Keyframe frame) {
            frames.add(Objects.requireNonNull(frame));
            return this;
        }

        /**
         * <------------------------------------------------------------------------>
         * | Override the default sequential stage link.                            |
         * >------------------------------------------------------------------------<
         */
        public Builder next(String id) {
            next = id;
            return this;
        }

        /**
         * <------------------------------------------------------------------------>
         * | Associate the next answer number with a destination stage.             |
         * >------------------------------------------------------------------------<
         */
        public Builder branch(String target) {
            branches.add(Objects.requireNonNull(target));
            return this;
        }

        /**
         * <------------------------------------------------------------------------>
         * | Require a matching event or predicate before leaving this stage.       |
         * >------------------------------------------------------------------------<
         */
        public Builder objective(String rule, int count) {
            objective = rule;
            amount = count;
            return this;
        }

        /**
         * <------------------------------------------------------------------------>
         * | Freeze the stage collections for safe playback.                        |
         * >------------------------------------------------------------------------<
         */
        public Stage build() {
            return new Stage(this);
        }
    }
}
