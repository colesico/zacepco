package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.AreaSpec;
import colesico.zacepco.script.model.pnpdoc.CardBackSpec;
import colesico.zacepco.script.model.pnpdoc.CardFaceSpec;
import colesico.zacepco.script.model.pnpdoc.TextAreaSpec;
import colesico.zacepco.script.model.scriptdoc.EntitySpec;
import colesico.zacepco.script.pkg.ResourcePath;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import java.io.IOException;

final class CardRenderer {

    private final PDDocument pdf;
    private final PnpGeometry geometry;
    private final PnpResources pnpResources;
    private final TextRenderer textRenderer;

    CardRenderer(PDDocument pdf,
                 PnpGeometry geometry,
                 PnpResources pnpResources,
                 TextRenderer textRenderer) {
        this.pdf = pdf;
        this.geometry = geometry;
        this.pnpResources = pnpResources;
        this.textRenderer = textRenderer;
    }

    void drawFace(PDPageContentStream cs,
                  PnpPageSize pageSize,
                  CardJob job,
                  float cardX,
                  float cardTop,
                  float footprintWidth,
                  float footprintHeight,
                  float bleed) throws IOException {

        CardFaceSpec face = job.layout().face;

        drawTemplate(cs, job.assets().front(), pageSize, cardX, cardTop, footprintWidth, footprintHeight);

        if (!job.token()) {
            drawEntityImage(cs, pageSize, cardX, cardTop, bleed, face.image, job.assets().image());

            if (job.hasText()) {
                drawText(cs, entityName(job.entity()), face.name, job.layout().fontColor, pageSize, cardX, cardTop, bleed);
                drawText(cs, job.entity().id.toString(), face.id, job.layout().fontColor, pageSize, cardX, cardTop, bleed);
                drawText(cs, job.entity().description, face.description, job.layout().fontColor, pageSize, cardX, cardTop, bleed);
            }
        }
    }

    void drawBack(PDPageContentStream cs,
                  PnpPageSize pageSize,
                  CardJob job,
                  float cardX,
                  float cardTop,
                  float footprintWidth,
                  float footprintHeight,
                  float bleed) throws IOException {

        CardBackSpec back = job.layout().back;

        drawTemplate(cs, job.assets().back(), pageSize, cardX, cardTop, footprintWidth, footprintHeight);

        if (job.hasText()) {
            drawText(cs, job.entity().id.toString(), back.id, job.layout().fontColor, pageSize, cardX, cardTop, bleed);
        }
    }

    private void drawText(PDPageContentStream cs,
                          String text,
                          TextAreaSpec area,
                          String fontColor,
                          PnpPageSize pageSize,
                          float cardX,
                          float cardTop,
                          float bleed) throws IOException {

        textRenderer.draw(cs, text, area, fontColor, pageSize,
                geometry.areaRect(area, cardX + bleed, cardTop + bleed));
    }

    private void drawTemplate(PDPageContentStream cs,
                              ResourcePath templatePath,
                              PnpPageSize pageSize,
                              float cardX,
                              float cardTop,
                              float footprintWidth,
                              float footprintHeight) throws IOException {

        if (templatePath == null || !pnpResources.contains(templatePath)) {
            return;
        }

        PDImageXObject image = pnpResources.loadImage(pdf, templatePath);
        cs.drawImage(image,
                geometry.mmToPt(cardX),
                geometry.pageY(pageSize, cardTop, footprintHeight),
                geometry.mmToPt(footprintWidth),
                geometry.mmToPt(footprintHeight));
    }

    private void drawEntityImage(PDPageContentStream cs,
                                 PnpPageSize pageSize,
                                 float cardX,
                                 float cardTop,
                                 float bleed,
                                 AreaSpec area,
                                 ResourcePath path) throws IOException {

        if (area.width <= 0f || area.height <= 0f) {
            return;
        }

        if (path == null || !pnpResources.contains(path)) {
            return;
        }

        PnpGeometry.MmRect rect = geometry.areaRect(area, cardX + bleed, cardTop + bleed);
        float areaWidth = geometry.mmToPt(rect.width());
        float areaHeight = geometry.mmToPt(rect.height());

        PDImageXObject image = pnpResources.loadImage(pdf, path);
        float imageScale = Math.min(areaWidth / image.getWidth(), areaHeight / image.getHeight());
        float imageWidth = image.getWidth() * imageScale;
        float imageHeight = image.getHeight() * imageScale;
        float x = geometry.mmToPt(rect.x()) + (areaWidth - imageWidth) / 2f;
        float y = geometry.pageY(pageSize, rect.top(), rect.height()) + (areaHeight - imageHeight) / 2f;

        cs.drawImage(image, x, y, imageWidth, imageHeight);
    }

    private String entityName(EntitySpec<?> entity) {
        return entity.name == null || entity.name.isBlank()
                ? entity.id.toString()
                : entity.name;
    }
}
