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
     * Print and play document yaml file
     */
    public static final String PNP_DOCUMENT = "pnp.yaml";

    /**
     * Script poster
     */
    public static final String SCRIPT_IMAGE = "script.png";

    /**
     * Entity images directory
     */
    public static final String ENTITY_DIR = "entity";

    /**
     * Print and play assets directory
     */
    public static final String PNP_DIR = "pnp";

    static final String ENTITY_IMAGE_SUFFIX = ".png";

    static final String CARD_FRONT_SUFFIX = "-FRONT.png";

    static final String CARD_BACK_SUFFIX = "-BACK.png";

    static final String FONT = PNP_DIR + "/font.ttf";

    protected static final Pattern[] validResources = {
            Pattern.compile("^script\\.(yaml|png)$"),
            Pattern.compile("^answers\\.(yaml)$"),
            Pattern.compile("^pnp\\.(yaml)$"),
            Pattern.compile("^entity/[PCLDW][A-Z0-9]{1,3}\\.png$"),
            Pattern.compile("^pnp/[A-Z0-9]{1,8}-(FRONT|BACK)\\.png$"),
            Pattern.compile("^pnp/font\\.ttf$"),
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
     * Returns print and play document resource
     */
    public PnpDocumentResource pnpDocument() {
        return new PnpDocumentResource(
                ResourcePath.of(PNP_DOCUMENT),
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
        return new Resource(ResourcePath.of(ENTITY_DIR + "/" + entityId + ENTITY_IMAGE_SUFFIX), packageDriver);
    }

    public Resource cardFront(TId.Type type) {
        return new Resource(ResourcePath.of(PNP_DIR + "/" + type.code + CARD_FRONT_SUFFIX), packageDriver);
    }

    public Resource cardBack(TId.Type type) {
        return new Resource(ResourcePath.of(PNP_DIR + "/" + type.code + CARD_BACK_SUFFIX), packageDriver);
    }

    public Resource tokenFront(TokenKind token) {
        return new Resource(ResourcePath.of(PNP_DIR + "/" + token.code() + CARD_FRONT_SUFFIX), packageDriver);
    }

    public Resource tokenBack(TokenKind token) {
        return new Resource(ResourcePath.of(PNP_DIR + "/" + token.code() + CARD_BACK_SUFFIX), packageDriver);
    }

    /**
     * Returns font resource
     */
    public Resource font() {
        return new Resource(ResourcePath.of(FONT), packageDriver);
    }

    public Resource resource(ResourcePath path) {
        return new Resource(path, packageDriver);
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
