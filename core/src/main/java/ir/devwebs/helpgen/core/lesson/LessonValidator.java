package ir.devwebs.helpgen.core.lesson;

import ir.devwebs.helpgen.api.model.*;
import ir.devwebs.helpgen.core.*;
import ir.devwebs.helpgen.core.camera.Poses;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Pure definition checks usable by other plugins, build tools and the    |
 * | runtime adapter.                                                       |
 * >------------------------------------------------------------------------<
 */
public final class LessonValidator {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the LessonValidator utility class.            |
     * >------------------------------------------------------------------------<
     */
    private LessonValidator() {}

    /**
     * <------------------------------------------------------------------------>
     * | Accept file-safe lowercase identifiers up to forty characters.         |
     * >------------------------------------------------------------------------<
     */
    public static boolean validId(String id) {
        return id != null && id.matches("[a-z0-9_-]{1,40}");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Collect errors by stage so authors can fix several fields in one edit. |
     * >------------------------------------------------------------------------<
     */
    public static List<String> validate(Tutorial tutorial) {
        List<String> errors = new ArrayList<>();
        if (!validId(tutorial.id())) errors.add("Invalid tutorial ID");
        if (tutorial.stages().isEmpty()) errors.add("No stages");
        Set<String> names = new LinkedHashSet<>();
        for (Stage stage : tutorial.stages()) {
            if (!validId(stage.id()) || !names.add(stage.id()))
                errors.add("Invalid or repeated stage " + stage.id());
        }
        for (Stage stage : tutorial.stages()) {
            String prefix = stage.id() + " • ";
            if (stage.amount() < 1) errors.add(prefix + "Invalid objective count");
            List<String> targets = new ArrayList<>(stage.branches());
            targets.add(stage.next());
            for (String id : targets)
                if (!id.isEmpty() && !id.equals("end") && !names.contains(id))
                    errors.add(prefix + "Missing stage " + id);
            try {
                new ir.devwebs.helpgen.core.objective.ObjectiveRule(
                        stage.objective(), stage.amount());
                new ir.devwebs.helpgen.core.objective.TaskSequence(stage.tasks());
                Poses.decode(stage.location());
                for (Caption line : stage.captions()) {
                    if (Timeline.ticks(line.duration()) == 0)
                        errors.add(prefix + "Zero caption duration");
                }
                for (Keyframe frame : stage.frames()) {
                    Poses.decode(frame.location());
                    if (Timeline.ticks(frame.duration()) == 0)
                        errors.add(prefix + "Zero frame duration");
                    Timeline.ticks(frame.hold());
                    if (!(frame.speed() >= .1 && frame.speed() <= 10))
                        errors.add(prefix + "Invalid frame speed");
                    if (!frame.motion().equals("inherit")) Motion.valueOf(frame.motion());
                }
            } catch (IllegalArgumentException ex) {
                errors.add(prefix + ex.getMessage());
            }
        }
        return Collections.unmodifiableList(errors);
    }
}
