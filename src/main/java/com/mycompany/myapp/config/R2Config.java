package com.mycompany.myapp.config;

import io.minio.MinioClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

/**
 * R2 对象存储配置类
 * 使用 Cloudflare R2（兼容 S3 API）
 */
@Configuration
@ConfigurationProperties(prefix = "r2")
public class R2Config {

    private String endpoint;
    private String accessKey;
    private String secretKey;
    private String bucketName;
    private String imageBucketName;

    @Bean
    @ConditionalOnExpression(
        "T(org.springframework.util.StringUtils).hasText('${r2.endpoint:}') and " +
        "T(org.springframework.util.StringUtils).hasText('${r2.access-key:}') and " +
        "T(org.springframework.util.StringUtils).hasText('${r2.secret-key:}')"
    )
    public MinioClient r2Client() {
        return MinioClient.builder().endpoint(endpoint).credentials(accessKey, secretKey).build();
    }

    public boolean isConfigured() {
        return (
            StringUtils.hasText(endpoint) &&
            StringUtils.hasText(accessKey) &&
            StringUtils.hasText(secretKey) &&
            StringUtils.hasText(bucketName)
        );
    }

    // Getters and Setters

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getAccessKey() {
        return accessKey;
    }

    public void setAccessKey(String accessKey) {
        this.accessKey = accessKey;
    }

    public String getSecretKey() {
        return secretKey;
    }

    public void setSecretKey(String secretKey) {
        this.secretKey = secretKey;
    }

    public String getBucketName() {
        return bucketName;
    }

    public void setBucketName(String bucketName) {
        this.bucketName = bucketName;
    }

    public String getImageBucketName() {
        return imageBucketName;
    }

    public void setImageBucketName(String imageBucketName) {
        this.imageBucketName = imageBucketName;
    }

    public String getImageBucketNameOrDefault() {
        return StringUtils.hasText(imageBucketName) ? imageBucketName : bucketName;
    }
}
