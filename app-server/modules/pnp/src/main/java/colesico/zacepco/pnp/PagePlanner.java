package colesico.zacepco.pnp;

import colesico.zacepco.script.model.pnpdoc.PnpSpec;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Packs card footprints into pages before rendering.
 * Cards are grouped by size, then leftover cards are moved into free page space.
 */
final class PagePlanner {

    private final PnpPageSize pageSize;
    private final PnpSpec pnp;

    PagePlanner(PnpPageSize pageSize, PnpSpec pnp) {
        this.pageSize = pageSize;
        this.pnp = pnp;
    }

    List<PagePlan> planGrouped(List<CardJob> jobs) {
        if (jobs.isEmpty()) {
            return List.of();
        }

        Map<CardSize, List<CardJob>> groups = new LinkedHashMap<>();
        for (CardJob job : jobs) {
            CardSize size = new CardSize(job.layout().width, job.layout().height);
            groups.computeIfAbsent(size, key -> new ArrayList<>()).add(job);
        }

        List<List<CardJob>> orderedGroups = new ArrayList<>(groups.values());
        orderedGroups.sort(Comparator.comparingDouble(group -> -groupArea(group)));

        List<PagePlan> pages = new ArrayList<>();
        for (List<CardJob> group : orderedGroups) {
            pages.addAll(plan(group));
        }

        return fillLeftovers(pages);
    }

    List<PagePlan> plan(List<CardJob> jobs) {
        if (jobs.isEmpty()) {
            return List.of();
        }

        List<List<CardJob>> orders = List.of(
                sorted(jobs, Comparator.comparingDouble(this::area).reversed()),
                sorted(jobs, Comparator.comparingDouble(this::height).reversed()
                        .thenComparing(Comparator.comparingDouble(this::width).reversed())),
                sorted(jobs, Comparator.comparingDouble(this::width).reversed()
                        .thenComparing(Comparator.comparingDouble(this::height).reversed())),
                sorted(jobs, Comparator.comparingDouble(this::maxSide).reversed()),
                new ArrayList<>(jobs)
        );

        List<PagePlan> best = null;
        for (List<CardJob> order : orders) {
            List<PagePlan> pages = pack(order);
            if (best == null || pages.size() < best.size()) {
                best = pages;
            }
        }
        return best;
    }

    private List<PagePlan> fillLeftovers(List<PagePlan> pages) {
        if (pages.size() < 2) {
            return pages;
        }

        FreeRect usable = usable();
        List<WorkingPage> work = new ArrayList<>();
        for (PagePlan page : pages) {
            work.add(new WorkingPage(page.placements(), usable));
        }

        for (int sourceIndex = work.size() - 1; sourceIndex > 0; sourceIndex--) {
            WorkingPage source = work.get(sourceIndex);
            if (source.placements.isEmpty()) {
                continue;
            }

            Iterator<PagePlacement> iterator = source.placements.iterator();
            while (iterator.hasNext()) {
                PagePlacement placement = iterator.next();
                PlacementTarget target = findTarget(work, sourceIndex, placement.width(), placement.height());
                if (target == null) {
                    continue;
                }

                target.page.free.remove(target.freeIndex);
                target.page.placements.add(new PagePlacement(
                        placement.job(),
                        target.rect.x(),
                        target.rect.y(),
                        placement.width(),
                        placement.height()));
                splitFree(target.page.free, target.rect, placement.width(), placement.height());
                iterator.remove();
            }
        }

        List<PagePlan> result = new ArrayList<>();
        for (WorkingPage page : work) {
            if (!page.placements.isEmpty()) {
                result.add(new PagePlan(List.copyOf(page.placements)));
            }
        }
        return result;
    }

    private PlacementTarget findTarget(List<WorkingPage> work, int sourceIndex, float width, float height) {
        PlacementTarget best = null;
        long bestScore = Long.MAX_VALUE;

        for (int pageIndex = 0; pageIndex < sourceIndex; pageIndex++) {
            WorkingPage page = work.get(pageIndex);
            if (page.placements.isEmpty()) {
                continue;
            }
            for (int rectIndex = 0; rectIndex < page.free.size(); rectIndex++) {
                FreeRect rect = page.free.get(rectIndex);
                if (rect.width < width || rect.height < height) {
                    continue;
                }
                float shortSide = Math.min(rect.width - width, rect.height - height);
                float longSide = Math.max(rect.width - width, rect.height - height);
                long score = (long) (shortSide * 10000f) + (long) longSide;
                if (score < bestScore) {
                    bestScore = score;
                    best = new PlacementTarget(page, rect, rectIndex);
                }
            }
        }

        return best;
    }

