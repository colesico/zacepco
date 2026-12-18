package colesico.zacepco.pnp;

import org.apache.pdfbox.pdmodel.font.PDFont;

import java.util.List;

/**
 * Default draw renderer registration.
 * Add a new draw operator renderer to this list.
 */
final class DrawRenderers {

    private DrawRenderers() {
    }

    static DrawRendererRegistry defaults(PDFont font) {
        return new DrawRendererRegistry(List.of(
                new BackgroundDrawRenderer(),
                new ImageDrawRenderer(),
                new RectangleDrawRenderer(),
                new TextDrawRenderer(font)
        ));
    }
}
