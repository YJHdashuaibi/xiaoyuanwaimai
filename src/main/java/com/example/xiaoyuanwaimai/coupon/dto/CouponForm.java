package com.example.xiaoyuanwaimai.coupon.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 商家发布/编辑满减优惠券表单（B-05）
 * 金额单位：分（前端元 ×100 后传入，D-06）
 */
@Data
public class CouponForm {

    @NotBlank(message = "优惠券名称不能为空")
    @Size(max = 50, message = "优惠券名称不能超过50字")
    private String name;

    /** 使用门槛（分），≥0；0 表示无门槛 */
    @NotNull(message = "请填写使用门槛")
    @Min(value = 0, message = "使用门槛不能为负")
    private Long threshold;

    /** 优惠金额（分），必须 > 0 */
    @NotNull(message = "请填写优惠金额")
    @Min(value = 1, message = "优惠金额必须大于0")
    private Long discount;

    /** 1=仅会员可用（会员专享券，B-10），0=普通券；留空视为普通券 */
    private Integer memberOnly;

    /** 活动开始时间（可空=立即生效） */
    private LocalDateTime startTime;

    /** 活动结束时间（可空=长期有效） */
    private LocalDateTime endTime;
}