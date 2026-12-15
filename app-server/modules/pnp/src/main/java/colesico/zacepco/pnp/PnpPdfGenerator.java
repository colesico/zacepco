package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.AreaSpec;
import colesico.zacepco.script.model.pnpdoc.CardBackSpec;
import colesico.zacepco.script.model.pnpdoc.CardFaceSpec;
import colesico.zacepco.script.model.pnpdoc.CardLayoutSpec;
import colesico.zacepco.script.model.pnpdoc.CardSizeSpec;
import colesico.zacepco.script.model.pnpdoc.PnpDocument;
import colesico.zacepco.script.model.pnpdoc.PnpSpec;
import colesico.zacepco.script.model.pnpdoc.TextAreaSpec;
import colesico.zacepco.script.model.scriptdoc.ClueSpec;
import colesico.zacepco.script.model.scriptdoc.DetectiveSpec;
import colesico.zacepco.script.model.scriptdoc.EntitySpec;
import colesico.zacepco.script.model.scriptdoc.LocationSpec;
import colesico.zacepco.script.model.scriptdoc.PersonageSpec;
import colesico.zacepco.script.model.scriptdoc.ScriptDocument;
import colesico.zacepco.script.model.scriptdoc.TId;
import colesico.zacepco.script.model.scriptdoc.WaySpec;
import colesico.zacepco.script.pkg.ResourcePath;
import colesico.zacepco.script.pkg.ScriptPackage;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import org.apache.pdfbox.pdmodel.graphics.state.RenderingMode;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Generates print and play PDF from script and pnp documents.
 * Card layout, sizes and content areas are defined by pnp.yaml.
 */
public final class PnpPdfGenerator {

    private static final float MM_TO_PT = 72f / 25.4f;

    private static final float CUT_MARK_OVERHANG_MM = 5f;

    private static final int[] BLACK = {0, 0, 0};

    private static final int[] WHITE = {255, 255, 255};

    /**
     * Generate pnp.pdf with default print options.
     */
    public void generate(ScriptPackage scriptPackage, OutputStream out) {
        generate(scriptPackage, PnpPrintOptions.DEFAULT, out);
    }

    /**
     * Generate pnp.pdf with the specified print options.
     */
    public void generate(ScriptPackage scriptPackage, PnpPrintOptions options, OutputStream out) {
        ScriptDocument script = scriptPackage.scriptDocument().read();
        PnpDocument pnpDocument = scriptPackage.pnpDocument().read();
        PnpSpec pnp = pnpDocument.pnp;
        Set<ResourcePath> resources = new HashSet<>(scriptPackage.driver().listResources());

        try (PDDocument pdf = new PDDocument()) {
            PDFont font = FontResolver.load(pdf, scriptPackage, pnp);

            for (List<CardJob> jobs : groupCards(script, pnp, options.printRefs()).values()) {
                renderGroup(pdf, font, scriptPackage, resources, pnp, options.pageSize(), jobs);
            }

            pdf.save(out);
        } catch (IOException ioe) {
            throw new UncheckedIOException(ioe);
        }
    }

    private Map<SizeKey, List<CardJob>> groupCards(ScriptDocument script, PnpSpec pnp, boolean printRefs) {
        Map<SizeKey, List<CardJob>> groups = new LinkedHashMap<>();
        addCards(groups, script.investigation.detectives.values(), pnp.detectives, printRefs);
        addCards(groups, script.crime.personages.values(), pnp.personages, printRefs);
        addCards(groups, script.crime.clues.values(), pnp.clues, printRefs);
        addCards(groups, script.crime.scene.locations.values(), pnp.locations, printRefs);
        addCards(groups, script.crime.scene.ways.values(), pnp.ways, printRefs);
        return groups;
    }

    private void addCards(Map<SizeKey, List<CardJob>> groups,
                          Collection<? extends EntitySpec<?>> entities,
                          CardLayoutSpec layout,
                          boolean printRefs) {
        SizeKey key = new SizeKey(layout.size.width, layout.size.height);
        for (EntitySpec<?> entity : entities) {
            if (!printRefs && entity.ref != null && !entity.ref.isBlank()) {
                continue;
            }
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(new CardJob(layout, entity));
        }
    }

