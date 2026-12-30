package colesico.zacepco.script.pkg;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.function.Consumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Package driver that transfers package content as a ZIP archive.
 */
public abstract class ZipPackageDriver implements PackageDriver {

    protected static final int MAX_ZIP_ENTRIES = 1024;

    /**
     * Imports package content from a ZIP input stream.
     *
     * @param is            stream containing ZIP archive data
     * @param pathValidator resource path validator, may be {@code null}
     */
    @Override
    public void importPackage(InputStream is, Consumer<ResourcePath> pathValidator) {
        if (pathValidator == null) {
            pathValidator = resourcePath -> {
            };
        }
        try (ZipInputStream zis = new ZipInputStream(is)) {
            ZipEntry zipEntry;
            int entriesCount = 0;
            while ((zipEntry = zis.getNextEntry()) != null) {
                if (++entriesCount > MAX_ZIP_ENTRIES) {
                    throw new IOException("Too many zip entries. Max = " + MAX_ZIP_ENTRIES);
                }
                if (zipEntry.isDirectory()) {
                    continue;
                }
                ResourcePath resourcePath = ResourcePath.of(zipEntry.getName());
                pathValidator.accept(resourcePath);
                try (OutputStream os = resourceOutput(resourcePath)) {
                    zis.transferTo(os);
                }
                zis.closeEntry();
            }
            if (entriesCount < 2) {
                throw new RuntimeException("Invalid script package");
            }
        } catch (IOException ioe) {
            throw new UncheckedIOException(ioe);
        }
    }

    /**
     * Exports package content as a ZIP output stream.
     *
     * @param os stream to write ZIP archive data to
     */
    @Override
    public void exportPackage(OutputStream os) {
        try (ZipOutputStream zos = new ZipOutputStream(os)) {
            for (ResourcePath resourcePath : listResources()) {
                ZipEntry entry = new ZipEntry(resourcePath.asString());
                zos.putNextEntry(entry);
                try (InputStream is = resourceInput(resourcePath)) {
                    is.transferTo(zos);
                }
                zos.closeEntry();
            }
        } catch (IOException ioe) {
            throw new UncheckedIOException(ioe);
        }
    }
}
