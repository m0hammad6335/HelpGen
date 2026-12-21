package ir.devwebs.helpgen.core;

import static org.junit.Assert.*;

import ir.devwebs.helpgen.api.model.*;
import ir.devwebs.helpgen.api.platform.PlaybackPort;
import ir.devwebs.helpgen.core.camera.CameraTrack;
import ir.devwebs.helpgen.core.objective.*;
import ir.devwebs.helpgen.core.playback.LessonRun;
import ir.devwebs.helpgen.core.progress.Completion;
import ir.devwebs.helpgen.core.storage.*;

import org.junit.*;
import org.junit.rules.TemporaryFolder;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Exercise the production playback and persistence paths with no game    |
 * | server on the classpath.                                               |
 * >------------------------------------------------------------------------<
 */
public class PortableRuntimeTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    /**
     * <------------------------------------------------------------------------>
     * | A synchronous observer records what a renderer would receive.          |
     * >------------------------------------------------------------------------<
     */
    private static class Viewer implements PlaybackPort {
        final List<String> log = new ArrayList<>();
        int saves;
        int travel;
        boolean ready = true;

        /**
         * <------------------------------------------------------------------------>
         * | Enter using stage, mode in Viewer.                                     |
         * >------------------------------------------------------------------------<
         */
        public void enter(Stage stage, Mode mode) {
            log.add(stage.id() + " " + mode.key());
        }

        /**
         * <------------------------------------------------------------------------>
         * | Check travel for viewer.                                               |
         * >------------------------------------------------------------------------<
         */
        public boolean travel() {
            return travel-- > 0;
        }

        /**
         * <------------------------------------------------------------------------>
         * | Render using line, first, elapsed, duration in Viewer.                 |
         * >------------------------------------------------------------------------<
         */
        public void render(Caption line, boolean first, int elapsed, int duration) {
            if (first) log.add(line.text() + " " + elapsed + "/" + duration);
        }

        /**
         * <------------------------------------------------------------------------>
         * | Return the ready for this viewer.                                      |
         * >------------------------------------------------------------------------<
         */
        public boolean ready() {
            return ready;
        }

        /**
         * <------------------------------------------------------------------------>
         * | Return the leave for this viewer.                                      |
         * >------------------------------------------------------------------------<
         */
        public int leave() {
            return 2;
        }

        /**
         * <------------------------------------------------------------------------>
         * | Save in Viewer.                                                        |
         * >------------------------------------------------------------------------<
         */
        public void save() {
            saves++;
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve tour for portable runtime test.                                |
     * >------------------------------------------------------------------------<
     */
    private Tutorial tour() {
        return new Tutorial(
                "example",
                Mode.VIEW,
                Arrays.asList(
                        Stage.builder("intro")
                                .caption("hi", "0.1s")
                                .branch("left")
                                .branch("right")
                                .build(),
                        Stage.builder("left").next("end").build(),
                        Stage.builder("right").mode(Mode.NPC).build()));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that shared templates are self contained drafts.                |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void sharedTemplatesAreSelfContainedDrafts() {
        assertEquals(10, ir.devwebs.helpgen.core.lesson.TutorialTemplates.names().size());
        for (String preset : ir.devwebs.helpgen.core.lesson.TutorialTemplates.names()) {
            Tutorial lesson =
                    ir.devwebs.helpgen.core.lesson.TutorialTemplates.create(preset, "example");
            assertEquals(true, lesson.settings().get("draft"));
            assertTrue(ir.devwebs.helpgen.core.lesson.LessonValidator.validate(lesson).isEmpty());
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that travel then caption then branch without server.            |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void travelThenCaptionThenBranchWithoutServer() throws Exception {
        Viewer viewer = new Viewer();
        viewer.travel = 1;
        LessonRun run = new LessonRun(tour(), viewer, 1, 2, false);
        run.start();
        run.tick();
        assertEquals(0, run.caption());
        run.tick();
        run.pause(true);
        run.tick();
        assertEquals(2, run.age());
        run.pause(false);
        run.tick();
        viewer.ready = false;
        run.tick();
        assertEquals("intro", run.current().id());
        viewer.ready = true;
        run.tick();
        run.tick();
        run.tick();
        assertTrue(run.complete());
        assertEquals(3, viewer.saves);
        assertEquals(Arrays.asList("intro view", "hi 0/2", "right npc"), viewer.log);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that restore and stop inside callback.                          |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void restoreAndStopInsideCallback() throws Exception {
        final LessonRun[] holder = new LessonRun[1];
        Viewer viewer =
                new Viewer() {
                    /**
                     * <------------------------------------------------------------------------>
                     * | Resolve leave for portable runtime test.                               |
                     * >------------------------------------------------------------------------<
                     */
                    @Override
                    public int leave() {
                        holder[0].stop();
                        return 2;
                    }
                };
        LessonRun run = holder[0] = new LessonRun(tour(), viewer, 4, 0, false);
        run.restore("intro", 20, 1, 1);
        run.tick();
        assertEquals(22, run.age());
        assertFalse(run.complete());
        assertEquals(Arrays.asList("intro view", "hi 1/2"), viewer.log);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that previews cannot persist.                                   |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void previewsCannotPersist() throws Exception {
        Viewer viewer = new Viewer();
        LessonRun run = new LessonRun(tour(), viewer, 1, 1, true);
        run.start();
        run.seek(2);
        assertEquals(0, viewer.saves);
        assertEquals(2, run.elapsed());
        assertThrows(IllegalArgumentException.class, () -> run.seek(12001));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that timeout does not count paused time.                        |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void timeoutDoesNotCountPausedTime() throws Exception {
        Tutorial definition =
                new Tutorial(
                        "example",
                        Mode.VIEW,
                        tour().stages(),
                        Collections.singletonMap("controls.timeout", "0.05s"));
        LessonRun run = new LessonRun(definition, new Viewer(), 1, 0, false);
        run.start();
        run.pause(true);
        run.tick();
        run.tick();
        run.pause(false);
        run.tick();
        assertThrows(IllegalStateException.class, run::tick);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that quiz state survives disconnect.                            |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void quizStateSurvivesDisconnect() {
        ObjectiveState state = new ObjectiveState(new ObjectiveRule("break STONE", 3), 2, 2, 20);
        assertTrue(state.prompt());
        assertFalse(state.prompt());
        assertFalse(state.observe("break", "DIRT", 1));
        assertTrue(state.observe("break", "STONE", 1));
        state.answer(2);
        state.restore(state.progress(), state.elapsed(), state.answer());
        assertFalse(state.prompt());
        assertThrows(IllegalArgumentException.class, () -> state.answer(1));
        state.credit(Integer.MAX_VALUE);
        assertTrue(state.satisfied());
        assertFalse(state.failed());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that camera hold and resume do not repeat cue.                  |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void cameraHoldAndResumeDoNotRepeatCue() throws Exception {
        Pose a = new Pose("world", 0, 0, 0, 0, 0), b = new Pose("world", 8, 0, 0, 0, 0);
        CameraTrack track = new CameraTrack(0);
        track.frames(
                Collections.singletonList(
                        new Keyframe("here", "0.2s", "inherit", "0.05s", 2, "hello")),
                a,
                b,
                Motion.LINEAR);
        List<String> cues = new ArrayList<>();
        assertEquals(0, track.advance(cues::add).x(), 0);
        track.restore(track.index(), track.tick());
        assertEquals(4, track.advance(cues::add).x(), 0);
        assertEquals(8, track.advance(cues::add).x(), 0);
        assertEquals(Collections.singletonList("hello"), cues);
        assertFalse(track.moving());
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that migration respects conflicting target.                     |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void migrationRespectsConflictingTarget() throws Exception {
        UUID id = UUID.randomUUID();
        try (ProgressStore source = ProgressStore.open(folder.newFolder(), Collections.emptyMap());
                ProgressStore target =
                        ProgressStore.open(folder.newFolder(), Collections.emptyMap())) {
            source.write(id, "language: fa\nname: آموزش\n");
            assertEquals(1, RecordMigration.copy(source, target));
            assertEquals(source.read(id), target.read(id));
            assertEquals(1, RecordMigration.copy(source, target));
            target.write(id, "language: en\n");
            assertThrows(IllegalStateException.class, () -> RecordMigration.copy(source, target));
            assertEquals("language: en\n", target.read(id));
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Verify that completion reserves only eligible rewards.                 |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void completionReservesOnlyEligibleRewards() {
        List<String> before = Collections.nCopies(58, "old");
        Map<String, Object> changes = Completion.changes("mine", 2, 50, 100L, true, before);
        assertEquals(50, ((List<?>) changes.get("history.mine")).size());
        assertTrue(changes.containsKey("resume"));
        assertEquals(true, changes.get("pending.mine"));
        assertFalse(
                Completion.changes("mine", 3, 51, 101L, false, before).containsKey("pending.mine"));
    }
}
