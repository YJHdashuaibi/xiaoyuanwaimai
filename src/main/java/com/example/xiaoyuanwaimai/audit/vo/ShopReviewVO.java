package com.example.xiaoyuanwaimai.audit.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 店铺资质变更待复核列表项 VO（接口设计文档 §4.5 GET /api/admin/audit/shop 响应项）
 * 展示当前生效资质（licenseUrl/foodCertUrl），审核需结合等待复核的新证照
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ShopReviewVO {

    private Long id;

    private String name;

    private String category;

    /** PENDING_REVIEW */
    private String auditStatus;

    /** 当前生效营业执照 URL */
    private String licenseUrl;

    /** 当前生效许可证 URL */
    private String foodCertUrl;

    /** 待复核新执照 URL */
    private String pendingLicenseUrl;

    /** 待复核新许可证 URL */
    private String pendingFoodCertUrl;

    /** 变更说明文字（商家提交时填写，可为空） */
    private String pendingRemark;

    /** 附件文件元信息 JSON 数组字符串：[{"name":"x.pdf","url":"/uploads/..."}] */
    private String pendingAttach;

    /** 提交时间 yyyy-MM-dd HH:mm:ss */
    private String submitTime;
}