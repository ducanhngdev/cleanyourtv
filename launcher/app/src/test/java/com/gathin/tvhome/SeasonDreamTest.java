package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class SeasonDreamTest {
    @Test
    public void swapsForAnyPhotoNotHanging() {
        List<String> all = Arrays.asList("a", "b", "c", "d");
        Set<String> seen = new HashSet<>();
        Random r = new Random(1);
        for (int i = 0; i < 200; i++) seen.add(SeasonDream.other(all, new String[] {"a", "c"}, r));
        assertEquals(new HashSet<>(Arrays.asList("b", "d")), seen);
        assertEquals("b", SeasonDream.other(Arrays.asList("a", "b"), new String[] {"a", null}, r));
        assertNull(SeasonDream.other(Arrays.asList("a", "b"), new String[] {"a", "b"}, r));
    }
}
