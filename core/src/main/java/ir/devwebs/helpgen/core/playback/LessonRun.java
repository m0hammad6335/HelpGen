package ir.devwebs.helpgen.core.playback;

import ir.devwebs.helpgen.api.model.*;
import ir.devwebs.helpgen.api.platform.PlaybackPort;
import ir.devwebs.helpgen.core.Timeline;
import ir.devwebs.helpgen.core.lesson.LessonGraph;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | One platform-independent playback state machine. Drive it from a 20 Hz |
 * | scheduler.                                                             |
 * >------------------------------------------------------------------------<
 */
public final class LessonRun {
    private final Tutorial lesson;
    private final PlaybackPort port;
    private final PlaybackClock clock;
    private final LessonGraph graph;
    private final List<String> order = new ArrayList<>();
    private final int timeout, autosave;
    private final boolean preview;
    private boolean paused, complete, stopped;
    private int index = -1, caption, elapsed, duration, age, generation;

    /**
     * <------------------------------------------------------------------------>
     * | Build the stage graph before any change to the viewer.                 |
     * >------------------------------------------------------------------------<
     */
    public LessonRun(
            Tutorial lesson, PlaybackPort port, double speed, int autosave, boolean preview) {
        this.lesson = Objects.requireNonNull(lesson);
        this.port = Objects.requireNonNull(port);
        this.clock = new PlaybackClock(speed);
        this.preview = preview;
        this.autosave = autosave;
        this.timeout =
                Timeline.ticks(
                        String.valueOf(lesson.settings().getOrDefault("controls.timeout", "600s")));
        for (Stage stage : lesson.stages()) order.add(stage.id());
        if (order.isEmpty()) throw new IllegalArgumentException("Empty tutorial");
        graph = new LessonGraph(order);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Enter the first stage without advancing its timeline.                  |
     * >------------------------------------------------------------------------<
     */
    public void start() throws Exception {
        if (index >= 0) throw new IllegalStateException("Already started");
        jump(order.get(0));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Terminal runs cannot be restarted by stale event handlers.             |
     * >------------------------------------------------------------------------<
     */
    public void stop() {
        stopped = true;
        generation++;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Distinguish successful completion from cancellation.                   |
     * >------------------------------------------------------------------------<
     */
    public boolean complete() {
        return complete;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the paused for this lesson run.                                 |
     * >------------------------------------------------------------------------<
     */
    public boolean paused() {
        return paused;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Freeze playback without discarding the fractional clock.               |
     * >------------------------------------------------------------------------<
     */
    public void pause(boolean value) {
        paused = value;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the clock for this lesson run.                                  |
     * >------------------------------------------------------------------------<
     */
    public PlaybackClock clock() {
        return clock;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Count elapsed logical ticks, excluding pauses.                         |
     * >------------------------------------------------------------------------<
     */
    public int age() {
        return age;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the one-based stage position or zero before entry.              |
     * >------------------------------------------------------------------------<
     */
    public int number() {
        return index + 1;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return zero during travel and one-based numbers during narration.      |
     * >------------------------------------------------------------------------<
     */
    public int caption() {
        return caption;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return ticks consumed by the current caption.                          |
     * >------------------------------------------------------------------------<
     */
    public int elapsed() {
        return elapsed;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Use the opening stage for pre-start events.                            |
     * >------------------------------------------------------------------------<
     */
    public Stage current() {
        return lesson.stages().get(Math.max(index, 0));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Explicit jumps and retries both reset caption timing and invalidate    |
     * | old callbacks.                                                         |
     * >------------------------------------------------------------------------<
     */
    public void jump(String id) throws Exception {
        if (stopped || complete) return;
        int target = order.indexOf(id);
        if (target < 0 && "end".equals(id)) {
            complete = true;
            return;
        }
        if (target < 0) throw new IllegalArgumentException("Unknown stage " + id);
        index = target;
        generation++;
        caption = elapsed = duration = 0;
        port.enter(current(), current().mode().orElse(lesson.mode()));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resume within a caption, tolerating a shortened script since the last  |
     * | save.                                                                  |
     * >------------------------------------------------------------------------<
     */
    public void restore(String id, int age, int line, int elapsed) throws Exception {
        this.age = Math.max(0, age);
        jump(id);
        if (stopped || complete) return;
        caption = Math.max(0, Math.min(line, current().captions().size()));
        if (caption > 0) {
            duration = Timeline.ticks(current().captions().get(caption - 1).duration());
            this.elapsed = Math.max(0, Math.min(elapsed, duration));
            draw(true);
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Follow the selected link or default order. Explicit skips omit stage   |
     * | effects.                                                               |
     * >------------------------------------------------------------------------<
     */
    public void advance(int answer) throws Exception {
        if (stopped || complete) return;
        Stage stage = current();
        Optional<String> next = graph.next(stage.id(), stage.next(), stage.branches(), answer);
        if (next.isPresent()) jump(next.get());
        else complete = true;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Convert a scheduler pulse into zero or more logical ticks at the       |
     * | current speed.                                                         |
     * >------------------------------------------------------------------------<
     */
    public void tick() throws Exception {
        if (index < 0 || stopped || complete) return;
        if (paused) {
            draw(false);
            return;
        }
        int count = port.recordedMotion() ? 1 : clock.advance(false);
        while (count-- > 0 && !paused && !stopped && !complete) frame();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Rewind the current preview and scrub without crossing a second stage   |
     * | boundary.                                                              |
     * >------------------------------------------------------------------------<
     */
    public void seek(int ticks) throws Exception {
        if (!preview || ticks < 0 || ticks > 12000)
            throw new IllegalArgumentException("Preview seek limit is 600s");
        jump(current().id());
        int initial = generation;
        while (ticks-- > 0 && generation == initial && !stopped && !complete) frame();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Re-check the generation after callbacks which may cancel, retry or     |
     * | redirect the run.                                                      |
     * >------------------------------------------------------------------------<
     */
    private void frame() throws Exception {
        int initial = generation;
        age++;
        if (timeout > 0 && age > timeout) throw new IllegalStateException("Tutorial timed out");
        if (!preview && autosave > 0 && age % autosave == 0) port.save();
        if (initial != generation) return;
        port.pulse(age);
        if (initial != generation) return;
        if (port.travel() || initial != generation) return;
        if (caption > 0 && elapsed >= duration && !port.captionConfirmed()) {
            draw(false);
            return;
        }
        if (caption == 0 || elapsed >= duration) {
            if (caption >= current().captions().size()) {
                boolean ready = port.ready();
                if (initial != generation) return;
                if (ready) {
                    int choice = port.leave();
                    if (initial == generation) advance(choice);
                } else draw(false);
                return;
            }
            duration = Timeline.ticks(current().captions().get(caption++).duration());
            elapsed = 0;
            draw(true);
        } else draw(false);
        if (initial == generation) elapsed++;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Stages without text can still contain objectives and movement.         |
     * >------------------------------------------------------------------------<
     */
    private void draw(boolean first) throws Exception {
        if (caption > 0)
            port.render(current().captions().get(caption - 1), first, elapsed, duration);
    }
}
