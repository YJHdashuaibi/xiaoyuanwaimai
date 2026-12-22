package com.example.xiaoyuanwaimai.shop.service;

import com.example.xiaoyuanwaimai.shop.dto.BusinessStatusRequest;
import com.example.xiaoyuanwaimai.shop.dto.ShopUpdateForm;
import com.example.xiaoyuanwaimai.shop.vo.ShopBusinessVO;
import com.example.xiaoyuanwaimai.shop.vo.ShopCertVO;
import com.example.xiaoyuanwaimai.shop.vo.ShopVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 店铺服务（M03，接口清单 22~25）+ 资质变更提交（审核闭环输入端）
 */
public interface ShopService {

    /** 获取我的店铺（接口清单 22）：未入驻成功时返回 null（前端跳转入驻页） */
    ShopVO getMyShop(Long merchantUserId);

    /** 修改店铺基础信息（接口清单 23）：不传字段保持原值；资质字段变更走 cert 接口（FR-02-05） */
    void updateInfo(Long merchantUserId, ShopUpdateForm request);

    /** 切换营业状态（接口清单 24，FR-03-02）：1=营业中 0=休息中 */
    ShopBusinessVO switchBusinessStatus(Long merchantUserId, BusinessStatusRequest request);

    /**
     * 提交资质变更（重新审核，FR-02-05，接口清单 25）
     * 新资质写入 pending_*，audit_status=APPROVED → PENDING_REVIEW；对外仍展示原资质
     *
     * @param merchantUserId 商家账号（取自登录上下文）
     * @param certTypes      资质类型数组（与 certFiles 一一对应）
     * @param certFiles      新资质图片文件数组
     * @param remark         变更说明文字（可选，≤500 字）
     * @param attachFiles    证明材料文件数组（可选，图片/PDF/Word 等，单文件 ≤10MB）
     */
    ShopCertVO submitCert(Long merchantUserId, List<String> certTypes, List<MultipartFile> certFiles,
                          String remark, List<MultipartFile> attachFiles);
}