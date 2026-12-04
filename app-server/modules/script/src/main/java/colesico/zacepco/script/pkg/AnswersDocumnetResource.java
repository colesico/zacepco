package colesico.zacepco.script.pkg;

import colesico.zacepco.script.model.answersdoc.AnswersDocument;
import colesico.zacepco.script.model.scriptdoc.ScriptDocument;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;

/**
 * Represents script document resource (script.yaml)
 */
public class AnswersDocumnetResource extends Resource {

    private final YamlReader reader;
    private final YamlWriter writer;

    public AnswersDocumnetResource(ResourcePath path, PackageDriver packageDriver, YamlReader reader, YamlWriter writer) {
        super(path, packageDriver);
        this.reader = reader;
        this.writer = writer;
    }

    public AnswersDocument read() {
        try (InputStream is = inputStream()) {
            return reader.read(is, AnswersDocument.class);
        } catch (IOException ioe) {
            throw new UncheckedIOException(ioe);
        }
    }

    public void write(AnswersDocument answers) {
        try (OutputStream os = outputStream()) {
            writer.write(answers, os);
        } catch (IOException ioe) {
            throw new UncheckedIOException(ioe);
        }
    }
}
