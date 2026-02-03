package com.mycompany.myapp.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class VideoTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + (2 * Integer.MAX_VALUE));
    private static final AtomicInteger intCount = new AtomicInteger(random.nextInt() + (2 * Short.MAX_VALUE));

    public static Video getVideoSample1() {
        return new Video()
            .id(1L)
            .title("title1")
            .description("description1")
            .filePath("filePath1")
            .fileName("fileName1")
            .fileSize(1L)
            .duration(1)
            .status("status1");
    }

    public static Video getVideoSample2() {
        return new Video()
            .id(2L)
            .title("title2")
            .description("description2")
            .filePath("filePath2")
            .fileName("fileName2")
            .fileSize(2L)
            .duration(2)
            .status("status2");
    }

    public static Video getVideoRandomSampleGenerator() {
        return new Video()
            .id(longCount.incrementAndGet())
            .title(UUID.randomUUID().toString())
            .description(UUID.randomUUID().toString())
            .filePath(UUID.randomUUID().toString())
            .fileName(UUID.randomUUID().toString())
            .fileSize(longCount.incrementAndGet())
            .duration(intCount.incrementAndGet())
            .status(UUID.randomUUID().toString());
    }
}
