package com.example.xiaoyuanwaimai.merchant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 入驻申请表单字段（接口设计文档 §4.4，multipart 方式提交）
 * certList(certType+file) 由 Controller 接收为并列数组：certTypes + 文件列表
 */
@Data
public class MerchantApplyForm {

    @NotBlank(message = "店铺名称不能为空")
    @Size(max = 50, message = "店铺名称不能超过50字")
    private String shopName;

    @NotBlank(message = "营业地址不能为空")
    @Size(max = 200, message = "营业地址不能超过200字")
    private String shopAddress;

    @NotBlank(message = "店铺分类不能为空")
    private String shopCategory;

    @NotBlank(message = "联系人不能为空")
    @Size(max = 30, message = "联系人不能超过30字")
    private String contactName;

    @NotBlank(message = "联系电话不能为空")
    @Size(max = 20, message = "联系电话格式非法")
    private String contactPhone;

    @Size(max = 500, message = "店铺简介不能超过500字")
    private String description;
}