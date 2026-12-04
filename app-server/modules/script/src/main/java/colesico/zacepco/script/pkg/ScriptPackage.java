package colesico.zacepco.script.pkg;

import colesico.framework.ioc.message.IocMessage;
import colesico.framework.ioc.scope.Unscoped;
import colesico.zacepco.script.model.scriptdoc.TId;

import java.io.*;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resource package API
 */
@Unscoped
public class ScriptPackage implements Closeable {

    /**
     * Script document yaml file
     */
    public static final String SCRIPT_DOCUMENT = "script.yaml";

    /**
     * Answers document yaml file
     */
    public static final String ANSWERS_DOCUMENT = "answers.yaml";

    /**
     * Script poster
     */
    public static final String SCRIPT_IMAGE = "script.png";

    static final String ENTITY_IMAGE_SUFFIX = ".png";

    static final String ENTITY_TEMPLATE_IMAGE = "template.png";

    protected static final Pattern[] validResources = {
            Pattern.compile("^script\\.(yaml|png)$"),
            Pattern.compile("^answers\\.(yaml)$"),
            Pattern.compile("^(P/P|C/C|L/L|D/D)[A-Z0-9]{1,3}(\\.png)$"),
            Pattern.compile("^([PCLD])/card\\.png$"),
    };

    /**
     * This script package manager
     */
    final PackageDriver packageDriver;

    final YamlReader reader;

    final YamlWriter writer;

    public ScriptPackage(@IocMessage PackageDriver packageDriver,
                         YamlReader reader,
                         YamlWriter writer) {

        if (packageDriver == null) {
            throw new RuntimeException("Package driver is not specified");
        }
        this.packageDriver = packageDriver;
        this.reader = reader;
        this.writer = writer;
    }

    /**
     * Returns driver for this script package
     */
    public PackageDriver driver() {
        return packageDriver;
    }

    /**
     * Returns script document resource
     */
    public ScriptDocumnetResource scriptDocument() {
        return new ScriptDocumnetResource(
                ResourcePath.of(SCRIPT_DOCUMENT),
                packageDriver,
                reader,
                writer);
    }

    /**
     * Returns script document resource
     */
    public AnswersDocumnetResource answersDocument() {
        return new AnswersDocumnetResource(
                ResourcePath.of(ANSWERS_DOCUMENT),
                packageDriver,
                reader,
                writer);
    }

    /**
     * Returns script poster resource
     */
    public Resource scriptImage() {
        return new Resource(ResourcePath.of(SCRIPT_IMAGE), packageDriver);
    }

    public Resource entityImage(TId entityId) {
        return new Resource(ResourcePath.of(entityId.type().code + "/" + entityId + ENTITY_IMAGE_SUFFIX), packageDriver);
    }

    /**
     * Export package to zip file
     */
    public void exportTo(File scriptZip) {
        try (OutputStream os = Files.newOutputStream(scriptZip.toPath())) {
            packageDriver.exportPackage(os);
        } catch (IOException ioe) {
            throw new UncheckedIOException(ioe);
        }
    }

    public void exportTo(OutputStream os) {
        packageDriver.exportPackage(os);
    }

    public void importFrom(File scriptPackage) {
        try (InputStream is = Files.newInputStream(scriptPackage.toPath())) {
            packageDriver.importPackage(is, this::validate);
        } catch (IOException ioe) {
            throw new UncheckedIOException(ioe);
        }
    }

    public void importFrom(InputStream is) {
        packageDriver.importPackage(is, this::validate);
    }

    protected void validate(ResourcePath resourcePath) {
        for (Pattern pattern : validResources) {
            Matcher matcher = pattern.matcher(resourcePath.asString());
            if (matcher.matches()) {
                return;
            }
        }
        throw new RuntimeException("Invalid script package resource path: '" + resourcePath + "'");
    }

    @Override
    public void close() {
        try {
            packageDriver.close();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
