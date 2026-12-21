package ir.devwebs.helpgen.core;

import static org.junit.Assert.*;

import ir.devwebs.helpgen.api.model.*;
import ir.devwebs.helpgen.api.platform.PlaybackPort;
import ir.devwebs.helpgen.core.playback.LessonRun;

import org.junit.Test;

import java.util.Collections;

public class GuideGateTest implements PlaybackPort {
    private boolean clicked, done;
    private int frames;

    /**
     * <------------------------------------------------------------------------>
     * | Enter using stage, mode in GuideGateTest.                              |
     * >------------------------------------------------------------------------<
     */
    public void enter(Stage stage, Mode mode) {}

    /**
     * <------------------------------------------------------------------------>
     * | Check travel for guide gate test.                                      |
     * >------------------------------------------------------------------------<
     */
    public boolean travel() {
        if (frames == 4) return false;
        frames++;
        return true;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Check recorded motion for guide gate test.                             |
     * >------------------------------------------------------------------------<
     */
    public boolean recordedMotion() {
        return frames < 4;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Render using line, first, elapsed, duration in GuideGateTest.          |
     * >------------------------------------------------------------------------<
     */
    public void render(Caption line, boolean first, int elapsed, int duration) {
        if (first) clicked = false;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the caption confirmed for this guide gate test.                 |
     * >------------------------------------------------------------------------<
     */
    public boolean captionConfirmed() {
        return clicked;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the ready for this guide gate test.                             |
     * >------------------------------------------------------------------------<
     */
    public boolean ready() {
        return done;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Return the leave for this guide gate test.                             |
     * >------------------------------------------------------------------------<
     */
    public int leave() {
        return 0;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that preserve recording speed and wait for every caption and    |
     * | task.                                                                  |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void preserveRecordingSpeedAndWaitForEveryCaptionAndTask() throws Exception {
        Stage intro =
                Stage.builder("intro").caption("First", "0.1s").caption("Second", "0.1s").build();
        LessonRun run =
                new LessonRun(
                        new Tutorial("smith", Mode.NPC, Collections.singletonList(intro)),
                        this,
                        4,
                        0,
                        false);
        run.start();
        run.tick();
        assertEquals(1, frames);
        for (int i = 0; i < 20; i++) run.tick();
        assertEquals(1, run.caption());
        assertEquals(2, run.elapsed());
        clicked = true;
        run.tick();
        assertEquals(2, run.caption());
        assertFalse(clicked);
        clicked = true;
        run.tick();
        assertFalse(run.complete());
        done = true;
        run.tick();
        assertTrue(run.complete());
    }
}
