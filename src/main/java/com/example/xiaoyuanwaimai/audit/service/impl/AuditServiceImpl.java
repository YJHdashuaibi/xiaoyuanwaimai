package com.example.xiaoyuanwaimai.audit.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.xiaoyuanwaimai.audit.entity.AuditRecord;
import com.example.xiaoyuanwaimai.audit.mapper.AuditRecordMapper;
import com.example.xiaoyuanwaimai.audit.vo.AdminApplyDetailVO;
import com.example.xiaoyuanwaimai.audit.vo.AdminApplyListVO;
import com.example.xiaoyuanwaimai.audit.vo.AuditRecordVO;
import com.example.xiaoyuanwaimai.audit.vo.AuditResultVO;
import com.example.xiaoyuanwaimai.audit.vo.ShopReviewVO;
import com.example.xiaoyuanwaimai.common.constant.AuditConstant;
import com.example.xiaoyuanwaimai.common.exception.BizException;
import com.example.xiaoyuanwaimai.common.result.PageResult;
import com.example.xiaoyuanwaimai.common.result.ResultCode;
import com.example.xiaoyuanwaimai.common.utils.PhoneMaskUtil;
import com.example.xiaoyuanwaimai.merchant.entity.MerchantApply;
import com.example.xiaoyuanwaimai.merchant.entity.MerchantCert;
import com.example.xiaoyuanwaimai.merchant.mapper.MerchantApplyMapper;
import com.example.xiaoyuanwaimai.merchant.mapper.MerchantCertMapper;
import com.example.xiaoyuanwaimai.merchant.vo.CertVO;
import com.example.xiaoyuanwaimai.audit.service.AuditService;
import com.example.xiaoyuanwaimai.shop.entity.Shop;
import com.example.xiaoyuanwaimai.shop.mapper.ShopMapper;
import com.example.xiaoyuanwaimai.user.entity.User;
import com.example.xiaoyuanwaimai.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 管理员审核服务实现（M02）
 */
