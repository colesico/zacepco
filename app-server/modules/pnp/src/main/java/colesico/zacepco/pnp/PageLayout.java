package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.CardLayoutSpec;
import colesico.zacepco.script.model.pnpdoc.PnpSpec;

final class PageLayout {

    private final float footprintWidth;
    private final float footprintHeight;
    private final float bleed;
    private final int maxColumns;
    private final int maxRows;
    private final double pageAspect;

    private PageLayout(float footprintWidth,
                       float footprintHeight,
                       float bleed,
                       int maxColumns,
                       int maxRows,
                       double pageAspect) {
        this.footprintWidth = footprintWidth;
        this.footprintHeight = footprintHeight;
        this.bleed = bleed;
        this.maxColumns = maxColumns;
        this.maxRows = maxRows;
        this.pageAspect = pageAspect;
    }

    static PageLayout of(PnpPageSize pageSize, PnpSpec pnp, CardLayoutSpec card) {
        float bleed = Math.max(0f, pnp.bleed);
        float footprintWidth = Math.max(1f, card.width) + bleed;
        float footprintHeight = Math.max(1f, card.height) + bleed;
        float margin = Math.max(0f, pnp.margin);
        int maxColumns = Math.max(1, (int) Math.floor((pageSize.width() - 2f * margin) / footprintWidth));
        int maxRows = Math.max(1, (int) Math.floor((pageSize.height() - 2f * margin) / footprintHeight));
        return new PageLayout(
                footprintWidth,
                footprintHeight,
                bleed,
                maxColumns,
                maxRows,
                (double) pageSize.width() / pageSize.height());
    }

    Grid grid(int count) {
        Grid best = new Grid(1, 1);
        double bestScore = Double.MAX_VALUE;

        for (int columns = 1; columns <= maxColumns; columns++) {
            int rows = (int) Math.ceil((double) count / columns);
            if (rows > maxRows) {
                continue;
            }
            double blockAspect = (double) columns * footprintWidth / (rows * footprintHeight);
            double score = Math.abs(Math.log(blockAspect / pageAspect));
            if (score < bestScore) {
                bestScore = score;
                best = new Grid(columns, rows);
            }
        }
        return best;
    }

    int capacity() {
        return maxColumns * maxRows;
    }

    float footprintWidth() {
        return footprintWidth;
    }

    float footprintHeight() {
        return footprintHeight;
    }

    float bleed() {
        return bleed;
    }

    float trimOffset() {
        return bleed / 2f;
    }

    record Grid(int columns, int rows) {
    }
}
