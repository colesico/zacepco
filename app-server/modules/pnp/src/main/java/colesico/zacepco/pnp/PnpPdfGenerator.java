package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.AreaSpec;
import colesico.zacepco.script.model.pnpdoc.CardLayoutSpec;
import colesico.zacepco.script.model.pnpdoc.CardSizeSpec;
import colesico.zacepco.script.model.pnpdoc.PnpDocument;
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
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.graphics.state.RenderingMode;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Generates print and play PDF from script and pnp documents.
 * Card layout, sizes and content areas are defined by pnp.yaml.
 */
public final class PnpPdfGenerator {

    private static final float MM_TO_PT = 72f / 25.4f;

    private static final String REGULAR_FONT_RESOURCE = "/org/apache/pdfbox/resources/ttf/LiberationSans-Regular.ttf";

    /**
     * Generate pnp.pdf using documents and resources of the given script package.
     */
    public void generate(ScriptPackage scriptPackage, OutputStream out) {
        ScriptDocument script = scriptPackage.scriptDocument().read();
        PnpDocument pnp = scriptPackage.pnpDocument().read();
        Set<ResourcePath> resources = new HashSet<>(scriptPackage.driver().listResources());

        try (PDDocument pdf = new PDDocument()) {
            FontSet fonts = new FontSet(pdf);

            for (DetectiveSpec detective : script.investigation.detectives.values()) {
                addCard(pdf, fonts, scriptPackage, resources, pnp.cards.detectives, detective);
            }

            for (PersonageSpec personage : script.crime.personages.values()) {
                addCard(pdf, fonts, scriptPackage, resources, pnp.cards.personages, personage);
            }

            for (ClueSpec clue : script.crime.clues.values()) {
                addCard(pdf, fonts, scriptPackage, resources, pnp.cards.clues, clue);
            }

            for (LocationSpec location : script.crime.scene.locations.values()) {
                addCard(pdf, fonts, scriptPackage, resources, pnp.cards.locations, location);
            }

            for (WaySpec way : script.crime.scene.ways.values()) {
                addCard(pdf, fonts, scriptPackage, resources, pnp.cards.ways, way);
            }

            pdf.save(out);
        } catch (IOException ioe) {
            throw new UncheckedIOException(ioe);
        }
    }

    private void addCard(PDDocument pdf,
                         FontSet fonts,
                         ScriptPackage scriptPackage,
                         Set<ResourcePath> resources,
                         CardLayoutSpec layout,
                         EntitySpec<?> entity) throws IOException {

        addFace(pdf, fonts, scriptPackage, resources, layout, entity);
        addBack(pdf, fonts, scriptPackage, resources, layout, entity);
    }

    private void addFace(PDDocument pdf,
                         FontSet fonts,
                         ScriptPackage scriptPackage,
                         Set<ResourcePath> resources,
                         CardLayoutSpec layout,
                         EntitySpec<?> entity) throws IOException {

        CardSizeSpec size = layout.size;
        PDPage page = new PDPage(new PDRectangle(widthPt(size), heightPt(size)));
        pdf.addPage(page);

        try (PDPageContentStream cs = new PDPageContentStream(pdf, page)) {
            drawTemplate(cs, pdf, scriptPackage, resources, layout.front, size);
            drawEntityImage(cs, pdf, scriptPackage, resources, layout.face.image, size, entity);
            drawText(cs, fonts, entityName(entity), layout.face.name, size);
            drawText(cs, fonts, entity.id.toString(), layout.face.id, size);
            drawText(cs, fonts, entity.description, layout.face.description, size);
        }
    }

    private void addBack(PDDocument pdf,
                         FontSet fonts,
                         ScriptPackage scriptPackage,
                         Set<ResourcePath> resources,
                         CardLayoutSpec layout,
                         EntitySpec<?> entity) throws IOException {

        CardSizeSpec size = layout.size;
        PDPage page = new PDPage(new PDRectangle(widthPt(size), heightPt(size)));
        pdf.addPage(page);

        try (PDPageContentStream cs = new PDPageContentStream(pdf, page)) {
            drawTemplate(cs, pdf, scriptPackage, resources, layout.back, size);
            drawText(cs, fonts, entity.id.toString(), layout.reverse.id, size);
        }
    }

