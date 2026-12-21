package ir.devwebs.helpgen.spigot.camera;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.zip.*;

import javax.imageio.ImageIO;

/**
 * <------------------------------------------------------------------------>
 * | Generate the optional title glyphs as a standalone pack. The owner     |
 * | chooses its hosting URL.                                               |
 * >------------------------------------------------------------------------<
 */
public final class CinemaPack {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the CinemaPack utility class.                 |
     * >------------------------------------------------------------------------<
     */
    private CinemaPack() {}

    /**
     * <------------------------------------------------------------------------>
     * | The default metadata targets 1.21.4. Allow the server owner to select  |
     * | another format.                                                        |
     * >------------------------------------------------------------------------<
     */
    public static File build(File folder, int format) throws IOException {
        File target = new File(folder, "HelpGen-cinema.zip");
        Path temp = Files.createTempFile(folder.toPath(), "cinema-", ".tmp");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(temp))) {
            add(
                    zip,
                    "pack.mcmeta",
                    "{\"pack\":{\"pack_format\":"
                            + format
                            + ",\"description\":\"HelpGen Cinema\"}}");
            StringBuilder providers = new StringBuilder("{\"providers\":[");
            for (int i = 0; i < 3; i++) {
                String name = i == 0 ? "bars" : i == 1 ? "black" : "white";
                BufferedImage image = new BufferedImage(256, 64, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = image.createGraphics();
                g.setColor(i == 2 ? Color.WHITE : Color.BLACK);
                if (i == 0) {
                    g.fillRect(0, 0, 256, 9);
                    g.fillRect(0, 55, 256, 9);
                } else g.fillRect(0, 0, 256, 64);
                g.dispose();
                zip.putNextEntry(new ZipEntry("assets/helpgen/textures/font/" + name + ".png"));
                ImageIO.write(image, "PNG", zip);
                zip.closeEntry();
                if (i > 0) providers.append(',');
                providers
                        .append("{\"type\":\"bitmap\",\"file\":\"helpgen:font/")
                        .append(name)
                        .append(".png\",\"ascent\":32,\"height\":64,\"chars\":[\"")
                        .append((char) (0xE001 + i))
                        .append("\"]}");
            }
            add(zip, "assets/minecraft/font/default.json", providers.append("]}").toString());
        }
        Files.move(temp, target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        return target;
    }

    /**
     * <------------------------------------------------------------------------>
     * | Append one resource to the generated ZIP archive.                      |
     * >------------------------------------------------------------------------<
     */
    private static void add(ZipOutputStream zip, String path, String text) throws IOException {
        zip.putNextEntry(new ZipEntry(path));
        zip.write(text.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
