package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.DrawSpec;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class DrawRendererRegistry {

    private final Map<Class<? extends DrawSpec>, DrawRenderer<?>> renderers = new LinkedHashMap<>();

    DrawRendererRegistry(List<DrawRenderer<?>> renderers) {
        for (DrawRenderer<?> renderer : renderers) {
            DrawRenderer<?> previous = this.renderers.put(renderer.specType(), renderer);
            if (previous != null) {
                throw new IllegalArgumentException("Duplicate draw renderer for " + renderer.specType().getName());
            }
        }
    }

    @SuppressWarnings("unchecked")
    void render(DrawSpec spec, DrawRenderContext context) throws IOException {
        if (spec == null) {
            return;
        }
        DrawRenderer<DrawSpec> renderer = (DrawRenderer<DrawSpec>) renderers.get(spec.getClass());
        if (renderer == null) {
            throw new IllegalArgumentException("No draw renderer registered for " + spec.getClass().getName());
        }
        renderer.render(context, spec);
    }
}
