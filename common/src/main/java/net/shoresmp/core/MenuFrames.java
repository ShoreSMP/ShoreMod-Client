package net.shoresmp.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/** Pure helpers for menu work on the render thread. */
public final class MenuFrames {
    private MenuFrames() {}

    public static float smoothScroll(float current, float target, float dt) {
        if (current == target) return target;
        // Match the old 60 FPS response without snapping on a long frame.
        float next=(float)(target+(current-target)*Math.exp(-15.942189*dt));
        return Math.abs(target-next)<0.3f?target:next;
    }

    public static int firstCandidateRow(float scroll, float stride, float cardHeight, int rows) {
        return Math.clamp((int)Math.ceil((scroll-cardHeight)/stride)-1,0,rows);
    }

    public static int endCandidateRow(float scroll, float viewportHeight, float stride, int rows) {
        // Leave one extra row on either edge for floating-point rounding; the renderer clips it.
        return Math.clamp((int)Math.floor((scroll+viewportHeight)/stride)+2,0,rows);
    }

    /** Modules are fixed for the lifetime of a menu. Favorite edits can mutate the list in place. */
    public static final class FilterCache<T> {
        private String category, search;
        private List<String> favorites=List.of();
        private boolean favoritesOnly;
        private List<T> result=List.of();

        public List<T> get(String category, String search, boolean favoritesOnly, List<String> favorites,
                           Function<String,List<T>> filter) {
            if (category.equals(this.category) && search.equals(this.search) && favoritesOnly==this.favoritesOnly
                    && (!favoritesOnly || this.favorites.equals(favorites))) return result;
            result=filter.apply(search.strip().toLowerCase(Locale.ROOT));
            this.category=category;
            this.search=search;
            this.favoritesOnly=favoritesOnly;
            this.favorites=favoritesOnly?new ArrayList<>(favorites):List.of();
            return result;
        }
    }
}
