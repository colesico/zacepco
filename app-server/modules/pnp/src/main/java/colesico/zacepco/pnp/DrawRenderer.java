package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.DrawSpec;

import java.io.IOException;

interface DrawRenderer<D extends DrawSpec> {

    Class<D> specType();

    void render(DrawRenderContext context, D spec) throws IOException;

}
