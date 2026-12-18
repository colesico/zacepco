package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.TextAlign;
import colesico.zacepco.script.model.pnpdoc.TextDrawSpec;
import colesico.zacepco.script.model.pnpdoc.VerticalAlign;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.graphics.state.RenderingMode;
import org.apache.pdfbox.util.Matrix;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

final class TextDrawRenderer implements DrawRenderer<TextDrawSpec> {

    private static final float ITALIC_SHEAR = 0.22f;

    private final PDFont font;

    TextDrawRenderer(PDFont font) {
        this.font = font;
    }

    @Override
    public Class<TextDrawSpec> specType() {
        return TextDrawSpec.class;
    }

    @Override
    public void render(DrawRenderContext context, TextDrawSpec spec) throws IOException {
        float width = context.value(spec.width);
        float height = context.value(spec.height);
        if (width <= 0f || height <= 0f) {
            return;
        }

        String text = context.resolveText(spec.text);
        if (text.isBlank()) {
            return;
        }

        float fontSize = spec.font != null ? spec.font.size : 10f;
        if (fontSize <= 0f) {
            return;
        }

        PnpGeometry.MmRect rect = context.geometry().areaRect(
                context.value(spec.x),
                context.value(spec.y),
                width,
                height,
                context.trimX(),
                context.trimTop());

        float lineSpacing = spec.lineSpacing != null && spec.lineSpacing > 0f ? spec.lineSpacing : 1.2f;
        float areaWidth = context.geometry().mmToPt(rect.width());
        float areaHeight = context.geometry().mmToPt(rect.height());

        float ascent = fontSize * 0.8f;
        float descent = -fontSize * 0.2f;
        var descriptor = font.getFontDescriptor();
        if (descriptor != null) {
            if (descriptor.getAscent() > 0f) {
                ascent = descriptor.getAscent() / 1000f * fontSize;
            }
            if (descriptor.getDescent() < 0f) {
                descent = descriptor.getDescent() / 1000f * fontSize;
            }
        }

        float naturalHeight = ascent - descent;
        float lineHeight = naturalHeight * lineSpacing;
        int maxLines = Math.max(1, (int) ((areaHeight - naturalHeight) / lineHeight) + 1);

        List<String> lines = wrap(fontSize, text, areaWidth, maxLines);
        if (lines.isEmpty()) {
            return;
        }

        float textHeight = (lines.size() - 1) * lineHeight + naturalHeight;
        float topOffset = switch (spec.valign != null ? spec.valign : VerticalAlign.TOP) {
            case CENTER -> Math.max(0f, (areaHeight - textHeight) / 2f);
            case BOTTOM -> Math.max(0f, areaHeight - textHeight);
            default -> 0f;
        };

        float x = context.geometry().mmToPt(rect.x());
        float baseline = context.geometry().pageY(context.pageSize(), rect.top(), 0f) - topOffset - ascent;

        int[] color = PnpColors.parse(spec.font != null ? spec.font.color : null, PnpColors.BLACK);
        boolean bold = spec.font != null && spec.font.bold;
        boolean italic = spec.font != null && spec.font.italic;
        float opacity = context.opacity(spec.opacity);

        boolean stateApplied = DrawSupport.beginLayer(context.cs(), opacity, spec.blend);

        context.cs().setRenderingMode(bold ? RenderingMode.FILL_STROKE : RenderingMode.FILL);
        context.cs().setLineWidth(fontSize / 30f);
        context.cs().setNonStrokingColor(color[0], color[1], color[2]);
        context.cs().setStrokingColor(color[0], color[1], color[2]);

        for (String line : lines) {
            float lineWidth = stringWidth(fontSize, line);
            float lineX = switch (spec.align != null ? spec.align : TextAlign.LEFT) {
                case CENTER -> x + (areaWidth - lineWidth) / 2f;
                case RIGHT -> x + areaWidth - lineWidth;
                default -> x;
            };

            context.cs().beginText();
            context.cs().setFont(font, fontSize);
            context.cs().setTextMatrix(new Matrix(1f, 0f, italic ? ITALIC_SHEAR : 0f, 1f, lineX, baseline));
            context.cs().showText(line);
            context.cs().endText();

            baseline -= lineHeight;
        }

        if (stateApplied) {
            context.cs().restoreGraphicsState();
        }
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
