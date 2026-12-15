package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.TextAreaSpec;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import org.apache.pdfbox.pdmodel.graphics.state.RenderingMode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

final class TextRenderer {

    private final PDFont font;
    private final PnpGeometry geometry;

    TextRenderer(PDFont font, PnpGeometry geometry) {
        this.font = font;
        this.geometry = geometry;
    }

    void draw(PDPageContentStream cs,
              String text,
              TextAreaSpec area,
              String fontColor,
              PnpPageSize pageSize,
              PnpGeometry.MmRect rect) throws IOException {

        if (text == null || text.isBlank() || area.width <= 0f || area.height <= 0f || area.fontSize <= 0f) {
            return;
        }

        float areaWidth = geometry.mmToPt(rect.width());
        float areaHeight = geometry.mmToPt(rect.height());
        float lineHeight = area.fontSize * area.lineSpacing;
        int maxLines = Math.max(1, (int) (areaHeight / lineHeight));

        List<String> lines = wrap(area.fontSize, text, areaWidth, maxLines);

        float x = geometry.mmToPt(rect.x());
        float y = geometry.mmToPt(pageSize.height() - rect.top());

        drawBackground(cs, area, pageSize, rect);

        int[] color = PnpColors.parse(fontColor, PnpColors.BLACK);
        cs.setRenderingMode(area.bold ? RenderingMode.FILL_STROKE : RenderingMode.FILL);
        cs.setLineWidth(area.fontSize / 30f);
        cs.setNonStrokingColor(color[0], color[1], color[2]);
        cs.setStrokingColor(color[0], color[1], color[2]);

        for (String line : lines) {
            float lineWidth = stringWidth(area.fontSize, line);
            float lineX = switch (area.align) {
                case CENTER -> x + (areaWidth - lineWidth) / 2f;
                case RIGHT -> x + areaWidth - lineWidth;
                default -> x;
            };

            cs.beginText();
            cs.setFont(font, area.fontSize);
            cs.newLineAtOffset(lineX, y - area.fontSize);
            cs.showText(line);
            cs.endText();

            y -= lineHeight;
        }
    }

    private void drawBackground(PDPageContentStream cs,
                                TextAreaSpec area,
                                PnpPageSize pageSize,
                                PnpGeometry.MmRect rect) throws IOException {

        float opacity = Math.min(1f, Math.max(0f, area.backgroundOpacity));
        if (opacity <= 0f) {
            return;
        }

        int[] background = PnpColors.parse(area.background, PnpColors.WHITE);

        PDExtendedGraphicsState state = new PDExtendedGraphicsState();
        state.setNonStrokingAlphaConstant(opacity);

        cs.saveGraphicsState();
        cs.setGraphicsStateParameters(state);
        cs.setNonStrokingColor(background[0], background[1], background[2]);
        cs.addRect(
                geometry.mmToPt(rect.x()),
                geometry.pageY(pageSize, rect.top(), rect.height()),
                geometry.mmToPt(rect.width()),
                geometry.mmToPt(rect.height()));
        cs.fill();
        cs.restoreGraphicsState();
    }

    private List<String> wrap(float fontSize, String text, float maxWidth, int maxLines) throws IOException {
        List<String> result = new ArrayList<>();

        for (String paragraph : text.split("\\R")) {
            String trimmed = paragraph.trim();
            if (trimmed.isEmpty()) {
                if (!result.isEmpty()) {
                    result.add("");
                }
                continue;
            }

            StringBuilder line = new StringBuilder();
            for (String word : trimmed.split("\\s+")) {
                String candidate = line.isEmpty() ? word : line + " " + word;
                if (line.isEmpty() || stringWidth(fontSize, candidate) <= maxWidth) {
                    if (!line.isEmpty()) {
                        line.append(' ');
                    }
                    line.append(word);
                } else {
                    result.add(line.toString());
                    if (result.size() >= maxLines) {
                        return result;
                    }
                    line = new StringBuilder(word);
                }
            }
            if (!line.isEmpty()) {
                result.add(line.toString());
                if (result.size() >= maxLines) {
                    return result;
                }
            }
        }
        return result;
    }

    private float stringWidth(float fontSize, String text) throws IOException {
        return font.getStringWidth(text) / 1000f * fontSize;
    }
}
