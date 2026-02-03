package com.mycompany.myapp.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class LectureTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + (2 * Integer.MAX_VALUE));
    private static final AtomicInteger intCount = new AtomicInteger(random.nextInt() + (2 * Short.MAX_VALUE));

    public static Lecture getLectureSample1() {
        return new Lecture().id(1L).version(1).summary("summary1").relatedQaIds("relatedQaIds1");
    }

    public static Lecture getLectureSample2() {
        return new Lecture().id(2L).version(2).summary("summary2").relatedQaIds("relatedQaIds2");
    }

    public static Lecture getLectureRandomSampleGenerator() {
        return new Lecture()
            .id(longCount.incrementAndGet())
            .version(intCount.incrementAndGet())
            .summary(UUID.randomUUID().toString())
            .relatedQaIds(UUID.randomUUID().toString());
    }
}
