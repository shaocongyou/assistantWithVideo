package com.mycompany.myapp.domain;

import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;

public class SubtitleTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + (2 * Integer.MAX_VALUE));

    public static Subtitle getSubtitleSample1() {
        return new Subtitle().id(1L);
    }

    public static Subtitle getSubtitleSample2() {
        return new Subtitle().id(2L);
    }

    public static Subtitle getSubtitleRandomSampleGenerator() {
        return new Subtitle().id(longCount.incrementAndGet());
    }
}
