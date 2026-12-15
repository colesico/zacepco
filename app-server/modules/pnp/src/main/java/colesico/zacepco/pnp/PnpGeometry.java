package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.AreaSpec;
import colesico.zacepco.script.model.pnpdoc.CardSizeSpec;

final class PnpGeometry {

    private static final float MM_TO_PT = 72f / 25.4f;

    float mmToPt(float mm) {
        return mm * MM_TO_PT;
    }

    float pageY(PnpPageSize pageSize, float top, float height) {
        return mmToPt(pageSize.height() - top - height);
    }

    AreaScale areaScale(CardSizeSpec size, int dpi, float footprintWidth, float footprintHeight) {
        float widthPx = Math.max(1f, Math.round(size.width * dpi / 25.4f));
        float heightPx = Math.max(1f, Math.round(size.height * dpi / 25.4f));
        return new AreaScale(footprintWidth / widthPx, footprintHeight / heightPx);
    }

    MmRect areaRect(AreaSpec area, float cardX, float cardTop, AreaScale scale) {
        return new MmRect(
                cardX + area.x * scale.x,
                cardTop + area.y * scale.y,
                area.width * scale.x,
                area.height * scale.y);
    }

    record AreaScale(float x, float y) {
    }

    record MmRect(float x, float top, float width, float height) {
    }
}
