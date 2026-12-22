package com.example.xiaoyuanwaimai.thirdparty.storage;

import com.example.xiaoyuanwaimai.common.exception.BizException;
import com.example.xiaoyuanwaimai.common.result.ResultCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 本地文件存储实现（D-14 V1）
 * 落盘到 file.storage.base-path（默认 ./uploads），url 由 file.storage.url-prefix 前缀拼接，
 * 静态访问由 WebConfig 映射 /uploads/** 完成
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "file.storage.type", havingValue = "local", matchIfMissing = true)
public class LocalFileStorage implements FileStorage {

    private final Path basePath;
    private final String urlPrefix;

    public LocalFileStorage(@Value("${file.storage.base-path:./uploads}") String basePath,
                            @Value("${file.storage.url-prefix:/uploads}") String urlPrefix) {
        this.basePath = Paths.get(basePath).toAbsolutePath().normalize();
        this.urlPrefix = urlPrefix;
    }

    @Override
    public String save(MultipartFile file, String relativeDir, String filename) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ResultCode.BAD_REQUEST, "上传文件为空");
        }
        // 目录与文件名防路径穿越（NFR-16）
        String safeDir = sanitize(relativeDir);
        String safeName = sanitize(filename);
        if (safeDir == null || safeName == null) {
            throw new BizException(ResultCode.BAD_REQUEST, "非法文件路径");
        }
        // 目录按 applyNo/shopId 唯一隔离，直接使用语义化文件名（与接口文档示例 URL 对齐）
        String storedName = safeName;
        Path dir = basePath.resolve(safeDir).normalize();
        Path target = dir.resolve(storedName).normalize();
        if (!target.startsWith(basePath)) {
            throw new BizException(ResultCode.BAD_REQUEST, "非法文件路径");
        }
        try {
            Files.createDirectories(dir);
            file.transferTo(target.toFile());
            String relativePath = safeDir + "/" + storedName;
            log.info("文件已保存: {}", target);
            return url(relativePath);
        } catch (IOException e) {
            log.error("文件保存失败", e);
            throw new BizException(ResultCode.INTERNAL_ERROR, "文件保存失败");
        }
    }

    @Override
    public String url(String relativePath) {
        String safe = sanitize(relativePath);
        if (safe == null) {
            return null;
        }
        // 对每个路径段做 UTF-8 URL 编码（保留 `/`），避免中文/空格文件名在浏览器中加载失败
        StringBuilder sb = new StringBuilder(urlPrefix);
        for (String segment : safe.split("/")) {
            sb.append('/').append(UriUtils.encodePathSegment(segment, StandardCharsets.UTF_8));
        }
        return sb.toString();
    }

    /** 过滤路径分隔符等危险字符，返回 null 表示非法 */
    private String sanitize(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String cleaned = value.replace("\\", "/");
        if (cleaned.startsWith("/") || cleaned.contains("..") || cleaned.contains(":")) {
            return null;
        }
        return cleaned;
    }
}