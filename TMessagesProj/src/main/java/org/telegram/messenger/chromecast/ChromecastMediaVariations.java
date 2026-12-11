package org.telegram.messenger.chromecast;

import java.util.ArrayList;
import java.util.List;

/**
 * FOSS stub for a list of cast media variations. Casting is disabled.
 */
public class ChromecastMediaVariations {
    private final List<ChromecastMedia> variations;

    private ChromecastMediaVariations(List<ChromecastMedia> variations) {
        this.variations = variations;
    }

    public int getVariationsCount() {
        return variations.size();
    }

    public ChromecastMedia getVariation(int index) {
        return variations.get(index);
    }

    public boolean isEmpty() {
        return variations.isEmpty();
    }

    public static ChromecastMediaVariations of(ChromecastMedia media) {
        List<ChromecastMedia> list = new ArrayList<>(1);
        list.add(media);
        return new ChromecastMediaVariations(list);
    }

    public static ChromecastMediaVariations of(ArrayList<ChromecastMedia> list) {
        return new ChromecastMediaVariations(new ArrayList<>(list));
    }

    public static class Builder {
        private final List<ChromecastMedia> list = new ArrayList<>();

        public Builder add(ChromecastMedia media) {
            list.add(media);
            return this;
        }

        public ChromecastMediaVariations build() {
            return new ChromecastMediaVariations(new ArrayList<>(list));
        }
    }
}
