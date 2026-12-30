package colesico.zacepco.casework.srv.script;

import colesico.framework.ioc.message.IocMessage;
import colesico.framework.ioc.scope.Unscoped;
import colesico.zacepco.filestore.service.FileStorage;
import colesico.zacepco.script.pkg.ResourcePath;
import colesico.zacepco.script.pkg.ZipPackageDriver;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.stream.Stream;

/**
 * File storage based package driver.
 * Stores package resources in FileStorage with hash-based directory structure.
 */
@Unscoped
public class FileStoragePackageDriver extends ZipPackageDriver {

    private final String packageId;
    private final FileStorage fileStorage;

    public FileStoragePackageDriver(@IocMessage String packageId,
                                    FileStorage fileStorage) {

        this.fileStorage = fileStorage;
        this.packageId = packageId;
    }

    public FileStorage fileStorage() {
        return fileStorage;
    }

    public void removePackage(){
        fileStorage.delete(Path.of(packageId));
    }
    /**
     * Convert ResourcePath to Path for FileStorage.
     * All resources are stored under packageId directory to avoid collisions between packages.
     *
     * @param resourcePath the resource path
     * @return Path for FileStorage
     */
    public Path resolve(ResourcePath resourcePath) {
        return Path.of(packageId).resolve(resourcePath.asPath());
    }

    @Override
    public OutputStream resourceOutput(ResourcePath resourcePath) {
        Path storagePath = resolve(resourcePath);
        return fileStorage.fileOutput(storagePath);
    }

    @Override
    public InputStream resourceInput(ResourcePath resourcePath) {
        Path storagePath = resolve(resourcePath);
        return fileStorage.fileInput(storagePath);
    }

    @Override
    public void removeResource(ResourcePath resourcePath) {
        Path storagePath = resolve(resourcePath);
        fileStorage.delete(storagePath);
    }

    @Override
    public Collection<ResourcePath> listResources() {
        Path packageRoot = Path.of(packageId);

        try (Stream<Path> stream = fileStorage.list(packageRoot, Files::isRegularFile)) {
            return stream
                    .map(ResourcePath::of)
                    .toList();
        }
    }

    @Override
    public void close() {
        // Nothing to close, FileStorage is managed by DI
    }
}