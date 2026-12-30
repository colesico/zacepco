package colesico.zacepco.validator.validation;

import java.util.Set;

public final class PackageResources {

    private final Set<String> paths;
    private final boolean available;
    private final String listError;

    public PackageResources(Set<String> paths, boolean available, String listError) {
        this.paths = paths;
        this.available = available;
        this.listError = listError;
    }

    public boolean available() {
        return available;
    }

    public String listError() {
        return listError;
    }

    public Set<String> paths() {
        return paths;
    }

    public boolean contains(String path) {
        return paths.contains(path);
    }

    public boolean shouldRead(String path) {
        return !available || paths.contains(path);
    }
}
