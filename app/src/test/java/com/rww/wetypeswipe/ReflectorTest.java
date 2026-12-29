package com.rww.wetypeswipe;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class ReflectorTest {
    @Test
    public void missingMethodIsCachedAndReturnsNull() {
        Reflector reflector = new Reflector();
        Object target = "abc";
        assertNull(reflector.invoke(target, "noSuchWeTypeMethodXYZ"));
        assertNull(reflector.invoke(target, "noSuchWeTypeMethodXYZ"));
        assertNull(reflector.invoke(target, "noSuchWeTypeMethodXYZ", 5));
    }

    @Test
    public void existingMethodIsResolvedAndCached() {
        Reflector reflector = new Reflector();
        assertEquals("ABC", reflector.invoke("abc", "toUpperCase"));
        assertEquals("ABC", reflector.invoke("abc", "toUpperCase"));
    }
}
