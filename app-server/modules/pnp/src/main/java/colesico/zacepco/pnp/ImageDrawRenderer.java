package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.ImageDrawSpec;
import colesico.zacepco.script.pkg.ResourcePath;

import java.io.IOException;

final class ImageDrawRenderer implements DrawRenderer<ImageDrawSpec> {

    @Override
    public Class<ImageDrawSpec> specType() {
        return ImageDrawSpec.class;
    }

    @Override
    public void render(DrawRenderContext context, ImageDrawSpec spec) throws IOException {
        float width = context.value(spec.width);
        float height = context.value(spec.height);
        if (width <= 0f || height <= 0f) {
            return;
        }

        PnpGeometry.MmRect rect = context.geometry().areaRect(
                context.value(spec.x),
                context.value(spec.y),
                width,
                height,
                context.trimX(),
                context.trimTop());

        ResourcePath path = context.resolvePath(spec.image);
        ResourcePath mask = context.resolvePath(spec.mask);

        ImageDrawSupport.draw(context, path, mask,
                rect.x(), rect.top(), rect.width(), rect.height(),
                spec.fit, context.opacity(spec.opacity), spec.blend);
    }
}
