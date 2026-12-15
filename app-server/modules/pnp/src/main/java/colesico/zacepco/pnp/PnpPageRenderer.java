package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.CardSizeSpec;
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

    void renderGroup(List<CardJob> jobs) throws IOException {
        PageLayout layout = PageLayout.of(pageSize, pnp, jobs.get(0).layout().size);
        int capacity = layout.capacity();

        for (int start = 0; start < jobs.size(); start += capacity) {
            List<CardJob> chunk = jobs.subList(start, Math.min(start + capacity, jobs.size()));
            PageLayout.Grid grid = layout.grid(chunk.size());
            renderPage(chunk, true, grid, layout);
            renderPage(chunk, false, grid, layout);
        }
    }

    private void renderPage(List<CardJob> jobs,
                            boolean face,
                            PageLayout.Grid grid,
                            PageLayout layout) throws IOException {

        PDPage page = new PDPage(new PDRectangle(
                geometry.mmToPt(pageSize.width()), geometry.mmToPt(pageSize.height())));
        pdf.addPage(page);

        int columns = grid.columns();
        int rows = grid.rows();
        float footprintWidth = layout.footprintWidth();
        float footprintHeight = layout.footprintHeight();

        float gridWidth = columns * footprintWidth;
        float gridHeight = rows * footprintHeight;
        float originX = (pageSize.width() - gridWidth) / 2f;
        float originTop = (pageSize.height() - gridHeight) / 2f;

        try (PDPageContentStream cs = new PDPageContentStream(pdf, page)) {
            initPage(cs);

            for (int i = 0; i < jobs.size(); i++) {
                float cardX = originX + column(face, i, columns) * footprintWidth;
                float cardTop = originTop + (i / columns) * footprintHeight;
                drawCutLines(cs, cardX, cardTop, jobs.get(i).layout().size, layout.bleed());
            }

            for (int i = 0; i < jobs.size(); i++) {
                float cardX = originX + column(face, i, columns) * footprintWidth;
                float cardTop = originTop + (i / columns) * footprintHeight;

                CardJob job = jobs.get(i);
                PnpGeometry.AreaScale scale = geometry.areaScale(
                        job.layout().size, layout.dpi(), footprintWidth, footprintHeight);

                fillCardArea(cs, cardX, cardTop, footprintWidth, footprintHeight);

                if (face) {
                    cardRenderer.drawFace(cs, pageSize, job, cardX, cardTop,
                            footprintWidth, footprintHeight, scale);
                } else {
                    cardRenderer.drawBack(cs, pageSize, job, cardX, cardTop,
                            footprintWidth, footprintHeight, scale);
                }
            }
        }
    }

    private int column(boolean face, int index, int columns) {
        return face ? index % columns : columns - 1 - index % columns;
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
                              CardSizeSpec size,
                              float bleed) throws IOException {

        float trimX = cardX + bleed;
        float trimTop = cardTop + bleed;
        float trimRight = trimX + size.width;
        float trimBottom = trimTop + size.height;
        float overhang = bleed + CUT_MARK_OVERHANG_MM;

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
