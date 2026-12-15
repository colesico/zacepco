package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.PnpSpec;
import colesico.zacepco.script.pkg.ResourcePath;
import colesico.zacepco.script.pkg.ScriptPackage;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

import java.awt.Font;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * Resolves card font from the package root, system fonts or bundled fallback.
 */
final class FontResolver {

    private static final String BUNDLED_FONT = "/org/apache/pdfbox/resources/ttf/LiberationSans-Regular.ttf";

    private static final ConcurrentHashMap<String, Path> SYSTEM_FONTS = new ConcurrentHashMap<>();

    private static volatile List<Path> systemFontFiles;

    static PDFont load(PDDocument pdf, ScriptPackage scriptPackage, Set<ResourcePath> resources, PnpSpec pnp) {
        String family = pnp.font == null || pnp.font.isBlank() ? "Times New Roman" : pnp.font;

        PDFont font = loadPackageFont(pdf, scriptPackage, resources, pnp, family);
        if (font != null) {
            return font;
        }

        font = loadSystemFont(pdf, family);
        if (font != null) {
            return font;
        }

        font = loadBundledFont(pdf);
        if (font != null) {
            return font;
        }

        return PDType1Font.TIMES_ROMAN;
    }

    private static PDFont loadPackageFont(PDDocument pdf,
                                          ScriptPackage scriptPackage,
                                          Set<ResourcePath> resources,
                                          PnpSpec pnp,
                                          String family) {

        if (pnp.fontFile != null && !pnp.fontFile.isBlank()) {
            ResourcePath path = ResourcePath.of(pnp.fontFile);
            if (resources.contains(path)) {
                PDFont font = tryLoad(pdf, read(scriptPackage, path));
                if (font != null) {
                    return font;
                }
            }
        }

        List<ResourcePath> candidates = resources.stream()
                .filter(FontResolver::isRootFont)
                .sorted(Comparator.comparing(ResourcePath::asString))
                .toList();

        String normalizedFamily = normalize(family);

        for (ResourcePath path : candidates) {
            String normalizedFile = normalize(baseName(path));
            if (!normalizedFile.contains(normalizedFamily) && !normalizedFamily.contains(normalizedFile)) {
                continue;
            }
            PDFont font = tryLoad(pdf, read(scriptPackage, path));
            if (font != null) {
                return font;
            }
        }

        if (candidates.size() == 1) {
            return tryLoad(pdf, read(scriptPackage, candidates.get(0)));
        }

        return null;
    }

    private static PDFont loadSystemFont(PDDocument pdf, String family) {
        for (String candidate : familyCandidates(family)) {
            Path path = findSystemFont(candidate);
            if (path == null) {
                continue;
            }
            try {
                PDFont font = tryLoad(pdf, Files.readAllBytes(path));
                if (font != null) {
                    return font;
                }
            } catch (IOException ignored) {
            }
        }
        return null;
    }

    private static PDFont loadBundledFont(PDDocument pdf) {
        try (InputStream is = FontResolver.class.getResourceAsStream(BUNDLED_FONT)) {
            if (is != null) {
                return PDType0Font.load(pdf, is, true);
            }
        } catch (IOException ignored) {
        }
        return null;
    }

    private static PDFont tryLoad(PDDocument pdf, byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        try (InputStream is = new ByteArrayInputStream(bytes)) {
            return PDType0Font.load(pdf, is, true);
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static byte[] read(ScriptPackage scriptPackage, ResourcePath path) {
        try (InputStream is = scriptPackage.resource(path).inputStream()) {
            return is.readAllBytes();
        } catch (IOException e) {
            return null;
        }
    }

    private static boolean isRootFont(ResourcePath path) {
        String value = path.asString().toLowerCase(Locale.ROOT);
        return !value.contains("/") && (value.endsWith(".ttf") || value.endsWith(".otf"));
    }

    private static String baseName(ResourcePath path) {
        String value = path.asString();
        int slash = value.lastIndexOf('/');
        return slash >= 0 ? value.substring(slash + 1) : value;
    }

    private static List<String> familyCandidates(String family) {
        String normalized = normalize(family);
        List<String> result = new ArrayList<>();
        result.add(family);
        if (normalized.contains("times")) {
            result.add("Liberation Serif");
            result.add("Nimbus Roman");
            result.add("DejaVu Serif");
        } else if (normalized.contains("arial") || normalized.contains("helvetica")) {
            result.add("Liberation Sans");
            result.add("DejaVu Sans");
        }
        return result;
    }

    private static Path findSystemFont(String family) {
        String normalized = normalize(family);
        Path cached = SYSTEM_FONTS.get(normalized);
        if (cached != null) {
            return cached;
        }

        for (Path path : systemFontFiles()) {
            if (!normalize(fontFamily(path)).equals(normalized)) {
                continue;
            }
            SYSTEM_FONTS.put(normalized, path);
            return path;
        }

        return null;
    }

    private static String fontFamily(Path path) {
        try {
            return Font.createFont(Font.TRUETYPE_FONT, path.toFile()).getFamily(Locale.ROOT);
        } catch (Exception e) {
            return baseName(path);
        }
    }

    private static String baseName(Path path) {
        String name = path.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    private static List<Path> systemFontFiles() {
        List<Path> files = systemFontFiles;
        if (files != null) {
            return files;
        }

        synchronized (FontResolver.class) {
            if (systemFontFiles != null) {
                return systemFontFiles;
            }

            List<Path> result = new ArrayList<>();
            for (Path directory : systemFontDirectories()) {
                if (!Files.isDirectory(directory)) {
                    continue;
                }
                try (Stream<Path> stream = Files.walk(directory, 4)) {
                    stream.filter(Files::isRegularFile)
                            .filter(FontResolver::isFontFile)
                            .limit(20000)
                            .forEach(result::add);
                } catch (IOException ignored) {
                }
            }
            systemFontFiles = List.copyOf(result);
            return systemFontFiles;
        }
    }

    private static boolean isFontFile(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".ttf") || name.endsWith(".otf");
    }

    private static List<Path> systemFontDirectories() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        List<Path> result = new ArrayList<>();

        if (os.contains("win")) {
            String windir = System.getenv("WINDIR");
            result.add(Path.of(windir != null ? windir : "C:/Windows", "Fonts"));
            String localAppData = System.getenv("LOCALAPPDATA");
            if (localAppData != null) {
                result.add(Path.of(localAppData, "Microsoft", "Windows", "Fonts"));
            }
        } else if (os.contains("mac")) {
            result.add(Path.of("/Library/Fonts"));
            result.add(Path.of("/System/Library/Fonts"));
            result.add(Path.of(System.getProperty("user.home"), "Library", "Fonts"));
        } else {
            result.add(Path.of("/usr/share/fonts"));
            result.add(Path.of("/usr/local/share/fonts"));
            result.add(Path.of(System.getProperty("user.home"), ".fonts"));
            result.add(Path.of(System.getProperty("user.home"), ".local", "share", "fonts"));
        }

        return result;
    }

    private static String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }
}
