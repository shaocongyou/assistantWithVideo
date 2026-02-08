package com.mycompany.myapp.config;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class MultipartTempDirectoryInitializer {

    private static final Logger LOG = LoggerFactory.getLogger(MultipartTempDirectoryInitializer.class);

    private final String tempDirectory;

    public MultipartTempDirectoryInitializer(@Value("${spring.servlet.multipart.location:${java.io.tmpdir}}") String tempDirectory) {
        this.tempDirectory = tempDirectory;
    }

    @PostConstruct
    public void ensureTempDirectoryExists() {
        Path dir = Path.of(tempDirectory);
        try {
            Files.createDirectories(dir);
            LOG.info("Multipart 临时目录已准备: {}", dir);
        } catch (IOException e) {
            throw new IllegalStateException("无法创建 Multipart 临时目录: " + dir, e);
        }
    }
}
