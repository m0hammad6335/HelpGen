package ir.devwebs.helpgen.core.view;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * <------------------------------------------------------------------------>
 * | Portable eye-relative placement. Offsets use the viewer’s local screen |
 * | axes even when looking straight up or down.                            |
 * >------------------------------------------------------------------------<
 */
public final class ViewAnchor {
    public static final List<String> NAMES =
            Collections.unmodifiableList(
                    Arrays.asList(
                            "front",
                            "left",
                            "right",
                            "top",
                            "bottom",
                            "top-left",
                            "top-right",
                            "bottom-left",
                            "bottom-right",
                            "fixed",
                            "block",
                            "orbit"));
    public final double x, y, z;

    /**
     * <------------------------------------------------------------------------>
     * | A world-axis displacement from the current eye position.               |
     * >------------------------------------------------------------------------<
     */
    private ViewAnchor(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Project a named screen anchor into world coordinates with the same yaw |
     * | and pitch convention as Minecraft.                                     |
     * >------------------------------------------------------------------------<
     */
    public static ViewAnchor offset(
            String anchor,
            double yaw,
            double pitch,
            double distance,
            double side,
            double height,
            double horizontal,
            double vertical) {
        if (anchor.endsWith("left")) side -= distance * horizontal;
        if (anchor.endsWith("right")) side += distance * horizontal;
        if (anchor.startsWith("top")) height += distance * vertical;
        if (anchor.startsWith("bottom")) height -= distance * vertical;
        double y = Math.toRadians(yaw), p = Math.toRadians(pitch);
        double forward = distance * Math.cos(p) + height * Math.sin(p);
        return new ViewAnchor(
                -Math.sin(y) * forward - Math.cos(y) * side,
                height * Math.cos(p) - distance * Math.sin(p),
                Math.cos(y) * forward - Math.sin(y) * side);
    }
}
