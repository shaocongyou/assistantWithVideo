package com.mycompany.myapp.service;

import com.mycompany.myapp.config.R2Config;
import io.minio.*;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * R2 对象存储服务
 * 使用 Cloudflare R2（兼容 S3 API）
 */
@Service
public class R2StorageService {

    private static final Logger log = LoggerFactory.getLogger(R2StorageService.class);

    private final MinioClient r2Client;
    private final R2Config r2Config;
    private final String tempDirectory;

    public R2StorageService(
        MinioClient r2Client,
        R2Config r2Config,
        @Value("${spring.servlet.multipart.location:${java.io.tmpdir}}") String tempDirectory
    ) {
        this.r2Client = r2Client;
        this.r2Config = r2Config;
        this.tempDirectory = tempDirectory;
    }

    public String uploadFile(MultipartFile file) throws Exception {
        String bucketName = r2Config.getBucketName();
        return uploadFileToBucket(file, bucketName, null);
    }

    public String uploadFileToBucket(MultipartFile file, String bucketName, String objectName) throws Exception {
        String originalFilename = file.getOriginalFilename();
        long fileSize = file.getSize();

        log.info("开始上传文件到 R2: {} (大小: {} MB)", originalFilename, String.format("%.2f", fileSize / 1024.0 / 1024.0));
        ensureBucketExists(bucketName);

        String finalObjectName = objectName;
        if (finalObjectName == null || finalObjectName.isBlank()) {
            String extension = originalFilename != null && originalFilename.contains(".")
                ? originalFilename.substring(originalFilename.lastIndexOf("."))
                : "";
            finalObjectName = UUID.randomUUID().toString() + extension;
        }

        r2Client.putObject(
            PutObjectArgs.builder()
                .bucket(bucketName)
                .object(finalObjectName)
                .stream(file.getInputStream(), file.getSize(), -1)
                .contentType(file.getContentType())
                .build()
        );

        log.info("文件上传成功: {} -> bucket={}, object={}", originalFilename, bucketName, finalObjectName);
        return finalObjectName;
    }

    public String getFileUrl(String objectName) throws Exception {
        return getFileUrl(r2Config.getBucketName(), objectName);
    }

    public String getFileUrl(String bucketName, String objectName) throws Exception {
        return r2Client.getPresignedObjectUrl(
            GetPresignedObjectUrlArgs.builder()
                .method(io.minio.http.Method.GET)
                .bucket(bucketName)
                .object(objectName)
                .expiry(7 * 24 * 60 * 60)
                .build()
        );
    }

    public void deleteFile(String objectName) throws Exception {
        log.info("开始删除 R2 文件: {}", objectName);
        r2Client.removeObject(RemoveObjectArgs.builder().bucket(r2Config.getBucketName()).object(objectName).build());
        log.info("文件删除成功: {}", objectName);
    }

    public byte[] downloadFile(String objectName) throws Exception {
        log.info("开始从 R2 下载文件: {}", objectName);
        try (InputStream stream = r2Client.getObject(GetObjectArgs.builder().bucket(r2Config.getBucketName()).object(objectName).build())) {
            byte[] data = stream.readAllBytes();
            log.info("文件下载成功: {} (大小: {} MB)", objectName, String.format("%.2f", data.length / 1024.0 / 1024.0));
            return data;
        }
    }

    public Path downloadFileToTemp(String objectName, String suffix) throws Exception {
        String normalizedSuffix = suffix != null && suffix.startsWith(".") ? suffix : ".tmp";
        Path dir = Path.of(tempDirectory);
        Files.createDirectories(dir);
        Path tempFile = Files.createTempFile(dir, "r2_video_", normalizedSuffix);

        try (InputStream stream = r2Client.getObject(GetObjectArgs.builder().bucket(r2Config.getBucketName()).object(objectName).build())) {
            Files.copy(stream, tempFile, StandardCopyOption.REPLACE_EXISTING);
            long size = Files.size(tempFile);
            log.info("文件下载到临时路径成功: {} -> {} (大小: {} MB)", objectName, tempFile, String.format("%.2f", size / 1024.0 / 1024.0));
            return tempFile;
        } catch (Exception e) {
            try {
                Files.deleteIfExists(tempFile);
            } catch (IOException cleanupEx) {
                log.warn("清理临时文件失败: {}", tempFile, cleanupEx);
            }
            throw e;
        }
    }

    public String uploadBytes(byte[] data, String fileName, String contentType) throws Exception {
        String bucketName = r2Config.getBucketName();
        log.info("开始上传字节数据到 R2: {} (大小: {} MB)", fileName, String.format("%.2f", data.length / 1024.0 / 1024.0));
        ensureBucketExists(bucketName);

        String extension = fileName != null && fileName.contains(".") ? fileName.substring(fileName.lastIndexOf(".")) : "";
        String objectName = UUID.randomUUID().toString() + extension;

        try (java.io.ByteArrayInputStream inputStream = new java.io.ByteArrayInputStream(data)) {
            r2Client.putObject(
                PutObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectName)
                    .stream(inputStream, data.length, -1)
                    .contentType(contentType)
                    .build()
            );
        }

        log.info("字节数据上传成功: {} -> {}", fileName, objectName);
        return objectName;
    }

    public String getImageBucketName() {
        return r2Config.getImageBucketNameOrDefault();
    }

    private void ensureBucketExists(String bucketName) throws Exception {
        boolean found = r2Client.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
        if (!found) {
            r2Client.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
            log.info("R2 Bucket created: {}", bucketName);
        }
    }
}