    private void drawTemplate(PDPageContentStream cs,
                              PDDocument pdf,
                              ScriptPackage scriptPackage,
                              Set<ResourcePath> resources,
                              String templatePath,
                              CardSizeSpec size) throws IOException {

        initPage(cs, size);

        if (templatePath == null || templatePath.isBlank()) {
            return;
        }
        ResourcePath path = ResourcePath.of(templatePath);
        if (!resources.contains(path)) {
            return;
        }
        byte[] bytes = readResource(scriptPackage, path);
        PDImageXObject image = PDImageXObject.createFromByteArray(pdf, bytes, templatePath);
        cs.drawImage(image, 0f, 0f, widthPt(size), heightPt(size));
    }

    private void initPage(PDPageContentStream cs, CardSizeSpec size) throws IOException {
        cs.addRect(0f, 0f, widthPt(size), heightPt(size));
        cs.setNonStrokingColor(255, 255, 255);
        cs.fill();
    }

    private void drawEntityImage(PDPageContentStream cs,
                                 PDDocument pdf,
                                 ScriptPackage scriptPackage,
                                 Set<ResourcePath> resources,
                                 AreaSpec area,
                                 CardSizeSpec size,
                                 EntitySpec<?> entity) throws IOException {

        if (area.width <= 0f || area.height <= 0f) {
            return;
        }
        ResourcePath path = entityImagePath(entity);
        if (!resources.contains(path)) {
            return;
        }

        byte[] bytes = readResource(scriptPackage, path);
        PDImageXObject image = PDImageXObject.createFromByteArray(pdf, bytes, path.asString());

        float areaWidth = xPt(size, area.width);
        float areaHeight = yPt(size, area.height);
        float scale = Math.min(areaWidth / image.getWidth(), areaHeight / image.getHeight());
        float imageWidth = image.getWidth() * scale;
        float imageHeight = image.getHeight() * scale;
        float x = xPt(size, area.x) + (areaWidth - imageWidth) / 2f;
        float y = yPt(size, area.y, area.height) + (areaHeight - imageHeight) / 2f;

        cs.drawImage(image, x, y, imageWidth, imageHeight);
    }

    private void drawText(PDPageContentStream cs,
                          FontSet fonts,
                          String text,
                          TextAreaSpec area,
                          CardSizeSpec size) throws IOException {

        if (text == null || text.isBlank() || area.width <= 0f || area.height <= 0f || area.fontSize <= 0f) {
            return;
        }

        PDFont font = fonts.get(area.bold);
        float areaWidth = xPt(size, area.width);
        float areaHeight = yPt(size, area.height);
        float lineHeight = area.fontSize * area.lineSpacing;
        int maxLines = Math.max(1, (int) (areaHeight / lineHeight));

        List<String> lines = wrap(font, area.fontSize, text, areaWidth, maxLines);

        float x = xPt(size, area.x);
        float y = heightPt(size) - yPt(size, area.y);

        cs.setRenderingMode(area.bold ? RenderingMode.FILL_STROKE : RenderingMode.FILL);
        cs.setLineWidth(area.fontSize / 30f);
        cs.setNonStrokingColor(0, 0, 0);
        cs.setStrokingColor(0, 0, 0);

        for (String line : lines) {
            float lineWidth = font.getStringWidth(line) / 1000f * area.fontSize;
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

    private float widthPt(CardSizeSpec size) {
        return size.widthMm * MM_TO_PT;
    }

    private float heightPt(CardSizeSpec size) {
        return size.heightMm * MM_TO_PT;
    }

    private float xPt(CardSizeSpec size, float px) {
        return px * widthPt(size) / size.widthPx;
    }

    private float yPt(CardSizeSpec size, float px) {
        return px * heightPt(size) / size.heightPx;
    }

    private float yPt(CardSizeSpec size, float py, float heightPx) {
        return heightPt(size) - (py + heightPx) * heightPt(size) / size.heightPx;
    }

    private static final class FontSet {

        private final PDFont regular;
        private final PDFont bold;

        private FontSet(PDDocument pdf) {
            PDFont font = loadRegular(pdf);
            this.regular = font;
            this.bold = font;
        }

        private PDFont get(boolean bold) {
            return bold ? this.bold : this.regular;
        }

        private static PDFont loadRegular(PDDocument pdf) {
            try (InputStream is = PnpPdfGenerator.class.getResourceAsStream(REGULAR_FONT_RESOURCE)) {
                if (is != null) {
                    return PDType0Font.load(pdf, is, true);
                }
            } catch (IOException ignored) {
            }
            return PDType1Font.HELVETICA;
        }
    }
}
