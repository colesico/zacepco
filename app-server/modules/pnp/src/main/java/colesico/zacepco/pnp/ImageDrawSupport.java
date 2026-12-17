package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.FitMode;
import colesico.zacepco.script.model.pnpdoc.LayerBlendMode;
import colesico.zacepco.script.pkg.ResourcePath;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import java.io.IOException;

final class ImageDrawSupport {

    private ImageDrawSupport() {
    }

    static void draw(DrawRenderContext context,
                     ResourcePath path,
                     ResourcePath mask,
                     float x,
                     float top,
                     float width,
                     float height,
                     FitMode fit,
                     float opacity,
                     LayerBlendMode blendMode) throws IOException {

        if (path == null || !context.resources().contains(path) || width <= 0f || height <= 0f) {
            return;
        }

        PDImageXObject image = context.resources().loadImage(context.pdf(), path,
                mask != null && context.resources().contains(mask) ? mask : null);

        float areaWidth = context.geometry().mmToPt(width);
        float areaHeight = context.geometry().mmToPt(height);
        float areaX = context.geometry().mmToPt(x);
        float areaY = context.geometry().pageY(context.pageSize(), top, height);

        FitMode mode = fit != null ? fit : FitMode.contain;
        float scale = switch (mode) {
            case cover -> Math.max(areaWidth / image.getWidth(), areaHeight / image.getHeight());
            case fill -> 0f;
            default -> Math.min(areaWidth / image.getWidth(), areaHeight / image.getHeight());
        };

        float imageWidth = mode == FitMode.fill ? areaWidth : image.getWidth() * scale;
        float imageHeight = mode == FitMode.fill ? areaHeight : image.getHeight() * scale;
        float imageX = areaX + (areaWidth - imageWidth) / 2f;
        float imageY = areaY + (areaHeight - imageHeight) / 2f;

        boolean opacityApplied = DrawSupport.beginLayer(context.cs(), opacity, blendMode);
        if (mode == FitMode.cover) {
            context.cs().saveGraphicsState();
            context.cs().addRect(areaX, areaY, areaWidth, areaHeight);
            context.cs().clip();
        }

        context.cs().drawImage(image, imageX, imageY, imageWidth, imageHeight);

        if (mode == FitMode.cover) {
            context.cs().restoreGraphicsState();
        }
        if (opacityApplied) {
            context.cs().restoreGraphicsState();
        }
    }
}
