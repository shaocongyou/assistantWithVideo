package com.mycompany.myapp.domain;

import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;

public class VideoQATestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + (2 * Integer.MAX_VALUE));

    public static VideoQA getVideoQASample1() {
        return new VideoQA().id(1L);
    }

    public static VideoQA getVideoQASample2() {
        return new VideoQA().id(2L);
    }

    public static VideoQA getVideoQARandomSampleGenerator() {
        return new VideoQA().id(longCount.incrementAndGet());
    }
}