    private void renderGroup(PDDocument pdf,
                             PDFont font,
                             ScriptPackage scriptPackage,
                             Set<ResourcePath> resources,
                             PnpSpec pnp,
                             PnpPageSize pageSize,
                             List<CardJob> jobs) throws IOException {

        CardSizeSpec size = jobs.get(0).layout().size;
        float bleed = Math.max(0f, pnp.bleed);
        float footprintWidth = Math.max(1f, size.width) + 2f * bleed;
        float footprintHeight = Math.max(1f, size.height) + 2f * bleed;
        float margin = Math.max(0f, pnp.pageMargin);
        int dpi = Math.max(1, pnp.dpi);

        int maxColumns = Math.max(1, (int) Math.floor((pageSize.width() - 2f * margin) / footprintWidth));
        int maxRows = Math.max(1, (int) Math.floor((pageSize.height() - 2f * margin) / footprintHeight));
        int capacity = maxColumns * maxRows;

        for (int start = 0; start < jobs.size(); start += capacity) {
            List<CardJob> chunk = jobs.subList(start, Math.min(start + capacity, jobs.size()));
            Grid grid = chooseGrid(chunk.size(), maxColumns, maxRows, footprintWidth, footprintHeight, pageSize);
            renderPage(pdf, font, scriptPackage, resources, pageSize, chunk, true,
                    grid.columns(), grid.rows(), footprintWidth, footprintHeight, bleed, dpi);
            renderPage(pdf, font, scriptPackage, resources, pageSize, chunk, false,
                    grid.columns(), grid.rows(), footprintWidth, footprintHeight, bleed, dpi);
        }
    }

    private Grid chooseGrid(int count,
                            int maxColumns,
                            int maxRows,
                            float footprintWidth,
                            float footprintHeight,
                            PnpPageSize pageSize) {

        double pageAspect = (double) pageSize.width() / pageSize.height();
        Grid best = new Grid(1, 1);
        double bestScore = Double.MAX_VALUE;

        for (int columns = 1; columns <= maxColumns; columns++) {
            int rows = (int) Math.ceil((double) count / columns);
            if (rows > maxRows) {
                continue;
            }
            double blockAspect = (double) columns * footprintWidth / (rows * footprintHeight);
            double score = Math.abs(Math.log(blockAspect / pageAspect));
            if (score < bestScore) {
                bestScore = score;
                best = new Grid(columns, rows);
            }
        }

        return best;
    }

    private void renderPage(PDDocument pdf,
                            PDFont font,
                            ScriptPackage scriptPackage,
                            Set<ResourcePath> resources,
                            PnpPageSize pageSize,
                            List<CardJob> jobs,
                            boolean face,
                            int columns,
                            int rows,
                            float footprintWidth,
                            float footprintHeight,
                            float bleed,
                            int dpi) throws IOException {

        PDPage page = new PDPage(new PDRectangle(mmToPt(pageSize.width()), mmToPt(pageSize.height())));
        pdf.addPage(page);

        float gridWidth = columns * footprintWidth;
        float gridHeight = rows * footprintHeight;
        float originX = (pageSize.width() - gridWidth) / 2f;
        float originTop = (pageSize.height() - gridHeight) / 2f;

        try (PDPageContentStream cs = new PDPageContentStream(pdf, page)) {
            initPage(cs, pageSize);

            for (int i = 0; i < jobs.size(); i++) {
                int column = face ? i % columns : columns - 1 - i % columns;
                int row = i / columns;
                float cardX = originX + column * footprintWidth;
                float cardTop = originTop + row * footprintHeight;
                drawCutLines(cs, pageSize, cardX, cardTop, jobs.get(i).layout().size, bleed);
            }

            for (int i = 0; i < jobs.size(); i++) {
                int column = face ? i % columns : columns - 1 - i % columns;
                int row = i / columns;
                float cardX = originX + column * footprintWidth;
                float cardTop = originTop + row * footprintHeight;

                CardJob job = jobs.get(i);
                AreaScale scale = areaScale(job.layout().size, dpi, footprintWidth, footprintHeight);

                fillCardArea(cs, pageSize, cardX, cardTop, footprintWidth, footprintHeight);

                if (face) {
                    drawFace(cs, pdf, font, scriptPackage, resources, pageSize, job,
                            cardX, cardTop, footprintWidth, footprintHeight, scale);
                } else {
                    drawBack(cs, pdf, font, scriptPackage, resources, pageSize, job,
                            cardX, cardTop, footprintWidth, footprintHeight, scale);
                }
            }
        }
    }

