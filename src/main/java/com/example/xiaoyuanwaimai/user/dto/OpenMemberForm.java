package com.example.xiaoyuanwaimai.user.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 开通会员表单（B-10）
 */
@Data
public class OpenMemberForm {

    /** 套餐类型：MONTH=月度会员 YEAR=年度会员 */
    @NotBlank(message = "请选择会员套餐")
    private String cycleType;
}