package com.rww.wetypeswipe;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-key-model cache for the native single-key label draw hook.
 * The main text of the currently visible key acts as a cheap invalidation guard
 * when WeType reuses key models across number/symbol pages, and config.revision
 * invalidates entries as soon as settings change.
 */
final class NativeKeyLabelCache {
    static final class Entry {
        final String mainText;
        final long revision;
        final KeyInfo visibleKey;
        final String downLabel;
        final String upLabel;

        Entry(String mainText, long revision, KeyInfo visibleKey,
              String downLabel, String upLabel) {
            this.mainText = mainText;
            this.revision = revision;
            this.visibleKey = visibleKey;
            this.downLabel = downLabel;
            this.upLabel = upLabel;
        }

        boolean matches(String mainText, long revision) {
            return this.revision == revision && this.mainText.equals(mainText);
        }

        boolean hasLabel() {
            return !downLabel.isEmpty() || !upLabel.isEmpty();
        }
    }

    private final Map<Object, Entry> entries = new ConcurrentHashMap<>();
    private final int limit;

    NativeKeyLabelCache(int limit) {
        this.limit = Math.max(1, limit);
    }

    Entry get(Object model, String mainText, long revision) {
        if (model == null || mainText == null) return null;
        Entry entry = entries.get(model);
        return entry != null && entry.matches(mainText, revision) ? entry : null;
    }

    Entry put(Object model, String mainText, long revision, KeyInfo visibleKey,
              String downLabel, String upLabel) {
        if (model == null || mainText == null) return null;
        if (entries.size() >= limit) entries.clear();
        Entry entry = new Entry(mainText, revision, visibleKey, downLabel, upLabel);
        entries.put(model, entry);
        return entry;
    }

    void remove(Object model) {
        if (model != null) entries.remove(model);
    }

    void clear() {
        entries.clear();
    }

    int size() {
        return entries.size();
    }
}