    private void fillCardArea(PDPageContentStream cs,
                              PnpPageSize pageSize,
                              float cardX,
                              float cardTop,
                              float footprintWidth,
                              float footprintHeight) throws IOException {
        cs.setNonStrokingColor(255, 255, 255);
        cs.addRect(
                mmToPt(cardX),
                pageY(pageSize, cardTop, footprintHeight),
                mmToPt(footprintWidth),
                mmToPt(footprintHeight));
        cs.fill();
    }

    private void drawFace(PDPageContentStream cs,
                          PDDocument pdf,
                          PDFont font,
                          ScriptPackage scriptPackage,
                          Set<ResourcePath> resources,
                          PnpPageSize pageSize,
                          CardJob job,
                          float cardX,
                          float cardTop,
                          float footprintWidth,
                          float footprintHeight,
                          AreaScale scale) throws IOException {

        CardFaceSpec face = job.layout().face;

        drawTemplate(cs, pdf, scriptPackage, resources, scriptPackage.cardFront(job.type()).path(),
                pageSize, cardX, cardTop, footprintWidth, footprintHeight);

        drawEntityImage(cs, pdf, scriptPackage, resources, pageSize, cardX, cardTop, scale,
                face.image, job.entity());

        drawText(cs, font, entityName(job.entity()), face.name, job.layout().fontColor, pageSize, cardX, cardTop, scale);
        drawText(cs, font, job.entity().id.toString(), face.id, job.layout().fontColor, pageSize, cardX, cardTop, scale);
        drawText(cs, font, job.entity().description, face.description, job.layout().fontColor, pageSize, cardX, cardTop, scale);
    }

    private void drawBack(PDPageContentStream cs,
                          PDDocument pdf,
                          PDFont font,
                          ScriptPackage scriptPackage,
                          Set<ResourcePath> resources,
                          PnpPageSize pageSize,
                          CardJob job,
                          float cardX,
                          float cardTop,
                          float footprintWidth,
                          float footprintHeight,
                          AreaScale scale) throws IOException {

        CardBackSpec back = job.layout().back;

        drawTemplate(cs, pdf, scriptPackage, resources, scriptPackage.cardBack(job.type()).path(),
                pageSize, cardX, cardTop, footprintWidth, footprintHeight);

        drawText(cs, font, job.entity().id.toString(), back.id, job.layout().fontColor, pageSize, cardX, cardTop, scale);
    }

    private void initPage(PDPageContentStream cs, PnpPageSize pageSize) throws IOException {
        cs.setNonStrokingColor(255, 255, 255);
        cs.addRect(0f, 0f, mmToPt(pageSize.width()), mmToPt(pageSize.height()));
        cs.fill();
    }

    private void drawTemplate(PDPageContentStream cs,
                              PDDocument pdf,
                              ScriptPackage scriptPackage,
                              Set<ResourcePath> resources,
                              ResourcePath templatePath,
                              PnpPageSize pageSize,
                              float cardX,
                              float cardTop,
                              float footprintWidth,
                              float footprintHeight) throws IOException {

        if (templatePath == null || !resources.contains(templatePath)) {
            return;
        }

        byte[] bytes = readResource(scriptPackage, templatePath);
        PDImageXObject image = PDImageXObject.createFromByteArray(pdf, bytes, templatePath.asString());
        cs.drawImage(image,
                mmToPt(cardX),
                pageY(pageSize, cardTop, footprintHeight),
                mmToPt(footprintWidth),
                mmToPt(footprintHeight));
    }

