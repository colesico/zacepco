package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.PnpDocument;
import colesico.zacepco.script.model.pnpdoc.PnpSpec;
import colesico.zacepco.script.model.scriptdoc.ScriptDocument;
import colesico.zacepco.script.pkg.ResourcePath;
import colesico.zacepco.script.pkg.ScriptPackage;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.font.PDFont;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Generates print and play PDF from script and pnp documents.
 * Card layout, sizes and content areas are defined by pnp.yaml.
 */
public final class PnpPdfGenerator {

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

            PnpGeometry geometry = new PnpGeometry();
            TextRenderer textRenderer = new TextRenderer(font, geometry);
            CardRenderer cardRenderer = new CardRenderer(pdf, scriptPackage, resources, geometry,
                    new PnpResources(), textRenderer);
            PnpPageRenderer pageRenderer = new PnpPageRenderer(pdf, options.pageSize(), pnp, geometry, cardRenderer);

            for (List<CardJob> jobs : new CardPlanner().plan(script, pnp, options.printRefs()).values()) {
                pageRenderer.renderGroup(jobs);
            }

            pdf.save(out);
        } catch (IOException ioe) {
            throw new UncheckedIOException(ioe);
        }
    }
}
