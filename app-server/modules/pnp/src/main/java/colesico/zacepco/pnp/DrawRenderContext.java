package colesico.zacepco.pnp;

import colesico.zacepco.script.model.scriptdoc.EntitySpec;
import colesico.zacepco.script.pkg.ResourcePath;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPageContentStream;

record DrawRenderContext(PDPageContentStream cs,
                         PDDocument pdf,
                         PnpPageSize pageSize,
                         CardJob job,
                         float cardX,
                         float cardTop,
                         float footprintWidth,
                         float footprintHeight,
                         float trimX,
                         float trimTop,
                         PnpGeometry geometry,
                         PnpResources resources) {

    ResourcePath resolvePath(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String path = value;
        if (job.image() != null) {
            path = path.replace("{{entity_image}}", job.image().asString());
        }
        path = path.replace("{{entity_image}}", "");
        return path.isBlank() ? null : ResourcePath.of(path);
    }

    String resolveText(String text) {
        if (text == null) {
            return "";
        }
        EntitySpec<?> entity = job.entity();
        String name = entity == null ? "" : entityName(entity);
        String id = entity == null ? "" : entity.id.toString();
        String description = entity == null || entity.description == null ? "" : entity.description;
        return text
                .replace("{{entity_name}}", name)
                .replace("{{entity_id}}", id)
                .replace("{{entity_description}}", description);
    }

    float value(Float value) {
        return value != null ? value : 0f;
    }

    float opacity(Float value) {
        if (value == null) {
            return 1f;
        }
        return Math.min(1f, Math.max(0f, value));
    }

    private String entityName(EntitySpec<?> entity) {
        return entity.name == null || entity.name.isBlank()
                ? entity.id.toString()
                : entity.name;
    }
}