    private void drawEntityImage(PDPageContentStream cs,
                                 PDDocument pdf,
                                 ScriptPackage scriptPackage,
                                 Set<ResourcePath> resources,
                                 PnpPageSize pageSize,
                                 float cardX,
                                 float cardTop,
                                 AreaScale scale,
                                 AreaSpec area,
                                 EntitySpec<?> entity) throws IOException {

        if (area.width <= 0f || area.height <= 0f) {
            return;
        }

        ResourcePath path = entityImagePath(entity);
        if (!resources.contains(path)) {
            return;
        }

        MmRect rect = areaRect(area, cardX, cardTop, scale);
        float areaWidth = mmToPt(rect.width);
        float areaHeight = mmToPt(rect.height);

        PDImageXObject image = PDImageXObject.createFromByteArray(pdf, readResource(scriptPackage, path), path.asString());
        float imageScale = Math.min(areaWidth / image.getWidth(), areaHeight / image.getHeight());
        float imageWidth = image.getWidth() * imageScale;
        float imageHeight = image.getHeight() * imageScale;
        float x = mmToPt(rect.x) + (areaWidth - imageWidth) / 2f;
        float y = pageY(pageSize, rect.top, rect.height) + (areaHeight - imageHeight) / 2f;

        cs.drawImage(image, x, y, imageWidth, imageHeight);
    }

