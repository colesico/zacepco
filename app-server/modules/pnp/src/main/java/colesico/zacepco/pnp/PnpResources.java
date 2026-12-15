package colesico.zacepco.pnp;

import colesico.zacepco.script.pkg.ResourcePath;
import colesico.zacepco.script.pkg.ScriptPackage;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashSet;
import java.util.Set;

final class PnpResources {

    private final ScriptPackage scriptPackage;
    private final Set<ResourcePath> resources;

    PnpResources(ScriptPackage scriptPackage) {
        this.scriptPackage = scriptPackage;
        this.resources = new HashSet<>(scriptPackage.driver().listResources());
    }

    boolean contains(ResourcePath path) {
        return path != null && resources.contains(path);
    }

    byte[] read(ResourcePath path) {
        try (InputStream is = scriptPackage.resource(path).inputStream()) {
            return is.readAllBytes();
        } catch (IOException ioe) {
            throw new UncheckedIOException(ioe);
        }
    }

    PDImageXObject loadImage(PDDocument pdf, ResourcePath path) throws IOException {
        return PDImageXObject.createFromByteArray(pdf, read(path), path.asString());
    }
}
