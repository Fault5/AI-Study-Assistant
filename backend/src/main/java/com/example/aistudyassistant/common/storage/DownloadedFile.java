package com.example.aistudyassistant.common.storage;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 下载文件的临时包装。实现 AutoCloseable，关闭时自动删除临时文件。
 * 使用方式：
 * <pre>
 *   try (DownloadedFile df = storageService.downloadAsTempFile(url)) {
 *       // 读取 df.getPath() 处理文件
 *   } // 自动删除临时文件
 * </pre>
 */
public class DownloadedFile implements AutoCloseable {

    private final Path path;
    private final boolean deleteOnClose;

    public DownloadedFile(Path path, boolean deleteOnClose) {
        this.path = path;
        this.deleteOnClose = deleteOnClose;
    }

    public Path getPath() {
        return path;
    }

    @Override
    public void close() {
        if (deleteOnClose) {
            try {
                Files.deleteIfExists(path);
            } catch (Exception ignored) {
            }
        }
    }
}
