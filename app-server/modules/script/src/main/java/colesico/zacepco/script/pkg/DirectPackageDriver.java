package colesico.zacepco.script.pkg;

import colesico.framework.ioc.message.IocMessage;
import colesico.framework.ioc.scope.Unscoped;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

/**
 * Package driver that works directly with an unpacked package directory on disk.
 * Intended for developing scripts without packing them into a ZIP archive.
 * Closing this driver does not remove the package directory.
 */
@Unscoped
public class DirectPackageDriver extends ZipPackageDriver {

    protected final Path packageDirectory;

    public DirectPackageDriver(@IocMessage Path packageDirectory) {
        if (packageDirectory == null) {
            throw new IllegalArgumentException("Package directory is required");
        }
        this.packageDirectory = packageDirectory.toAbsolutePath().normalize();
    }

    /**
     * Resolves a relative resource path against the package directory.
     */
    protected Path resolve(ResourcePath resourcePath) {
        Path fullPath = packageDirectory.resolve(resourcePath.asPath()).normalize();
        if (!fullPath.startsWith(packageDirectory)) {
            throw new IllegalArgumentException("Invalid resource path: " + resourcePath);
        }
        return fullPath;
    }

    /**
     * Returns the package working directory.
     */
    public Path workingDir() {
        return packageDirectory;
    }

    @Override
    public OutputStream resourceOutput(ResourcePath resourcePath) {
        try {
            Path path = resolve(resourcePath);
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            return Files.newOutputStream(path,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.WRITE,
                    StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException ioe) {
            throw new UncheckedIOException(ioe);
        }
    }

    @Override
    public InputStream resourceInput(ResourcePath resourcePath) {
        try {
            return Files.newInputStream(resolve(resourcePath));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void removeResource(ResourcePath resourcePath) {
        try {
            Files.delete(resolve(resourcePath));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public Collection<ResourcePath> listResources() {
        if (!Files.exists(packageDirectory)) {
            return List.of();
        }
        try (Stream<Path> stream = Files.walk(packageDirectory)) {
            return stream
                    .filter(Files::isRegularFile)
                    .map(packageDirectory::relativize)
                    .map(ResourcePath::of)
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void close() {
        // The source directory on disk is managed externally.
    }
}
