package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.LayerBlendMode;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.graphics.blend.BlendMode;
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;

import java.io.IOException;

final class DrawSupport {

    private DrawSupport() {
    }

    static boolean beginLayer(PDPageContentStream cs, float opacity, LayerBlendMode blendMode) throws IOException {
        boolean hasOpacity = opacity < 1f;
        boolean hasBlend = blendMode != null && blendMode != LayerBlendMode.normal;
        if (!hasOpacity && !hasBlend) {
            return false;
        }

        PDExtendedGraphicsState state = new PDExtendedGraphicsState();
        if (hasOpacity) {
            state.setNonStrokingAlphaConstant(opacity);
            state.setStrokingAlphaConstant(opacity);
        }
        if (hasBlend) {
            state.setBlendMode(toPdfBlendMode(blendMode));
        }

        cs.saveGraphicsState();
        cs.setGraphicsStateParameters(state);
        return true;
    }

    static void roundedRectPath(PDPageContentStream cs,
                                float x,
                                float y,
                                float width,
                                float height,
                                float radius) throws IOException {
        float r = Math.min(radius, Math.min(width, height) / 2f);
        if (r <= 0f) {
            cs.addRect(x, y, width, height);
            return;
        }

        float k = 0.5522848f * r;
        cs.moveTo(x + r, y);
        cs.lineTo(x + width - r, y);
        cs.curveTo(x + width - r + k, y, x + width, y + r - k, x + width, y + r);
        cs.lineTo(x + width, y + height - r);
        cs.curveTo(x + width, y + height - r + k, x + width - r + k, y + height, x + width - r, y + height);
        cs.lineTo(x + r, y + height);
        cs.curveTo(x + r - k, y + height, x, y + height - r + k, x, y + height - r);
        cs.lineTo(x, y + r);
        cs.curveTo(x, y + r - k, x + r - k, y, x + r, y);
        cs.closePath();
    }

    private static BlendMode toPdfBlendMode(LayerBlendMode mode) {
        return switch (mode) {
            case multiply -> BlendMode.MULTIPLY;
            case screen -> BlendMode.SCREEN;
            case overlay -> BlendMode.OVERLAY;
            case darken -> BlendMode.DARKEN;
            case lighten -> BlendMode.LIGHTEN;
            case color_dodge -> BlendMode.COLOR_DODGE;
            case color_burn -> BlendMode.COLOR_BURN;
            case hard_light -> BlendMode.HARD_LIGHT;
            case soft_light -> BlendMode.SOFT_LIGHT;
            case difference -> BlendMode.DIFFERENCE;
            case exclusion -> BlendMode.EXCLUSION;
            case hue -> BlendMode.HUE;
            case saturation -> BlendMode.SATURATION;
            case color -> BlendMode.COLOR;
            case luminosity -> BlendMode.LUMINOSITY;
            default -> BlendMode.NORMAL;
        };
    }
}