    private void drawText(PDPageContentStream cs,
                          PDFont font,
                          String text,
                          TextAreaSpec area,
                          String fontColor,
                          PnpPageSize pageSize,
                          float cardX,
                          float cardTop,
                          AreaScale scale) throws IOException {

        if (text == null || text.isBlank() || area.width <= 0f || area.height <= 0f || area.fontSize <= 0f) {
            return;
        }

        MmRect rect = areaRect(area, cardX, cardTop, scale);
        float areaWidth = mmToPt(rect.width);
        float areaHeight = mmToPt(rect.height);
        float lineHeight = area.fontSize * area.lineSpacing;
        int maxLines = Math.max(1, (int) (areaHeight / lineHeight));

        List<String> lines = wrap(font, area.fontSize, text, areaWidth, maxLines);

        float x = mmToPt(rect.x);
        float y = mmToPt(pageSize.height() - rect.top);

        drawTextBackground(cs, area, pageSize, rect);

        int[] color = parseColor(fontColor, BLACK);
        cs.setRenderingMode(area.bold ? RenderingMode.FILL_STROKE : RenderingMode.FILL);
        cs.setLineWidth(area.fontSize / 30f);
        cs.setNonStrokingColor(color[0], color[1], color[2]);
        cs.setStrokingColor(color[0], color[1], color[2]);

        for (String line : lines) {
            float lineWidth = stringWidth(font, area.fontSize, line);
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

    private void drawTextBackground(PDPageContentStream cs,
                                    TextAreaSpec area,
                                    PnpPageSize pageSize,
                                    MmRect rect) throws IOException {

        float opacity = Math.min(1f, Math.max(0f, area.backgroundOpacity));
        if (opacity <= 0f) {
            return;
        }

        int[] background = parseColor(area.background, WHITE);

        PDExtendedGraphicsState state = new PDExtendedGraphicsState();
        state.setNonStrokingAlphaConstant(opacity);

        cs.saveGraphicsState();
        cs.setGraphicsStateParameters(state);
        cs.setNonStrokingColor(background[0], background[1], background[2]);
        cs.addRect(
                mmToPt(rect.x),
                pageY(pageSize, rect.top, rect.height),
                mmToPt(rect.width),
                mmToPt(rect.height));
        cs.fill();
        cs.restoreGraphicsState();
    }

    private int[] parseColor(String value, int[] fallback) {
        if (value == null) {
            return fallback;
        }

        String hex = value.trim();
        if (hex.startsWith("#")) {
            hex = hex.substring(1);
        } else if (hex.startsWith("0x") || hex.startsWith("0X")) {
            hex = hex.substring(2);
        }

        if (hex.length() == 3) {
            hex = "" + hex.charAt(0) + hex.charAt(0)
                    + hex.charAt(1) + hex.charAt(1)
                    + hex.charAt(2) + hex.charAt(2);
        }

        if (hex.length() != 6) {
            return fallback;
        }

        try {
            return new int[]{
                    Integer.parseInt(hex.substring(0, 2), 16),
                    Integer.parseInt(hex.substring(2, 4), 16),
                    Integer.parseInt(hex.substring(4, 6), 16)
            };
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private void drawCutLines(PDPageContentStream cs,
                              PnpPageSize pageSize,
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

        cs.moveTo(mmToPt(trimX - overhang), pageY(pageSize, trimTop, 0f));
        cs.lineTo(mmToPt(trimRight + overhang), pageY(pageSize, trimTop, 0f));

        cs.moveTo(mmToPt(trimX - overhang), pageY(pageSize, trimBottom, 0f));
        cs.lineTo(mmToPt(trimRight + overhang), pageY(pageSize, trimBottom, 0f));

        cs.moveTo(mmToPt(trimX), pageY(pageSize, trimTop - overhang, 0f));
        cs.lineTo(mmToPt(trimX), pageY(pageSize, trimBottom + overhang, 0f));

        cs.moveTo(mmToPt(trimRight), pageY(pageSize, trimTop - overhang, 0f));
        cs.lineTo(mmToPt(trimRight), pageY(pageSize, trimBottom + overhang, 0f));

        cs.stroke();
        cs.setLineDashPattern(new float[]{}, 0f);
    }

    private List<String> wrap(PDFont font, float fontSize, String text, float maxWidth, int maxLines) throws IOException {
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
                if (line.isEmpty() || stringWidth(font, fontSize, candidate) <= maxWidth) {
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

    private float stringWidth(PDFont font, float fontSize, String text) throws IOException {
        return font.getStringWidth(text) / 1000f * fontSize;
    }

    private byte[] readResource(ScriptPackage scriptPackage, ResourcePath path) {
        try (InputStream is = scriptPackage.resource(path).inputStream()) {
            return is.readAllBytes();
        } catch (IOException ioe) {
            throw new UncheckedIOException(ioe);
        }
    }

    private ResourcePath entityImagePath(EntitySpec<?> entity) {
        TId imageId = entity.asset != null ? entity.asset : entity.id;
        return ResourcePath.of(imageId.type().code + "/" + imageId + ".png");
    }

    private String entityName(EntitySpec<?> entity) {
        return entity.name == null || entity.name.isBlank()
                ? entity.id.toString()
                : entity.name;
    }

    private AreaScale areaScale(CardSizeSpec size, int dpi, float footprintWidth, float footprintHeight) {
        float widthPx = Math.max(1f, Math.round(size.width * dpi / 25.4f));
        float heightPx = Math.max(1f, Math.round(size.height * dpi / 25.4f));
        return new AreaScale(footprintWidth / widthPx, footprintHeight / heightPx);
    }

    private MmRect areaRect(AreaSpec area, float cardX, float cardTop, AreaScale scale) {
        return new MmRect(
                cardX + area.x * scale.x,
                cardTop + area.y * scale.y,
                area.width * scale.x,
                area.height * scale.y);
    }

    private float mmToPt(float mm) {
        return mm * MM_TO_PT;
    }

    private float pageY(PnpPageSize pageSize, float top, float height) {
        return mmToPt(pageSize.height() - top - height);
    }

    private record SizeKey(float width, float height) {
    }

    private record Grid(int columns, int rows) {
    }

    private record CardJob(CardLayoutSpec layout, EntitySpec<?> entity) {
        TId.Type type() {
            return entity.id.type();
        }
    }

    private record AreaScale(float x, float y) {
    }

    private record MmRect(float x, float top, float width, float height) {
    }
}
