package com.example.xiaoyuanwaimai.shop.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.xiaoyuanwaimai.common.constant.AuditConstant;
import com.example.xiaoyuanwaimai.common.constant.StatusConstant;
import com.example.xiaoyuanwaimai.common.exception.BizException;
import com.example.xiaoyuanwaimai.common.result.ResultCode;
import com.example.xiaoyuanwaimai.shop.dto.BusinessStatusRequest;
import com.example.xiaoyuanwaimai.shop.dto.ShopUpdateForm;
import com.example.xiaoyuanwaimai.shop.entity.Shop;
import com.example.xiaoyuanwaimai.shop.mapper.ShopMapper;
import com.example.xiaoyuanwaimai.shop.service.ShopService;
import com.example.xiaoyuanwaimai.shop.vo.ShopBusinessVO;
import com.example.xiaoyuanwaimai.shop.vo.ShopCertVO;
import com.example.xiaoyuanwaimai.shop.vo.ShopVO;
import com.example.xiaoyuanwaimai.thirdparty.storage.FileStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 店铺服务实现（M03 店铺管理 + M02/M03 资质变更提交）
 */
@Service
@RequiredArgsConstructor
public class ShopServiceImpl implements ShopService {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final ShopMapper shopMapper;
    private final FileStorage fileStorage;

