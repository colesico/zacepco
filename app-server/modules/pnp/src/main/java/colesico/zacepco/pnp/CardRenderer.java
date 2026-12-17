package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.DrawSpec;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPageContentStream;

import java.io.IOException;
import java.util.List;

final class CardRenderer {

    private final PDDocument pdf;
    private final PnpGeometry geometry;
    private final PnpResources resources;
    private final DrawRendererRegistry renderers;

    CardRenderer(PDDocument pdf,
                 PnpGeometry geometry,
                 PnpResources resources,
                 DrawRendererRegistry renderers) {
        this.pdf = pdf;
        this.geometry = geometry;
        this.resources = resources;
        this.renderers = renderers;
    }

    void drawFace(PDPageContentStream cs,
                  PnpPageSize pageSize,
                  CardJob job,
                  float cardX,
                  float cardTop,
                  float footprintWidth,
                  float footprintHeight,
                  float bleed) throws IOException {

        drawOps(cs, job.layout().face, pageSize, job, cardX, cardTop,
                footprintWidth, footprintHeight, bleed);
    }

    void drawBack(PDPageContentStream cs,
                  PnpPageSize pageSize,
                  CardJob job,
                  float cardX,
                  float cardTop,
                  float footprintWidth,
                  float footprintHeight,
                  float bleed) throws IOException {

        drawOps(cs, job.layout().back, pageSize, job, cardX, cardTop,
                footprintWidth, footprintHeight, bleed);
    }

    private void drawOps(PDPageContentStream cs,
                         List<DrawSpec> ops,
                         PnpPageSize pageSize,
                         CardJob job,
                         float cardX,
                         float cardTop,
                         float footprintWidth,
                         float footprintHeight,
                         float bleed) throws IOException {

        if (ops == null || ops.isEmpty()) {
            return;
        }

        DrawRenderContext context = new DrawRenderContext(
                cs,
                pdf,
                pageSize,
                job,
                cardX,
                cardTop,
                footprintWidth,
                footprintHeight,
                cardX + bleed / 2f,
                cardTop + bleed / 2f,
                geometry,
                resources);

        for (DrawSpec op : ops) {
            renderers.render(op, context);
        }
    }
}
