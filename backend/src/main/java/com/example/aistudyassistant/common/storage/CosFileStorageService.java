package com.example.aistudyassistant.common.storage;

import com.example.aistudyassistant.config.CosProperties;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicCOSCredentials;
import com.qcloud.cos.auth.COSCredentials;
import com.qcloud.cos.model.ObjectMetadata;
import com.qcloud.cos.region.Region;
import jakarta.annotation.PreDestroy;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

@Service
@ConditionalOnProperty(name = "app.cos.secret-id")
public class CosFileStorageService implements FileStorageService {

    private final COSClient cosClient;
    private final String bucket;
    private final String baseUrl;

    public CosFileStorageService(CosProperties cosProperties) {
        COSCredentials credentials = new BasicCOSCredentials(cosProperties.getSecretId(), cosProperties.getSecretKey());
        ClientConfig clientConfig = new ClientConfig(new Region(cosProperties.getRegion()));
        this.cosClient = new COSClient(credentials, clientConfig);
        this.bucket = cosProperties.getBucket();

        if (cosProperties.getBaseUrl() != null && !cosProperties.getBaseUrl().isBlank()) {
            this.baseUrl = cosProperties.getBaseUrl().replaceAll("/+$", "");
        } else {
            this.baseUrl = "https://" + cosProperties.getBucket() + ".cos." + cosProperties.getRegion() + ".myqcloud.com";
        }
    }

    @Override
    public String upload(String directory, String filename, MultipartFile file) throws IOException {
        String key = directory + "/" + filename;
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentLength(file.getSize());
        if (file.getContentType() != null) {
            metadata.setContentType(file.getContentType());
        }
        try (InputStream is = file.getInputStream()) {
            cosClient.putObject(bucket, key, is, metadata);
        }
        return baseUrl + "/" + key;
    }

    @Override
    public String upload(String directory, String filename, byte[] data, String contentType) throws IOException {
        String key = directory + "/" + filename;
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentLength(data.length);
        if (contentType != null) {
            metadata.setContentType(contentType);
        }
        try (ByteArrayInputStream is = new ByteArrayInputStream(data)) {
            cosClient.putObject(bucket, key, is, metadata);
        }
        return baseUrl + "/" + key;
    }

    @Override
    public DownloadedFile downloadAsTempFile(String fileUrl) throws IOException {
        String key = extractKey(fileUrl);
        Path tempFile = Files.createTempFile("cos-download-", ".tmp");
        try (InputStream is = cosClient.getObject(bucket, key).getObjectContent()) {
            Files.copy(is, tempFile, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            Files.deleteIfExists(tempFile);
            throw e;
        }
        return new DownloadedFile(tempFile, true);
    }

    @Override
    public void delete(String fileUrl) {
        String key = extractKey(fileUrl);
        cosClient.deleteObject(bucket, key);
    }

    private String extractKey(String fileUrl) {
        if (fileUrl.startsWith(baseUrl + "/")) {
            return fileUrl.substring(baseUrl.length() + 1);
        }
        // 兼容旧的 /uploads/avatars/xxx 格式
        if (fileUrl.startsWith("/uploads/")) {
            return fileUrl.substring("/uploads/".length());
        }
        return fileUrl;
    }

    @PreDestroy
    public void destroy() {
        if (cosClient != null) {
            cosClient.shutdown();
        }
    }
}
