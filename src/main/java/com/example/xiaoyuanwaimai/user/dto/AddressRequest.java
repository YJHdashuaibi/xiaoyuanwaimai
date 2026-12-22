package com.example.xiaoyuanwaimai.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 收货地址新增/修改请求（接口设计文档 §4.3）
 */
@Data
public class AddressRequest {

    @NotBlank(message = "收货人姓名不能为空")
    private String receiverName;

    @NotBlank(message = "收货电话不能为空")
    @Pattern(regexp = "^1\\d{10}$", message = "收货电话格式非法，须为 11 位")
    private String receiverPhone;

    @NotBlank(message = "收货地址详情不能为空")
    @Size(max = 200, message = "地址详情最长 200 字符")
    private String detail;

    /** 是否默认：1=是 0=否，默认 0 */
    private Integer defaultFlag;
}