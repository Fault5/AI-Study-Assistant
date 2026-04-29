package com.example.aistudyassistant.common.storage;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * 文件存储服务接口，支持本地存储和腾讯云 COS 两种实现。
 * 通过 Spring 条件装配自动选择：配置了 COS 则用 COS，否则用本地。
 */
public interface FileStorageService {

    /**
     * 上传 MultipartFile，返回文件的完整访问 URL。
     *
     * @param directory 目录名（如 "avatars"、"documents"）
     * @param filename  文件名（如 "abc123.jpg"）
     * @param file      上传的文件
     * @return 文件访问 URL（本地为相对路径 /uploads/...，COS 为完整 URL）
     */
    String upload(String directory, String filename, MultipartFile file) throws IOException;

    /**
     * 上传字节数组，返回文件的完整访问 URL。
     *
     * @param directory   目录名
     * @param filename    文件名
     * @param data        文件内容
     * @param contentType MIME 类型
     * @return 文件访问 URL
     */
    String upload(String directory, String filename, byte[] data, String contentType) throws IOException;

    /**
     * 将文件下载到临时目录，返回 AutoCloseable 包装。使用后应放在 try-with-resources 中，
     * 以便自动清理临时文件。
     *
     * @param fileUrl 文件访问 URL
     * @return 临时文件包装
     */
    DownloadedFile downloadAsTempFile(String fileUrl) throws IOException;

    /**
     * 删除文件。
     *
     * @param fileUrl 文件访问 URL
     */
    void delete(String fileUrl);
}
