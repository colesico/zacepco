package colesico.zacepco.pnp;

import colesico.zacepco.script.pkg.ResourcePath;
import colesico.zacepco.script.pkg.ScriptPackage;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashSet;
import java.util.Set;

final class PnpResources {

    private final ScriptPackage scriptPackage;
    private final Set<ResourcePath> resources;

    PnpResources(ScriptPackage scriptPackage) {
        this.scriptPackage = scriptPackage;
        this.resources = new HashSet<>(scriptPackage.driver().listResources());
    }

    boolean contains(ResourcePath path) {
        return path != null && resources.contains(path);
    }

    byte[] read(ResourcePath path) {
        try (InputStream is = scriptPackage.resource(path).inputStream()) {
            return is.readAllBytes();
        } catch (IOException ioe) {
            throw new UncheckedIOException(ioe);
        }
    }

    PDImageXObject loadImage(PDDocument pdf, ResourcePath path) throws IOException {
        return loadImage(pdf, path, null);
    }

    PDImageXObject loadImage(PDDocument pdf, ResourcePath path, ResourcePath mask) throws IOException {
        byte[] bytes = read(path);
        if (mask != null && contains(mask)) {
            bytes = applyMask(bytes, read(mask));
        }
        return PDImageXObject.createFromByteArray(pdf, bytes, path.asString());
    }

    private byte[] applyMask(byte[] imageBytes, byte[] maskBytes) throws IOException {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(imageBytes));
        BufferedImage mask = ImageIO.read(new ByteArrayInputStream(maskBytes));
        if (image == null || mask == null) {
            return imageBytes;
        }

        int width = image.getWidth();
        int height = image.getHeight();

        BufferedImage scaledMask = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D graphics = scaledMask.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.drawImage(mask, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }

        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = image.getRGB(x, y);
                int alpha = (rgb >>> 24) & 0xFF;
                int luminance = scaledMask.getRGB(x, y) & 0xFF;
                int maskedAlpha = alpha * luminance / 255;
                result.setRGB(x, y, (maskedAlpha << 24) | (rgb & 0x00FFFFFF));
            }
        }

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(result, "png", output);
        return output.toByteArray();
    }
}
