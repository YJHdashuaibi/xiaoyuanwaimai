package com.example.xiaoyuanwaimai.file.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 通用上传响应（接口清单 66，POST /api/file/upload）
 * 返回统一可访问 URL 前缀（如 /uploads/common/20261215/xxx.png），
 * 前端与第三方 URL 均以该字段回填业务对象（头像/菜品图/资质图/投诉截图/富文本图片）
 */
@Data
@AllArgsConstructor
public class UploadVO {

    /** 可访问资源 URL（urlPrefix + 相对路径） */
    private String url;
}