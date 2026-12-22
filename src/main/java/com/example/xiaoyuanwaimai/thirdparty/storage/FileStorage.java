package com.example.xiaoyuanwaimai.thirdparty.storage;

import org.springframework.web.multipart.MultipartFile;

/**
 * 文件存储抽象（系统设计文档 D-14）
 * 定义 save/url 能力；V1 由 {@link LocalFileStorage} 落盘本地 /uploads，
 * 后续演进 OSS/OSS 仅需新增实现类，上层零改动
 */
public interface FileStorage {

    /**
     * 保存上传文件到指定相对目录，返回可访问 URL（如 /uploads/apply/AP2026121400001/xxx.png）
     *
     * @param file        上传文件（非空）
     * @param relativeDir 相对存储目录，如 apply/{applyNo}、shop/{shopId}（不允许路径穿越）
     * @param filename    目标文件名（带扩展名，不允许路径分隔符）
     * @return 可直接访问的资源 URL（urlPrefix + 相对路径）
     */
    String save(MultipartFile file, String relativeDir, String filename);

    /**
     * 由相对路径拼接完整访问 URL
     *
     * @param relativePath 相对路径，如 apply/AP2026121400001/a.png
     * @return 完整 URL，如 /uploads/apply/AP2026121400001/a.png
     */
    String url(String relativePath);
}