    @Override
    @Transactional(readOnly = true)
    public ShopVO getMyShop(Long merchantUserId) {
        // 未入驻成功无店铺记录时返回 null（前端跳转入驻页）；逻辑删除自动过滤（D-10）
        Shop shop = requireShopOrNull(merchantUserId);
        if (shop == null) {
            return null;
        }
        return ShopVO.builder()
                .id(shop.getId())
                .name(shop.getName())
                .logo(shop.getLogo())
                .category(shop.getCategory())
                .zone(shop.getZone())
                .address(shop.getAddress())
                .contactPhone(shop.getContactPhone())
                .description(shop.getDescription())
                .minPrice(shop.getMinPrice())
                .deliveryFee(shop.getDeliveryFee())
                .deliveryRange(shop.getDeliveryRange())
                .notices(shop.getNotices())
                .estimatedDeliveryMin(shop.getEstimatedDeliveryMin())
                .businessStatus(shop.getBusinessStatus())
                .auditStatus(shop.getAuditStatus())
                .status(shop.getStatus())
                .openTime(shop.getOpenTime() == null ? null : shop.getOpenTime().format(TIME_FORMAT))
                .closeTime(shop.getCloseTime() == null ? null : shop.getCloseTime().format(TIME_FORMAT))
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateInfo(Long merchantUserId, ShopUpdateForm request) {
        Shop shop = requireShop(merchantUserId);
        // 分类枚举校验（FR-02-01 同款口径）
        if (StringUtils.hasText(request.getCategory())) {
            Set<String> categories = Set.of(AuditConstant.CATEGORY_FAST_FOOD, AuditConstant.CATEGORY_DRINK,
                    AuditConstant.CATEGORY_MEAL, AuditConstant.CATEGORY_FRUIT, AuditConstant.CATEGORY_OTHER);
            if (!categories.contains(request.getCategory())) {
                throw new BizException(ResultCode.BAD_REQUEST, "店铺分类枚举非法");
            }
        }
        // 不传字段保持原值（注意：资质字段变更走 cert 接口，FR-02-05）
        if (StringUtils.hasText(request.getName())) {
            shop.setName(request.getName());
        }
        if (request.getLogo() != null) {
            shop.setLogo(request.getLogo());
        }
        if (StringUtils.hasText(request.getCategory())) {
            shop.setCategory(request.getCategory());
        }
        if (StringUtils.hasText(request.getZone())) {
            shop.setZone(request.getZone());
        }
        if (StringUtils.hasText(request.getAddress())) {
            shop.setAddress(request.getAddress());
        }
        if (StringUtils.hasText(request.getContactPhone())) {
            shop.setContactPhone(request.getContactPhone());
        }
        if (request.getDescription() != null) {
            shop.setDescription(request.getDescription());
        }
        if (request.getMinPrice() != null) {
            shop.setMinPrice(request.getMinPrice());
        }
        if (request.getDeliveryFee() != null) {
            shop.setDeliveryFee(request.getDeliveryFee());
        }
        if (request.getDeliveryRange() != null) {
            shop.setDeliveryRange(request.getDeliveryRange());
        }
        if (request.getNotices() != null) {
            shop.setNotices(request.getNotices());
        }
        if (request.getEstimatedDeliveryMin() != null) {
            shop.setEstimatedDeliveryMin(request.getEstimatedDeliveryMin());
        }
        if (StringUtils.hasText(request.getOpenTime())) {
            shop.setOpenTime(LocalTime.parse(request.getOpenTime(), TIME_FORMAT));
        }
        if (StringUtils.hasText(request.getCloseTime())) {
            shop.setCloseTime(LocalTime.parse(request.getCloseTime(), TIME_FORMAT));
        }
        shopMapper.updateById(shop);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ShopBusinessVO switchBusinessStatus(Long merchantUserId, BusinessStatusRequest request) {
        Shop shop = requireShop(merchantUserId);
        // 1. 权限与状态双重拦截（D-11 / GO-06）：通过入驻审核或资质变更待复核中（PENDING_REVIEW 仍正常营业，
        //    对外展示当前生效资质，接口设计文档 §4.5 资质展示规则）+ 平台启用方可切换营业开关
        boolean audited = AuditConstant.STATUS_APPROVED.equals(shop.getAuditStatus())
                || AuditConstant.STATUS_PENDING_REVIEW.equals(shop.getAuditStatus());
        if (!audited) {
            throw new BizException(ResultCode.SHOP_NOT_APPROVED);
        }
        if (!StatusConstant.ENABLED.equals(shop.getStatus())) {
            throw new BizException(ResultCode.SHOP_DISABLED);
        }
        shop.setBusinessStatus(request.getBusinessStatus());
        shopMapper.updateById(shop);
        return ShopBusinessVO.builder().businessStatus(request.getBusinessStatus()).build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ShopCertVO submitCert(Long merchantUserId, List<String> certTypes, List<MultipartFile> certFiles,
                                 String remark, List<MultipartFile> attachFiles) {
        // 1. 通过经营者账号定位到已审核通过的店铺（uk_shop_merchant_user：一个商家一张店）
        Shop shop = requireShop(merchantUserId);
        // 2. 状态校验：存在未通过的资质变更审核时优先提示 1103（FR-02-05）
        if (AuditConstant.STATUS_PENDING_REVIEW.equals(shop.getAuditStatus())) {
            throw new BizException(ResultCode.CERT_REVIEWING);
        }
        // 3. 必须审核通过后才允许变更资质（1202）
        if (!AuditConstant.STATUS_APPROVED.equals(shop.getAuditStatus())) {
            throw new BizException(ResultCode.SHOP_NOT_APPROVED);
        }
        // 4. 资质列表校验：类型唯一、与文件一一对应
        if (certTypes == null || certFiles == null || certTypes.isEmpty() || certTypes.size() != certFiles.size()) {
            throw new BizException(ResultCode.BAD_REQUEST, "资质图片与类型必须一一对应");
        }
        Map<String, Integer> typeCount = certTypes.stream()
                .collect(Collectors.toMap(Function.identity(), c -> 1, Integer::sum));
        if (typeCount.size() != certTypes.size()) {
            throw new BizException(ResultCode.BAD_REQUEST, "资质类型重复");
        }
        // 5. 变更说明文字校验：可选，≤500 字
        if (remark != null && remark.length() > 500) {
            throw new BizException(ResultCode.BAD_REQUEST, "变更说明不能超过500字");
        }
        // 6. 附件文件校验：可选，仅允许文档白名单，单文件 ≤10MB
        if (attachFiles != null && attachFiles.size() > 5) {
            throw new BizException(ResultCode.BAD_REQUEST, "附件文件最多上传5个");
        }
        // 7. 保存新资质到 pending 字段（对外公示仍为原 license_url/food_cert_url，GO-06）
        Map<String, String> pending = new HashMap<>();
        for (int i = 0; i < certTypes.size(); i++) {
            String certType = certTypes.get(i);
            String filename = fileNameOf(certType);
            if (filename == null) {
                throw new BizException(ResultCode.BAD_REQUEST, "资质类型仅支持 LICENSE/FOOD_CERT");
            }
            pending.put(certType, fileStorage.save(certFiles.get(i), "shop/" + shop.getId(), filename));
        }
        if (pending.containsKey(AuditConstant.CERT_LICENSE)) {
            shop.setPendingLicenseUrl(pending.get(AuditConstant.CERT_LICENSE));
        }
        if (pending.containsKey(AuditConstant.CERT_FOOD)) {
            shop.setPendingFoodCertUrl(pending.get(AuditConstant.CERT_FOOD));
        }
        // 8. 保存变更说明文字与附件文件（FR-02-05 扩展：文字 + 文件，而非仅图片）
        shop.setPendingRemark(StringUtils.hasText(remark) ? remark : null);
        if (attachFiles != null && !attachFiles.isEmpty()) {
            shop.setPendingAttach(saveAttachFiles(shop.getId(), attachFiles));
        } else {
            shop.setPendingAttach(null);
        }
        // 9. APPROVED → PENDING_REVIEW
        shop.setAuditStatus(AuditConstant.STATUS_PENDING_REVIEW);
        shopMapper.updateById(shop);
        return ShopCertVO.builder().auditStatus(AuditConstant.STATUS_PENDING_REVIEW).build();
    }

    /** 附件文件扩展名白名单（资质证明材料：图片 + PDF + Office 文档，NFR-16） */
    private static final Set<String> ATTACH_ALLOWED_EXT = Set.of(
            "png", "jpg", "jpeg", "gif", "webp", "bmp",
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt");

    /** 单附件最大字节数：10MB（与通用上传接口一致） */
    private static final long ATTACH_MAX_SIZE = 10 * 1024 * 1024L;

    /**
     * 保存资质变更附件，返回附件元信息 JSON 数组字符串（[{name,url}]）
     * 文件名取原始文件名（LocalFileStorage 自带防路径穿越 sanitize）
     */
    private String saveAttachFiles(Long shopId, List<MultipartFile> attachFiles) {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (MultipartFile file : attachFiles) {
            if (file == null || file.isEmpty()) {
                continue;
            }
            if (file.getSize() > ATTACH_MAX_SIZE) {
                throw new BizException(ResultCode.BAD_REQUEST, "附件文件大小不能超过10MB");
            }
            String original = file.getOriginalFilename();
            if (!StringUtils.hasText(original)) {
                throw new BizException(ResultCode.BAD_REQUEST, "附件文件名不能为空");
            }
            String ext = original.substring(original.lastIndexOf('.') + 1).toLowerCase(java.util.Locale.ROOT);
            if (!ATTACH_ALLOWED_EXT.contains(ext)) {
                throw new BizException(ResultCode.BAD_REQUEST,
                        "附件仅支持图片/PDF/Word/Excel/PowerPoint/TXT 格式");
            }
            // 防路径穿越：原始文件名交给 LocalFileStorage sanitize，同时去除路径分隔符
            String cleanName = original.replace("\\", "/");
            int slash = cleanName.lastIndexOf('/');
            String safeName = slash >= 0 ? cleanName.substring(slash + 1) : cleanName;
            // 加 UUID 前缀防同名覆盖（多次提交同名附件时互不覆盖）
            String storedName = UUID.randomUUID().toString().replace("-", "").substring(0, 8) + "_" + safeName;
            String url = fileStorage.save(file, "shop/" + shopId, storedName);
            if (!first) {
                sb.append(',');
            }
            sb.append("{\"name\":\"").append(escapeJson(safeName)).append("\",\"url\":\"")
                    .append(url).append("\"}");
            first = false;
        }
        if (first) {
            return null;
        }
        sb.append(']');
        return sb.toString();
    }

    /** 附件 JSON 字符串转义（双引号与反斜杠） */
    private String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private String fileNameOf(String certType) {
        if (AuditConstant.CERT_LICENSE.equals(certType)) {
            return "pending_license.png";
        }
        if (AuditConstant.CERT_FOOD.equals(certType)) {
            return "pending_food_cert.png";
        }
        return null;
    }

    /** 按经营者账号查询店铺，不存在则返回 null（仅 getMyShop 使用：允许未入驻场景） */
    private Shop requireShopOrNull(Long merchantUserId) {
        return shopMapper.selectOne(new LambdaQueryWrapper<Shop>()
                .eq(Shop::getMerchantUserId, merchantUserId));
    }

    /** 按经营者账号查询店铺，不存在则抛 1201（D-04：一个商家一张店） */
    private Shop requireShop(Long merchantUserId) {
        Shop shop = requireShopOrNull(merchantUserId);
        if (shop == null) {
            throw new BizException(ResultCode.SHOP_NOT_FOUND);
        }
        return shop;
    }
}