@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {

    private static final DateTimeFormatter DT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int MAX_SIZE = 100;

    private final MerchantApplyMapper applyMapper;
    private final MerchantCertMapper certMapper;
    private final AuditRecordMapper auditRecordMapper;
    private final ShopMapper shopMapper;
    private final UserMapper userMapper;

    @Override
    public PageResult<AdminApplyListVO> pageMerchantApply(String auditStatus, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(Math.min(size, MAX_SIZE), 1), MAX_SIZE);
        String status = StringUtils.hasText(auditStatus) ? auditStatus : AuditConstant.STATUS_PENDING;
        LambdaQueryWrapper<MerchantApply> wrapper = new LambdaQueryWrapper<MerchantApply>()
                .eq(MerchantApply::getAuditStatus, status)
                .orderByDesc(MerchantApply::getId);
        Page<MerchantApply> p = applyMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        List<AdminApplyListVO> records = p.getRecords().stream()
                .map(a -> AdminApplyListVO.builder()
                        .id(a.getId())
                        .applyNo(a.getApplyNo())
                        .shopName(a.getShopName())
                        .shopCategory(a.getShopCategory())
                        .contactName(a.getContactName())
                        .contactPhone(PhoneMaskUtil.mask(a.getContactPhone()))
                        .submitTime(a.getCreateTime() == null ? null : a.getCreateTime().format(DT_FORMAT))
                        .auditStatus(a.getAuditStatus())
                        .build())
                .collect(Collectors.toList());
        return new PageResult<>(p.getTotal(), safePage, safeSize, records);
    }

    @Override
    public AdminApplyDetailVO getApplyDetail(Long applyId) {
        MerchantApply apply = requireApply(applyId);
        // 资质图片列表
        List<MerchantCert> certs = certMapper.selectList(new LambdaQueryWrapper<MerchantCert>()
                .eq(MerchantCert::getApplyId, applyId));
        List<CertVO> certList = certs.stream()
                .map(c -> CertVO.builder().certType(c.getCertType()).url(c.getCertUrl()).build())
                .collect(Collectors.toList());
        // 申请商家账号信息
        User merchant = userMapper.selectById(apply.getMerchantUserId());
        return AdminApplyDetailVO.builder()
                .id(apply.getId())
                .applyNo(apply.getApplyNo())
                .shopName(apply.getShopName())
                .shopAddress(apply.getShopAddress())
                .shopCategory(apply.getShopCategory())
                .contactName(apply.getContactName())
                .contactPhone(apply.getContactPhone())
                .description(apply.getDescription())
                .certList(certList)
                .auditStatus(apply.getAuditStatus())
                .rejectReason(apply.getRejectReason())
                .submitTime(apply.getCreateTime() == null ? null : apply.getCreateTime().format(DT_FORMAT))
                .merchantUserId(merchant == null ? null : merchant.getId())
                .merchantNickname(merchant == null ? null : merchant.getNickname())
                .merchantPhone(merchant == null ? null : PhoneMaskUtil.mask(merchant.getPhone()))
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AuditResultVO approveApply(Long applyId, Long operatorId) {
        MerchantApply apply = requireApply(applyId);
        // 状态校验（GO-06）：仅 PENDING 可通过
        if (!AuditConstant.STATUS_PENDING.equals(apply.getAuditStatus())) {
            throw new BizException(ResultCode.AUDIT_STATUS_ERROR);
        }
        // 创建店铺（初始休息中、启用的审核通过态）
        Shop shop = new Shop();
        shop.setMerchantUserId(apply.getMerchantUserId());
        shop.setName(apply.getShopName());
        shop.setAddress(apply.getShopAddress());
        shop.setCategory(apply.getShopCategory());
        shop.setContactPhone(apply.getContactPhone());
        shop.setDescription(apply.getDescription());
        shop.setMinPrice(0L);
        shop.setDeliveryFee(0L);
        shop.setEstimatedDeliveryMin(30);
        shop.setBusinessStatus(0);
        shop.setAuditStatus(AuditConstant.STATUS_APPROVED);
        shop.setStatus(1);
        shop.setMonthSales(0);
        shop.setOverallRating(new BigDecimal("5.0"));
        // 生效资质取自申请时提交的图片
        List<MerchantCert> certs = certMapper.selectList(new LambdaQueryWrapper<MerchantCert>()
                .eq(MerchantCert::getApplyId, applyId));
        for (MerchantCert cert : certs) {
            if (AuditConstant.CERT_LICENSE.equals(cert.getCertType())) {
                shop.setLicenseUrl(cert.getCertUrl());
            } else if (AuditConstant.CERT_FOOD.equals(cert.getCertType())) {
                shop.setFoodCertUrl(cert.getCertUrl());
            }
        }
        shopMapper.insert(shop);
        // 申请状态流转 + 写审核记录（D-10，永不删除）
        apply.setAuditStatus(AuditConstant.STATUS_APPROVED);
        applyMapper.updateById(apply);
        insertRecord(AuditConstant.TARGET_SHOP_APPLY, applyId, operatorId,
                AuditConstant.ACTION_APPROVE, null);
        return AuditResultVO.builder().shopId(shop.getId())
                .auditStatus(AuditConstant.STATUS_APPROVED).build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AuditResultVO rejectApply(Long applyId, Long operatorId, String reason) {
        MerchantApply apply = requireApply(applyId);
        if (!AuditConstant.STATUS_PENDING.equals(apply.getAuditStatus())) {
            throw new BizException(ResultCode.AUDIT_STATUS_ERROR);
        }
        apply.setAuditStatus(AuditConstant.STATUS_REJECTED);
        apply.setRejectReason(reason);
        applyMapper.updateById(apply);
        insertRecord(AuditConstant.TARGET_SHOP_APPLY, applyId, operatorId,
                AuditConstant.ACTION_REJECT, reason);
        return AuditResultVO.builder().auditStatus(AuditConstant.STATUS_REJECTED)
                .rejectReason(reason).build();
    }

    @Override
    public PageResult<ShopReviewVO> pageShopReview(String auditStatus, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(Math.min(size, MAX_SIZE), 1), MAX_SIZE);
        String status = StringUtils.hasText(auditStatus) ? auditStatus : AuditConstant.STATUS_PENDING_REVIEW;
        LambdaQueryWrapper<Shop> wrapper = new LambdaQueryWrapper<Shop>()
                .eq(Shop::getAuditStatus, status)
                .orderByDesc(Shop::getUpdateTime);
        Page<Shop> p = shopMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        List<ShopReviewVO> records = p.getRecords().stream()
                .map(s -> {
                    ShopReviewVO vo = new ShopReviewVO();
                    vo.setId(s.getId());
                    vo.setName(s.getName());
                    vo.setCategory(s.getCategory());
                    vo.setAuditStatus(s.getAuditStatus());
                    vo.setLicenseUrl(s.getLicenseUrl());
                    vo.setFoodCertUrl(s.getFoodCertUrl());
                    vo.setPendingLicenseUrl(s.getPendingLicenseUrl());
                    vo.setPendingFoodCertUrl(s.getPendingFoodCertUrl());
                    vo.setPendingRemark(s.getPendingRemark());
                    vo.setPendingAttach(s.getPendingAttach());
                    vo.setSubmitTime(s.getUpdateTime() == null ? null : s.getUpdateTime().format(DT_FORMAT));
                    return vo;
                })
                .collect(Collectors.toList());
        return new PageResult<>(p.getTotal(), safePage, safeSize, records);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AuditResultVO approveShop(Long shopId, Long operatorId) {
        Shop shop = requireShop(shopId);
        if (!AuditConstant.STATUS_PENDING_REVIEW.equals(shop.getAuditStatus())) {
            throw new BizException(ResultCode.AUDIT_STATUS_ERROR);
        }
        // 待复核新资质提升为生效资质（FR-02-05）；未提交变更的类型保留原有资质
        if (shop.getPendingLicenseUrl() != null) {
            shop.setLicenseUrl(shop.getPendingLicenseUrl());
        }
        if (shop.getPendingFoodCertUrl() != null) {
            shop.setFoodCertUrl(shop.getPendingFoodCertUrl());
        }
        shop.setPendingLicenseUrl(null);
        shop.setPendingFoodCertUrl(null);
        shop.setPendingRemark(null);
        shop.setPendingAttach(null);
        shop.setAuditStatus(AuditConstant.STATUS_APPROVED);
        shopMapper.updateById(shop);
        insertRecord(AuditConstant.TARGET_SHOP_INFO, shopId, operatorId,
                AuditConstant.ACTION_APPROVE, null);
        return AuditResultVO.builder().auditStatus(AuditConstant.STATUS_APPROVED).build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AuditResultVO rejectShop(Long shopId, Long operatorId, String reason) {
        Shop shop = requireShop(shopId);
        if (!AuditConstant.STATUS_PENDING_REVIEW.equals(shop.getAuditStatus())) {
            throw new BizException(ResultCode.AUDIT_STATUS_ERROR);
        }
        // 驳回：清空 pending，回滚 APPROVED（对外仍展示原资质）
        shop.setPendingLicenseUrl(null);
        shop.setPendingFoodCertUrl(null);
        shop.setPendingRemark(null);
        shop.setPendingAttach(null);
        shop.setAuditStatus(AuditConstant.STATUS_APPROVED);
        shopMapper.updateById(shop);
        insertRecord(AuditConstant.TARGET_SHOP_INFO, shopId, operatorId,
                AuditConstant.ACTION_REJECT, reason);
        return AuditResultVO.builder().auditStatus(AuditConstant.STATUS_APPROVED)
                .rejectReason(reason).build();
    }

    @Override
    public PageResult<AuditRecordVO> pageRecords(String targetType, Long targetId, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(Math.min(size, MAX_SIZE), 1), MAX_SIZE);
        LambdaQueryWrapper<AuditRecord> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(targetType)) {
            wrapper.eq(AuditRecord::getTargetType, targetType);
        }
        if (targetId != null) {
            wrapper.eq(AuditRecord::getTargetId, targetId);
        }
        wrapper.orderByDesc(AuditRecord::getId);
        Page<AuditRecord> p = auditRecordMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        // operatorName：join user.nickname
        Set<Long> operatorIds = p.getRecords().stream().map(AuditRecord::getOperatorId).collect(Collectors.toSet());
        Map<Long, String> nicknames = operatorIds.isEmpty() ? Collections.emptyMap()
                : userMapper.selectByIds(operatorIds).stream()
                .collect(Collectors.toMap(User::getId, User::getNickname, (a, b) -> a));
        List<AuditRecordVO> records = p.getRecords().stream()
                .map(r -> AuditRecordVO.builder()
                        .id(r.getId())
                        .targetType(r.getTargetType())
                        .targetId(r.getTargetId())
                        .action(r.getAction())
                        .operatorName(nicknames.get(r.getOperatorId()))
                        .remark(r.getRemark())
                        .auditTime(r.getCreateTime() == null ? null : r.getCreateTime().format(DT_FORMAT))
                        .build())
                .collect(Collectors.toList());
        return new PageResult<>(p.getTotal(), safePage, safeSize, records);
    }

    private void insertRecord(String targetType, Long targetId, Long operatorId, String action, String remark) {
        AuditRecord record = new AuditRecord();
        record.setTargetType(targetType);
        record.setTargetId(targetId);
        record.setOperatorId(operatorId);
        record.setAction(action);
        record.setRemark(remark);
        auditRecordMapper.insert(record);
    }

    private MerchantApply requireApply(Long applyId) {
        MerchantApply apply = applyMapper.selectById(applyId);
        if (apply == null) {
            throw new BizException(ResultCode.APPLY_NOT_FOUND);
        }
        return apply;
    }

    private Shop requireShop(Long shopId) {
        Shop shop = shopMapper.selectById(shopId);
        if (shop == null) {
            throw new BizException(ResultCode.SHOP_NOT_FOUND);
        }
        return shop;
    }
}