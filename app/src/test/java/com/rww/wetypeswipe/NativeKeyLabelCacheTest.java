package com.rww.wetypeswipe;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class NativeKeyLabelCacheTest {
    @Test
    public void cachesByModelMainTextAndRevision() {
        NativeKeyLabelCache cache = new NativeKeyLabelCache(4);
        Object model = new Object();
        assertNull(cache.get(model, "a", 1));
        cache.put(model, "a", 1, KeyInfo.alpha("a"), "复", "剪");
        NativeKeyLabelCache.Entry hit = cache.get(model, "a", 1);
        assertNotNull(hit);
        assertEquals("复", hit.downLabel);
        assertEquals("剪", hit.upLabel);
        assertEquals("a", hit.visibleKey.key);
        assertTrue(hit.hasLabel());
        assertNull(cache.get(model, "1", 1));
        assertNull(cache.get(model, "a", 2));
        assertEquals(1, cache.size());
    }

    @Test
    public void emptyLabelsAndLimitAreHandled() {
        NativeKeyLabelCache cache = new NativeKeyLabelCache(2);
        Object a = new Object();
        Object b = new Object();
        Object c = new Object();
        cache.put(a, "a", 1, KeyInfo.alpha("a"), "", "");
        assertNotNull(cache.get(a, "a", 1));
        assertFalse(cache.get(a, "a", 1).hasLabel());
        cache.put(b, "b", 1, KeyInfo.alpha("b"), "剪", "");
        cache.put(c, "c", 1, KeyInfo.alpha("c"), "复", "");
        assertNull(cache.get(a, "a", 1));
        assertNotNull(cache.get(c, "c", 1));
        cache.clear();
        assertEquals(0, cache.size());
    }
}
