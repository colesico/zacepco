package colesico.zacepco.script.pkg;

import colesico.zacepco.script.model.pnpdoc.PnpDocument;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;

/**
 * Represents print and play document resource (pnp.yaml)
 */
public class PnpDocumentResource extends Resource {

    private final YamlReader reader;
    private final YamlWriter writer;

    public PnpDocumentResource(ResourcePath path, PackageDriver packageDriver, YamlReader reader, YamlWriter writer) {
        super(path, packageDriver);
        this.reader = reader;
        this.writer = writer;
    }

    public PnpDocument read() {
        try (InputStream is = inputStream()) {
            return reader.read(is, PnpDocument.class);
        } catch (IOException ioe) {
            throw new UncheckedIOException(ioe);
        }
    }

    public void write(PnpDocument pnp) {
        try (OutputStream os = outputStream()) {
            writer.write(pnp, os);
        } catch (IOException ioe) {
            throw new UncheckedIOException(ioe);
        }
    }
}
