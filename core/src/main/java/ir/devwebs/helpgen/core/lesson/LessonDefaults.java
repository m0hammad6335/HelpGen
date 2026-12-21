package ir.devwebs.helpgen.core.lesson;

import ir.devwebs.helpgen.api.model.Mode;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Shared schema defaults. Each call creates an independent set of        |
 * | editable values.                                                       |
 * >------------------------------------------------------------------------<
 */
public final class LessonDefaults {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the LessonDefaults utility class.             |
     * >------------------------------------------------------------------------<
     */
    private LessonDefaults() {}

    /**
     * <------------------------------------------------------------------------>
     * | Baseline lesson fields, with camera and display preferences selected   |
     * | by renderer.                                                           |
     * >------------------------------------------------------------------------<
     */
    public static Map<String, Object> lesson(String id, Mode renderer, int slot) {
        String mode = renderer.key();
        Map<String, Object> t = new LinkedHashMap<>();
        t.put("mode", mode);
        t.put("enabled", true);
        t.put("permission", "");
        t.put("requires", "");
        t.put("cooldown", "0s");
        t.put("commands", new ArrayList<String>());
        t.put("menu.visible", true);
        t.put("menu.slot", slot);
        t.put("menu.title", "&b" + id.toUpperCase(Locale.ROOT));
        t.put("menu.icon", mode.equals("npc") ? "VILLAGER_SPAWN_EGG" : "COMPASS");
        t.put(
                "menu.lore",
                Arrays.asList(
                        "&7{mode} • {total} steps", "&7Completions: {runs}", "&eClick to start"));
        t.put("camera.lock", mode.equals("spect"));
        t.put("camera.allow-look", !mode.equals("spect"));
        t.put("camera.hide-scoreboard", mode.equals("spect"));
        t.put("camera.hide-bossbars", mode.equals("spect"));
        t.put("camera.return", mode.equals("spect"));
        t.put("display.bossbar", mode.equals("spect"));
        t.put("display.color", "BLUE");
        t.put("display.style", "SOLID");
        t.put("display.title", false);
        t.put("display.subtitle", "&7{step} / {total}");
        t.put("display.chat", false);
        t.put("display.actionbar", false);
        t.put("display.hologram", !mode.equals("spect"));
        t.put("display.sound", "");
        t.put("view.anchor", mode.equals("npc") ? "fixed" : "front");
        t.put("view.distance", 2.0);
        t.put("view.height", 0.0);
        t.put("view.side", 0.0);
        t.put("view.spacing", 0.27);
        t.put("view.orbit-speed", 25.0);
        t.put("npc.type", "WARDEN");
        t.put("npc.name", "&bGuide");
        t.put("npc.skin", "m0hammad1");
        t.put("npc.scale", 0.7);
        t.put("npc.glow", false);
        t.put("npc.silent", true);
        t.put("npc.face-player", true);
        t.put("npc.speed", 3.0);
        t.put("npc.text-height", 0.38);
        t.put("controls.skip", false);
        t.put("controls.pause", true);
        t.put("controls.sneak-stop", false);
        t.put("controls.timeout", "600s");
        t.put("reward.enabled", false);
        t.put("reward.once", true);
        t.put("reward.money", 0.0);
        t.put("reward.xp", 0);
        t.put("reward.message", "&aReward received!/n&7Thanks, {player}.");
        t.put("reward.commands", new ArrayList<String>());
        t.putAll(lessonOptions());
        return t;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Default destination, motion and initial narration.                     |
     * >------------------------------------------------------------------------<
     */
    public static Map<String, Object> stage() {
        Map<String, Object> step = new LinkedHashMap<>();
        step.put("loc", "here");
        step.put("motion", "SMOOTH");
        step.put("amplitude", 1.5);
        step.put("path", new ArrayList<String>());
        step.put("texts.1.time", "5s");
        step.put("texts.1.message", "&bWelcome, {player}! &fThis is {name}.");
        step.put("wait-radius", 0.0);
        step.put("wait-click", false);
        step.putAll(stageOptions());
        return step;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Settings added during upgrades to schema version three.                |
     * >------------------------------------------------------------------------<
     */
    public static Map<String, Object> globalOptions() {
        return fields(
                "settings.backups",
                30,
                "settings.autosave",
                "15s",
                "settings.languages",
                Arrays.asList("en", "fa"),
                "settings.network",
                false,
                "settings.server-name",
                "local",
                "settings.assistant",
                "docs_player",
                "settings.suggestions",
                true,
                "settings.failed-attempts",
                3,
                "settings.private-packets",
                false,
                "settings.web.enabled",
                false,
                "settings.web.port",
                8787,
                "settings.resource-pack",
                "",
                "settings.bar-glyph",
                "\uE001",
                "skins.default",
                "m0hammad1",
                "pools.starter",
                Arrays.asList("100 DIAMOND 1", "60 GOLD_INGOT 3"),
                "settings.recovery",
                true);
    }

    /**
     * <------------------------------------------------------------------------>
     * | Shared lesson options which are safe to backfill on older lessons.     |
     * >------------------------------------------------------------------------<
     */
    public static Map<String, Object> lessonOptions() {
        return fields(
                "category",
                "General",
                "draft",
                false,
                "revision",
                1,
                "resume",
                true,
                "conditions",
                list(),
                "actions.start",
                list(),
                "actions.complete",
                list(),
                "actions.stop",
                list(),
                "recommend",
                "",
                "region",
                "",
                "practice",
                false,
                "practice-items",
                Arrays.asList("IRON_PICKAXE 1", "STONE 32"),
                "party",
                false,
                "pack",
                false,
                "camera.strict-lock",
                true,
                "view.follow-ticks",
                1,
                "npc.spawn",
                "here",
                "npc.label",
                "",
                "npc.require-click",
                false,
                "npc.recorded-speed",
                true,
                "npc.pathfind",
                false,
                "npc.wait-distance",
                0.0,
                "npc.return-distance",
                0.0,
                "npc.personality",
                "friendly",
                "npc.helmet",
                "",
                "npc.chestplate",
                "",
                "npc.leggings",
                "",
                "npc.boots",
                "",
                "npc.hand",
                "",
                "npc.offhand",
                "",
                "npc.emote",
                "none",
                "npc.mythic",
                "",
                "npc.companions",
                list(),
                "controls.confirm-skip",
                true,
                "controls.speed",
                1.0,
                "view.scale",
                1.0,
                "view.icon",
                "",
                "view.opacity",
                255,
                "view.fade-distance",
                0.0,
                "view.animation",
                "none",
                "view.smart",
                true,
                "view.interactive",
                false,
                "view.layers",
                list(),
                "view.billboard",
                "CENTER",
                "view.background",
                true,
                "view.background-color",
                "default",
                "view.background-opacity",
                96,
                "view.block-light",
                -1,
                "view.sky-light",
                -1,
                "view.shadow",
                true,
                "view.see-through",
                false,
                "view.alignment",
                "CENTER",
                "view.line-width",
                240,
                "view.scale-x",
                1.0,
                "view.scale-y",
                1.0,
                "view.smooth-ticks",
                1,
                "view.horizontal-offset",
                0.65,
                "view.vertical-offset",
                0.38,
                "view.yaw",
                0.0,
                "view.pitch",
                0.0,
                "view.modern",
                true,
                "reward.pool",
                "",
                "reward.pick",
                0,
                "reward.choose",
                false,
                "reward.period",
                "once",
                "reward.conditions",
                list(),
                "reward.animation",
                false,
                "reward.currency",
                "vault",
                "reward.limit",
                0,
                "reward.chance",
                100.0,
                "reward.permission",
                "");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Stage controls for objectives, mode switches, cues and branching.      |
     * >------------------------------------------------------------------------<
     */
    public static Map<String, Object> stageOptions() {
        return fields(
                "mode",
                "inherit",
                "npc-click",
                "auto",
                "recorded",
                false,
                "camera-lock",
                "auto",
                "allow-look",
                "auto",
                "track",
                "",
                "orbit",
                0.0,
                "orbit-speed",
                30.0,
                "orbit-height",
                1.0,
                "zoom",
                0,
                "shake",
                0.0,
                "transition",
                "none",
                "bars",
                false,
                "pointer",
                false,
                "highlight",
                false,
                "tasks",
                list(),
                "task-hints",
                true,
                "objective",
                "",
                "amount",
                1,
                "deadline",
                "0s",
                "failure",
                "retry",
                "question",
                "",
                "answers",
                list(),
                "correct",
                0,
                "branches",
                list(),
                "next",
                "",
                "actions.enter",
                list(),
                "actions.finish",
                list(),
                "actions.fail",
                list(),
                "reward-pool",
                "",
                "npc-speaker",
                "",
                "conditions",
                list(),
                "server",
                "",
                "extension",
                "");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Frame defaults preserve the parent motion curve.                       |
     * >------------------------------------------------------------------------<
     */
    public static Map<String, Object> frameOptions() {
        return fields("motion", "inherit", "pause", "0s", "speed", 1.0, "effect", "");
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve list for lesson defaults.                                      |
     * >------------------------------------------------------------------------<
     */
    private static List<String> list() {
        return new ArrayList<>();
    }

    /**
     * <------------------------------------------------------------------------>
     * | Preserve insertion order for editors displaying fields in authored     |
     * | order.                                                                 |
     * >------------------------------------------------------------------------<
     */
    private static Map<String, Object> fields(Object... pairs) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) values.put((String) pairs[i], pairs[i + 1]);
        return values;
    }
}
