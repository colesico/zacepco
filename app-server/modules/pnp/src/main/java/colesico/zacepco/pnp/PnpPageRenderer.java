package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.CardLayoutSpec;
import colesico.zacepco.script.model.pnpdoc.PnpSpec;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;

import java.io.IOException;
import java.util.List;

final class PnpPageRenderer {

    private static final float CUT_MARK_OVERHANG_MM = 5f;

    private final PDDocument pdf;
    private final PnpPageSize pageSize;
    private final PnpSpec pnp;
    private final PnpGeometry geometry;
    private final CardRenderer cardRenderer;

    PnpPageRenderer(PDDocument pdf,
                    PnpPageSize pageSize,
                    PnpSpec pnp,
                    PnpGeometry geometry,
                    CardRenderer cardRenderer) {
        this.pdf = pdf;
        this.pageSize = pageSize;
        this.pnp = pnp;
        this.geometry = geometry;
        this.cardRenderer = cardRenderer;
    }

    void renderPlan(PagePlan plan) throws IOException {
        renderPage(plan.placements(), true);
        renderPage(plan.placements(), false);
    }

    private void renderPage(List<PagePlacement> placements, boolean face) throws IOException {
        PDPage page = new PDPage(new PDRectangle(
                geometry.mmToPt(pageSize.width()), geometry.mmToPt(pageSize.height())));
        pdf.addPage(page);

        float bleed = Math.max(0f, pnp.bleed);

        try (PDPageContentStream cs = new PDPageContentStream(pdf, page)) {
            initPage(cs);

            for (PagePlacement placement : placements) {
                drawCutLines(cs, cardX(placement, face), placement.top(), placement.job().layout(), bleed);
            }

            for (PagePlacement placement : placements) {
                float cardX = cardX(placement, face);
                float cardTop = placement.top();

                fillCardArea(cs, cardX, cardTop, placement.width(), placement.height());

                if (face) {
                    cardRenderer.drawFace(cs, pageSize, placement.job(), cardX, cardTop,
                            placement.width(), placement.height(), bleed);
                } else {
                    cardRenderer.drawBack(cs, pageSize, placement.job(), cardX, cardTop,
                            placement.width(), placement.height(), bleed);
                }
            }
        }
    }

    private float cardX(PagePlacement placement, boolean face) {
        return face ? placement.x() : pageSize.width() - placement.x() - placement.width();
    }

    private void initPage(PDPageContentStream cs) throws IOException {
        cs.setNonStrokingColor(255, 255, 255);
        cs.addRect(0f, 0f, geometry.mmToPt(pageSize.width()), geometry.mmToPt(pageSize.height()));
        cs.fill();
    }

    private void fillCardArea(PDPageContentStream cs,
                              float cardX,
                              float cardTop,
                              float footprintWidth,
                              float footprintHeight) throws IOException {

        cs.setNonStrokingColor(255, 255, 255);
        cs.addRect(
                geometry.mmToPt(cardX),
                geometry.pageY(pageSize, cardTop, footprintHeight),
                geometry.mmToPt(footprintWidth),
                geometry.mmToPt(footprintHeight));
        cs.fill();
    }

    private void drawCutLines(PDPageContentStream cs,
                              float cardX,
                              float cardTop,
                              CardLayoutSpec size,
                              float bleed) throws IOException {

        float trimX = cardX + bleed / 2f;
        float trimTop = cardTop + bleed / 2f;
        float trimRight = trimX + size.width;
        float trimBottom = trimTop + size.height;
        float overhang = bleed / 2f + CUT_MARK_OVERHANG_MM;

        cs.setStrokingColor(128, 128, 128);
        cs.setLineWidth(0.3f);
        cs.setLineDashPattern(new float[]{2f, 2f}, 0f);

        cs.moveTo(geometry.mmToPt(trimX - overhang), geometry.pageY(pageSize, trimTop, 0f));
        cs.lineTo(geometry.mmToPt(trimRight + overhang), geometry.pageY(pageSize, trimTop, 0f));

        cs.moveTo(geometry.mmToPt(trimX - overhang), geometry.pageY(pageSize, trimBottom, 0f));
        cs.lineTo(geometry.mmToPt(trimRight + overhang), geometry.pageY(pageSize, trimBottom, 0f));

        cs.moveTo(geometry.mmToPt(trimX), geometry.pageY(pageSize, trimTop - overhang, 0f));
        cs.lineTo(geometry.mmToPt(trimX), geometry.pageY(pageSize, trimBottom + overhang, 0f));

        cs.moveTo(geometry.mmToPt(trimRight), geometry.pageY(pageSize, trimTop - overhang, 0f));
        cs.lineTo(geometry.mmToPt(trimRight), geometry.pageY(pageSize, trimBottom + overhang, 0f));

        cs.stroke();
        cs.setLineDashPattern(new float[]{}, 0f);
    }
}
