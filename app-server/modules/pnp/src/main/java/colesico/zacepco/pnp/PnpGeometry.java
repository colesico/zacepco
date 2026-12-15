package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.AreaSpec;

final class PnpGeometry {

    private static final float MM_TO_PT = 72f / 25.4f;

    float mmToPt(float mm) {
        return mm * MM_TO_PT;
    }

    float pageY(PnpPageSize pageSize, float top, float height) {
        return mmToPt(pageSize.height() - top - height);
    }

    MmRect areaRect(AreaSpec area, float trimX, float trimTop) {
        return new MmRect(trimX + area.x, trimTop + area.y, area.width, area.height);
    }

    record MmRect(float x, float top, float width, float height) {
    }
}
