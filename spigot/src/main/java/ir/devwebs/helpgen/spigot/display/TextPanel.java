package ir.devwebs.helpgen.spigot.display;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Entity;

/**
 * <------------------------------------------------------------------------>
 * | One native TextDisplay. Keep reflection behind the modern-server       |
 * | boundary and update metadata only when a value changes.                |
 * >------------------------------------------------------------------------<
 */
final class TextPanel {
    private final Entity entity;
    private final ConfigurationSection config;
    private final Class<?> label, display;
    private String previous;
    private double visibility = -1;
    private int previousLight = -1;

    /**
     * <------------------------------------------------------------------------>
     * | Apply persistent style once per entity. Legacy servers never load the  |
     * | display classes or ARGB methods.                                       |
     * >------------------------------------------------------------------------<
     */
    TextPanel(Entity entity, ConfigurationSection config) throws Exception {
        this.entity = entity;
        this.config = config;
        label = Class.forName("org.bukkit.entity.TextDisplay");
        display = Class.forName("org.bukkit.entity.Display");
        enumSetting(display, "setBillboard", "Billboard", "billboard");
        enumSetting(label, "setAlignment", "TextAlignment", "alignment");
        set("setShadowed", boolean.class, "shadow");
        set("setSeeThrough", boolean.class, "see-through");
        set("setLineWidth", int.class, "line-width");
        boolean enabled = config.getBoolean("view.background");
        String color = config.getString("view.background-color", "default");
        boolean auto = enabled && color.equals("default");
        label.getMethod("setDefaultBackground", boolean.class).invoke(entity, auto);
        if (!auto) {
            int rgb = enabled ? Integer.parseInt(color.substring(1), 16) : 0;
            int alpha = enabled ? config.getInt("view.background-opacity") : 0;
            Object argb =
                    Color.class
                            .getMethod("fromARGB", int.class, int.class, int.class, int.class)
                            .invoke(null, alpha, rgb >> 16, (rgb >> 8) & 255, rgb & 255);
            label.getMethod("setBackgroundColor", Color.class).invoke(entity, argb);
        }
        try {
            display.getMethod("setTeleportDuration", int.class)
                    .invoke(entity, config.getInt("view.smooth-ticks"));
        } catch (NoSuchMethodException olderDisplay) {
        }
    }

    /**
     * <------------------------------------------------------------------------>
     * | Resolve a display enum from its public API class.                      |
     * >------------------------------------------------------------------------<
     */
    private void enumSetting(Class<?> owner, String method, String type, String key)
            throws Exception {
        Class<?> kind = Class.forName(owner.getName() + "$" + type);
        owner.getMethod(method, kind)
                .invoke(entity, kind.getField(config.getString("view." + key)).get(null));
    }

    /**
     * <------------------------------------------------------------------------>
     * | Read validated style values from the immutable session snapshot.       |
     * >------------------------------------------------------------------------<
     */
    private void set(String method, Class<?> type, String key) throws Exception {
        label.getMethod(method, type).invoke(entity, config.get("view." + key));
    }

    /**
     * <------------------------------------------------------------------------>
     * | A single overridden channel samples its counterpart from the world.    |
     * | Two automatic channels use normal client lighting.                     |
     * >------------------------------------------------------------------------<
     */
    private void light(Location at) throws Exception {
        int block = config.getInt("view.block-light", -1),
                sky = config.getInt("view.sky-light", -1);
        if (block < 0 && sky < 0) return;
        if (block < 0) block = at.getBlock().getLightFromBlocks();
        if (sky < 0) sky = at.getBlock().getLightFromSky();
        if (previousLight == block * 16 + sky) return;
        Class<?> type = Class.forName("org.bukkit.entity.Display$Brightness");
        display.getMethod("setBrightness", type)
                .invoke(entity, type.getConstructor(int.class, int.class).newInstance(block, sky));
        previousLight = block * 16 + sky;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Reuse static transformation and text on follow ticks. Quantize fading  |
     * | at the same precision as client text opacity.                          |
     * >------------------------------------------------------------------------<
     */
    void update(String text, Location at, double distance) throws Exception {
        if (!text.equals(previous)) {
            label.getMethod("setText", String.class).invoke(entity, text);
            previous = text;
        }
        light(at);
        double fade = config.getDouble("view.fade-distance");
        double next = fade > 0 ? Math.round(Math.max(0, 1 - distance / fade) * 255) / 255d : 1;
        if (next == visibility) return;
        int opacity = (int) (config.getInt("view.opacity", 255) * next);
        label.getMethod("setTextOpacity", byte.class).invoke(entity, (byte) opacity);
        Object transform = display.getMethod("getTransformation").invoke(entity);
        Object scale = transform.getClass().getMethod("getScale").invoke(transform);
        float size = (float) (config.getDouble("view.scale") * next);
        scale.getClass()
                .getMethod("set", float.class, float.class, float.class)
                .invoke(
                        scale,
                        size * (float) config.getDouble("view.scale-x"),
                        size * (float) config.getDouble("view.scale-y"),
                        size);
        display.getMethod("setTransformation", transform.getClass()).invoke(entity, transform);
        visibility = next;
    }
}
