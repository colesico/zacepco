package colesico.zacepco.pnp;

import colesico.zacepco.script.pkg.ResourcePath;
import colesico.zacepco.script.pkg.ScriptPackage;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

final class PnpResources {

    byte[] read(ScriptPackage scriptPackage, ResourcePath path) {
        try (InputStream is = scriptPackage.resource(path).inputStream()) {
            return is.readAllBytes();
        } catch (IOException ioe) {
            throw new UncheckedIOException(ioe);
        }
    }

    PDImageXObject loadImage(PDDocument pdf, ScriptPackage scriptPackage, ResourcePath path) throws IOException {
        return PDImageXObject.createFromByteArray(pdf, read(scriptPackage, path), path.asString());
    }
}
