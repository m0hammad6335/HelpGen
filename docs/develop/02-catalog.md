# Build, validate, and publish a tutorial

**HelpGen 1.0.0** · Java developers · 02 / 6 · [Contents](../index.md)

This lesson creates `quarry_intro`. A player reads an introduction, breaks three stone blocks, then sees a closing message. Run the installer from an administrator-only setup action on the server thread. Leave the existing sample `mine` intact.

## Create a draft

Save `QuarryLesson.java` beside [QuarryPlugin](01-setup.md). The first stage uses VIEW so the player can interact with the world. The second stage inherits the same mode.

```java
package example.enrollment;

import ir.devwebs.helpgen.api.HelpGenApi;
import ir.devwebs.helpgen.api.model.Mode;
import ir.devwebs.helpgen.api.model.Stage;
import ir.devwebs.helpgen.api.model.Tutorial;
import ir.devwebs.helpgen.api.service.TutorialService;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class QuarryLesson {
    public static void install(HelpGenApi api) throws Exception {
        TutorialService catalog = api.catalog();
        if (catalog.find("quarry_intro").isPresent()) {
            throw new IllegalStateException("quarry_intro already exists");
        }
        Stage dig = Stage.builder("dig")
            .caption("Break three stone blocks.", "4s")
            .task("3 * break STONE => Mine three stone blocks")
            .next("exit")
            .build();
        Stage exit = Stage.builder("exit")
            .caption("Good work. Return to the foreman.", "3s")
            .build();
        Tutorial lesson = new Tutorial("quarry_intro", Mode.VIEW,
            Arrays.asList(dig, exit), Collections.singletonMap("draft", true));

        List<String> problems = catalog.validate(lesson);
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException(String.join("\n", problems));
        }
        catalog.create(lesson);
    }

    public static void release(HelpGenApi api) throws Exception {
        TutorialService catalog = api.catalog();
        catalog.patch("quarry_intro",
            Collections.singletonMap("menu.title", "&6Quarry induction"));
        catalog.publish("quarry_intro", true);
    }
}
```

1. Call `QuarryLesson.install(api)` once. Catch and log exceptions in your command handler. Check the draft in the editor and select an available menu slot.
2. Review inherited defaults, world access, and any reward settings. Test in an area where your player can actually break `STONE`.
3. Call `QuarryLesson.release(api)` after review. The title change and publish are **two separate writes**. A failed publish may leave the new title on a draft.
4. Start `/tutorial quarry_intro`. Wait for the caption, break three stone blocks, and check that the closing line plays. Replace `"mine"` with `"quarry_intro"` in the earlier command to open it from `/quarry`.

## How definitions become live data

`validate` checks IDs, stage references, timings, frames, and task syntax. Spigot then maps the definition onto a detached copy of its configuration and runs schema checks. Validation temporarily clears the same ID in the copy, so an empty result cannot guarantee uniqueness. `create` checks the live ID again.

The mapper applies server defaults, writes ordered stages, then applies `settings`. A setting that overlaps a builder field wins. Use the typed builders for the graph and reserve settings for additional fields such as `draft` or `menu.title`. Numbered texts and frames start at 1. Stage links use **IDs**, independent of list indices.

| Change | Call | Effect |
| --- | --- | --- |
| Inspect | `catalog.find("quarry_intro")` | Optional definition with ordered stages |
| Adjust one value | `catalog.patch("quarry_intro", Collections.singletonMap("steps.dig.texts.1.time", "6s"))` | Updates an existing leaf |
| Withdraw | `catalog.publish("quarry_intro", false)` | Marks a draft |
| Republish | `catalog.publish("quarry_intro", true)` | Runs publishing checks, clears draft and advances revision |
| Retire permanently | `catalog.delete("quarry_intro")` | Removes the definition. Back it up first |

Patch keys are relative to the lesson. Supply a Boolean for a switch, a number for a numeric field, and a list for a list. Unknown paths, whole configuration sections and incompatible types fail. Schema checks still apply to values of the right Java type.

## Shape the route

`Stage.builder("dig").location("here")` uses the player's position. To fix a destination, pass `new Pose("world", 12.5, 65, -7.5, 90f, 0f)` to `location`. A frame's pose is the **start** of a leg. Travel proceeds to the next frame and finally to the destination.

For a quiz, append `branch("practice")` and `branch("exit")` in answer order and configure the question and answers on that stage. A valid answer picks its numbered branch. Otherwise `next` or the following ordered stage supplies the route. An empty next link on the last stage ends the run. Reserve `end` for an explicit terminal link to avoid ambiguity.

**Checkpoint** — Read back `catalog.find("quarry_intro").get().stage("dig").get().tasks()` after confirming both optionals are present. The list should contain exactly the mining rule. The definition omits serialized reward items, so use the server's backup mechanism for full-fidelity backups.

---

[← Previous · Connect a Java plugin to HelpGen](01-setup.md) · [Contents](../index.md) · [Next · Drive playback from game events →](03-playback.md)
