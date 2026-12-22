package com.example.xiaoyuanwaimai.merchant.service;

import com.example.xiaoyuanwaimai.merchant.dto.MerchantApplyForm;
import com.example.xiaoyuanwaimai.merchant.vo.ApplyStatusVO;
import com.example.xiaoyuanwaimai.merchant.vo.ApplyDetailVO;
import com.example.xiaoyuanwaimai.merchant.vo.MerchantApplyVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 商家入驻申请服务（M02，接口清单 11~13 号）
 */
public interface MerchantApplyService {

    /**
     * 提交入驻申请（FR-02-01）：校验在途申请 → 生成 applyNo → 存表单 + 资质图片（D-14）
     *
     * @param merchantUserId 商家账号（取自登录上下文）
     * @param request        表单字段
     * @param certTypes      资质类型数组（与 certFiles 一一对应）
     * @param certFiles      资质图片文件数组
     */
    MerchantApplyVO apply(Long merchantUserId, MerchantApplyForm request,
                          List<String> certTypes, List<MultipartFile> certFiles);

    /** 查询我的入驻状态（FR-02-02）：最近一次申请 + 是否已有店铺（GO-06） */
    ApplyStatusVO getStatus(Long merchantUserId);

    /** 入驻申请详情：申请信息 + certList + auditRecords（本人数据隔离） */
    ApplyDetailVO getDetail(Long merchantUserId, Long applyId);
}