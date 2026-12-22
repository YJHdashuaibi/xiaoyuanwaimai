package com.example.xiaoyuanwaimai.file.controller;

import com.example.xiaoyuanwaimai.common.exception.BizException;
import com.example.xiaoyuanwaimai.common.result.Result;
import com.example.xiaoyuanwaimai.common.result.ResultCode;
import com.example.xiaoyuanwaimai.file.vo.UploadVO;
import com.example.xiaoyuanwaimai.thirdparty.storage.FileStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 通用文件上传（接口清单 66，登录用户）
 * 前端统一通过本接口获取资源 URL（NFR-05 前后端分离，D-14 存储抽象）：
 *   头像、菜品图片、投诉截图、富文本（wangEditor）图片等，先传后回填业务提交。
 * 安全约束：
 *   1) 仅允许图片类型（png/jpg/jpeg/gif/webp/bmp），拒绝可执行/脚本类文件（NFR-16）；
 *   2) 单文件 ≤ 10MB；
 *   3) 文件名由服务端生成 UUID + 校验扩展名，杜绝路径穿越（LocalFileStorage sanitize 双保险）；
 *   4) 目录按天隔离：common/yyyyMMdd/。
 */
@RestController
@RequestMapping("/api/file")
@RequiredArgsConstructor
public class FileController {

    /** 允许上传的扩展名白名单 */
    private static final Set<String> ALLOWED_EXT = Set.of("png", "jpg", "jpeg", "gif", "webp", "bmp");

    /** 单文件最大字节数：10MB */
    private static final long MAX_SIZE = 10 * 1024 * 1024L;

    private final FileStorage fileStorage;

    @PostMapping("/upload")
    public Result<UploadVO> upload(@RequestParam("file") MultipartFile file) {
        // 1. 非空校验
        if (file == null || file.isEmpty()) {
            throw new BizException(ResultCode.BAD_REQUEST, "上传文件为空");
        }
        // 2. 大小限制
        if (file.getSize() > MAX_SIZE) {
            throw new BizException(ResultCode.BAD_REQUEST, "文件大小不能超过10MB");
        }
        // 3. 扩展名白名单（取原始文件名小写扩展名）
        String original = file.getOriginalFilename();
        String ext = StringUtils.hasText(original)
                ? original.substring(original.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT)
                : "";
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BizException(ResultCode.BAD_REQUEST, "仅支持图片格式：jpg/png/gif/webp/bmp");
        }
        // 4. 服务端生成唯一文件名，目录按天隔离
        String day = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        String url = fileStorage.save(file, "common/" + day, filename);
        return Result.success(new UploadVO(url));
    }
}