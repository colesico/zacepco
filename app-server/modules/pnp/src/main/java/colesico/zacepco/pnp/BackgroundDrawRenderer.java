package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.BackgroundDrawSpec;
import colesico.zacepco.script.model.pnpdoc.FitMode;
import colesico.zacepco.script.pkg.ResourcePath;

import java.io.IOException;

final class BackgroundDrawRenderer implements DrawRenderer<BackgroundDrawSpec> {

    @Override
    public Class<BackgroundDrawSpec> specType() {
        return BackgroundDrawSpec.class;
    }

    @Override
    public void render(DrawRenderContext context, BackgroundDrawSpec spec) throws IOException {
        ResourcePath path = context.resolvePath(spec.image);
        ResourcePath mask = context.resolvePath(spec.mask);
        ImageDrawSupport.draw(context, path, mask,
                context.cardX(),
                context.cardTop(),
                context.footprintWidth(),
                context.footprintHeight(),
                FitMode.fill,
                context.opacity(spec.opacity),
                spec.blend);
    }
}
