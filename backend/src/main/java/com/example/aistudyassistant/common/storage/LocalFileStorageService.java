package com.example.aistudyassistant.common.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

@Service
@ConditionalOnMissingBean(FileStorageService.class)
public class LocalFileStorageService implements FileStorageService {

    @Value("${app.upload.dir:./uploads}")
    private String uploadDir;

    @Override
    public String upload(String directory, String filename, MultipartFile file) throws IOException {
        Path dir = resolveSafePath(directory);
        Files.createDirectories(dir);
        Path filePath = resolveSafePath(directory, filename);
        try (InputStream is = file.getInputStream()) {
            Files.copy(is, filePath, StandardCopyOption.REPLACE_EXISTING);
        }
        return "/uploads/" + directory + "/" + filename;
    }

    @Override
    public String upload(String directory, String filename, byte[] data, String contentType) throws IOException {
        Path dir = resolveSafePath(directory);
        Files.createDirectories(dir);
        Path filePath = resolveSafePath(directory, filename);
        Files.write(filePath, data);
        return "/uploads/" + directory + "/" + filename;
    }

    @Override
    public DownloadedFile downloadAsTempFile(String fileUrl) throws IOException {
        if (fileUrl.startsWith("/uploads/")) {
            Path localPath = resolveSafePath(fileUrl.substring("/uploads/".length()));
            return new DownloadedFile(localPath, false);
        }
        throw new IOException("无法解析的文件路径: " + fileUrl);
    }

    @Override
    public void delete(String fileUrl) {
        if (fileUrl.startsWith("/uploads/")) {
            try {
                Path localPath = resolveSafePath(fileUrl.substring("/uploads/".length()));
                Files.deleteIfExists(localPath);
            } catch (IOException ignored) {
            }
        }
    }

    private Path resolveSafePath(String first, String... more) throws IOException {
        if (first == null || first.isBlank()) {
            throw new IOException("文件路径不能为空");
        }
        Path uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        // 分段 resolve，避免 Windows 下 Paths.get(first, more) 对带斜杠字符串的解析问题
        Path resolved = uploadRoot.resolve(first).normalize();
        for (String segment : more) {
            if (segment != null && !segment.isBlank()) {
                resolved = resolved.resolve(segment).normalize();
            }
        }
        if (!resolved.startsWith(uploadRoot)) {
            throw new IOException("非法文件路径");
        }
        return resolved;
    }
}
