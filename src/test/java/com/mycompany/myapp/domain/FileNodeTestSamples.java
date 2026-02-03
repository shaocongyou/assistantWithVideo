package com.mycompany.myapp.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

public class FileNodeTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + (2 * Integer.MAX_VALUE));

    public static FileNode getFileNodeSample1() {
        return new FileNode().id(1L).name("name1");
    }

    public static FileNode getFileNodeSample2() {
        return new FileNode().id(2L).name("name2");
    }

    public static FileNode getFileNodeRandomSampleGenerator() {
        return new FileNode().id(longCount.incrementAndGet()).name(UUID.randomUUID().toString());
    }
}
