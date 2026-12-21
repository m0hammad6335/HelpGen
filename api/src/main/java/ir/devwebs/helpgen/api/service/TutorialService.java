package ir.devwebs.helpgen.api.service;

import ir.devwebs.helpgen.api.model.Tutorial;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Server-thread authoring operations. A failed validation leaves the old |
 * | lesson intact.                                                         |
 * >------------------------------------------------------------------------<
 */
public interface TutorialService {
    /**
     * <------------------------------------------------------------------------>
     * | Read a detached lesson definition by stable ID.                        |
     * >------------------------------------------------------------------------<
     */
    Optional<Tutorial> find(String id);

    /**
     * <------------------------------------------------------------------------>
     * | Collect definition errors without publishing the lesson.               |
     * >------------------------------------------------------------------------<
     */
    List<String> validate(Tutorial lesson);

    /**
     * <------------------------------------------------------------------------>
     * | Create a new lesson, rejecting duplicate identifiers.                  |
     * >------------------------------------------------------------------------<
     */
    void create(Tutorial lesson) throws Exception;

    /**
     * <------------------------------------------------------------------------>
     * | Edit only the supplied paths, preserving reward item metadata and      |
     * | provider settings.                                                     |
     * >------------------------------------------------------------------------<
     */
    void patch(String id, Map<String, ?> settings) throws Exception;

    /**
     * <------------------------------------------------------------------------>
     * | Toggle publication without deleting the draft.                         |
     * >------------------------------------------------------------------------<
     */
    void publish(String id, boolean published) throws Exception;

    /**
     * <------------------------------------------------------------------------>
     * | Remove an existing lesson after validating references.                 |
     * >------------------------------------------------------------------------<
     */
    void delete(String id) throws Exception;
}