    private void splitFree(List<FreeRect> free, FreeRect target, float width, float height) {
        float rightWidth = target.width - width;
        float bottomHeight = target.height - height;
        if (rightWidth > 0f) {
            free.add(new FreeRect(target.x + width, target.y, rightWidth, target.height));
        }
        if (bottomHeight > 0f) {
            free.add(new FreeRect(target.x, target.y + height, width, bottomHeight));
        }
    }

    private List<PagePlan> pack(List<CardJob> jobs) {
        FreeRect usable = usable();
        List<PagePlan> pages = new ArrayList<>();
        PageBuilder page = new PageBuilder(usable);

        for (CardJob job : jobs) {
            if (!page.place(job)) {
                pages.add(page.build());
                page = new PageBuilder(usable);
                page.place(job);
            }
        }

        if (!page.isEmpty()) {
            pages.add(page.build());
        }
        return pages;
    }

    private FreeRect usable() {
        float margin = Math.max(0f, pnp.margin);
        float usableWidth = Math.max(1f, pageSize.width() - 2f * margin);
        float usableHeight = Math.max(1f, pageSize.height() - 2f * margin);
        return new FreeRect(margin, margin, usableWidth, usableHeight);
    }

    private List<CardJob> sorted(List<CardJob> jobs, Comparator<CardJob> comparator) {
        List<CardJob> result = new ArrayList<>(jobs);
        result.sort(comparator);
        return result;
    }

    private double groupArea(List<CardJob> group) {
        CardJob job = group.get(0);
        return Math.max(1f, job.layout().width) * Math.max(1f, job.layout().height);
    }

    private float area(CardJob job) {
        return width(job) * height(job);
    }

    private float width(CardJob job) {
        return Math.max(1f, job.layout().width) + Math.max(0f, pnp.bleed);
    }

    private float height(CardJob job) {
        return Math.max(1f, job.layout().height) + Math.max(0f, pnp.bleed);
    }

    private float maxSide(CardJob job) {
        return Math.max(width(job), height(job));
    }

    private final class PageBuilder {

        private final FreeRect usable;
        private final List<FreeRect> free = new ArrayList<>();
        private final List<PagePlacement> placements = new ArrayList<>();

        private PageBuilder(FreeRect usable) {
            this.usable = usable;
            free.add(usable);
        }

        private boolean place(CardJob job) {
            float width = width(job);
            float height = height(job);

            int bestIndex = -1;
            long bestScore = Long.MAX_VALUE;

            for (int i = 0; i < free.size(); i++) {
                FreeRect rect = free.get(i);
                if (rect.width < width || rect.height < height) {
                    continue;
                }
                float shortSide = Math.min(rect.width - width, rect.height - height);
                float longSide = Math.max(rect.width - width, rect.height - height);
                long score = (long) (shortSide * 10000f) + (long) longSide;
                if (score < bestScore) {
                    bestScore = score;
                    bestIndex = i;
                }
            }

            if (bestIndex < 0) {
                if (!placements.isEmpty()) {
                    return false;
                }
                placements.add(new PagePlacement(job, usable.x, usable.y, width, height));
                free.clear();
                return true;
            }

            FreeRect target = free.remove(bestIndex);
            placements.add(new PagePlacement(job, target.x, target.y, width, height));
            splitFree(free, target, width, height);
            return true;
        }

        private boolean isEmpty() {
            return placements.isEmpty();
        }

        private PagePlan build() {
            return new PagePlan(List.copyOf(placements));
        }
    }

    private final class WorkingPage {

        private final List<PagePlacement> placements;
        private final List<FreeRect> free = new ArrayList<>();

        private WorkingPage(List<PagePlacement> placements, FreeRect usable) {
            this.placements = new ArrayList<>(placements);
            this.free.add(usable);
            for (PagePlacement placement : placements) {
                int index = findFreeRect(placement);
                if (index >= 0) {
                    FreeRect target = free.remove(index);
                    splitFree(free, target, placement.width(), placement.height());
                } else {
                    free.clear();
                    break;
                }
            }
        }

        private int findFreeRect(PagePlacement placement) {
            for (int i = 0; i < free.size(); i++) {
                FreeRect rect = free.get(i);
                if (rect.x == placement.x()
                        && rect.y == placement.top()
                        && rect.width >= placement.width()
                        && rect.height >= placement.height()) {
                    return i;
                }
            }
            return -1;
        }
    }

    private record PlacementTarget(WorkingPage page, FreeRect rect, int freeIndex) {
    }

    private record CardSize(float width, float height) {
    }

    private record FreeRect(float x, float y, float width, float height) {
    }
}
