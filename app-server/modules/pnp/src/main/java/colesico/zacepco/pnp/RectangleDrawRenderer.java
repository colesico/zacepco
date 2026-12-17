package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.RectangleDrawSpec;

import java.io.IOException;

final class RectangleDrawRenderer implements DrawRenderer<RectangleDrawSpec> {

    @Override
    public Class<RectangleDrawSpec> specType() {
        return RectangleDrawSpec.class;
    }

    @Override
    public void render(DrawRenderContext context, RectangleDrawSpec spec) throws IOException {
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

        float x = context.geometry().mmToPt(rect.x());
        float y = context.geometry().pageY(context.pageSize(), rect.top(), rect.height());
        float rectWidth = context.geometry().mmToPt(rect.width());
        float rectHeight = context.geometry().mmToPt(rect.height());
        float radius = context.geometry().mmToPt(Math.max(0f, context.value(spec.borderRadius)));

        boolean opacityApplied = DrawSupport.beginLayer(context.cs(), context.opacity(spec.opacity), spec.blend);

        if (spec.backgroundColor != null && !spec.backgroundColor.isBlank()) {
            int[] background = PnpColors.parse(spec.backgroundColor, PnpColors.WHITE);
            context.cs().setNonStrokingColor(background[0], background[1], background[2]);
            DrawSupport.roundedRectPath(context.cs(), x, y, rectWidth, rectHeight, radius);
            context.cs().fill();
        }

        float borderWidth = context.value(spec.borderWidth);
        if (borderWidth > 0f) {
            int[] border = PnpColors.parse(spec.borderColor, PnpColors.BLACK);
            context.cs().setStrokingColor(border[0], border[1], border[2]);
            context.cs().setLineWidth(context.geometry().mmToPt(borderWidth));
            DrawSupport.roundedRectPath(context.cs(), x, y, rectWidth, rectHeight, radius);
            context.cs().stroke();
        }

        if (opacityApplied) {
            context.cs().restoreGraphicsState();
        }
    }
}
