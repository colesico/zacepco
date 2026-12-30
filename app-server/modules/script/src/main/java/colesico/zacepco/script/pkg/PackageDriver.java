package colesico.zacepco.script.pkg;

import java.io.Closeable;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Collection;
import java.util.function.Consumer;

/**
 * Script package driver.
 * Defines basic operations for storing and transferring package resources.
 */
public interface PackageDriver extends Closeable {

    /**
     * Opens an output stream for writing a resource to the package.
     * A non-existent resource is created; an existing resource is overwritten.
     * The stream must be explicitly closed after use.
     *
     * @param resourcePath resource path inside the package
     * @return output stream for writing the resource
     */
    OutputStream resourceOutput(ResourcePath resourcePath);

    /**
     * Opens an input stream for reading a resource from the package.
     * The stream must be explicitly closed after use.
     *
     * @param resourcePath resource path inside the package
     * @return input stream for reading the resource
     */
    InputStream resourceInput(ResourcePath resourcePath);

    /**
     * Removes a resource from the package.
     *
     * @param resourcePath resource path inside the package
     */
    void removeResource(ResourcePath resourcePath);

    /**
     * Lists all resources inside the package.
     *
     * @return all package resource paths
     */
    Collection<ResourcePath> listResources();

    /**
     * Imports package content from the input stream.
     *
     * @param is            stream containing package data
     * @param pathValidator resource path validator, may be {@code null}
     */
    void importPackage(InputStream is, Consumer<ResourcePath> pathValidator);

    /**
     * Exports package content to the output stream.
     *
     * @param os stream to write package data to
     */
    void exportPackage(OutputStream os);
}
