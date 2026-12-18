package colesico.zacepco.pnp;

final class PnpGeometry {

    private static final float MM_TO_PT = 72f / 25.4f;

    float mmToPt(float mm) {
        return mm * MM_TO_PT;
    }

    float pageY(PnpPageSize pageSize, float top, float height) {
        return mmToPt(pageSize.height() - top - height);
    }

    MmRect areaRect(float x, float y, float width, float height, float trimX, float trimTop) {
        return new MmRect(trimX + x, trimTop + y, width, height);
    }

    record MmRect(float x, float top, float width, float height) {
    }
}
