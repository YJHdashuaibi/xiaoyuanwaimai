package com.example.xiaoyuanwaimai.audit.vo;

import com.example.xiaoyuanwaimai.merchant.vo.CertVO;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 管理员入驻申请详情 VO（接口设计文档 §4.5 GET /api/admin/audit/merchant-apply/{id} 响应）
 * 申请表全字段 + certList + 商家信息（merchantUser）
 */
@Data
@Builder
public class AdminApplyDetailVO {

    private Long id;

    private String applyNo;

    private String shopName;

    private String shopAddress;

    private String shopCategory;

    private String contactName;

    /** 管理员可见完整手机号 */
    private String contactPhone;

    private String description;

    private List<CertVO> certList;

    private String auditStatus;

    private String rejectReason;

    /** 提交时间 yyyy-MM-dd HH:mm:ss */
    private String submitTime;

    /** 申请商家账号 id */
    private Long merchantUserId;

    /** 商家昵称 */
    private String merchantNickname;

    /** 商家手机号（脱敏） */
    private String merchantPhone;
}