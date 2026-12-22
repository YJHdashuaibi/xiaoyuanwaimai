package com.example.xiaoyuanwaimai.merchant.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.xiaoyuanwaimai.audit.entity.AuditRecord;
import com.example.xiaoyuanwaimai.audit.mapper.AuditRecordMapper;
import com.example.xiaoyuanwaimai.audit.vo.AuditRecordVO;
import com.example.xiaoyuanwaimai.common.constant.AuditConstant;
import com.example.xiaoyuanwaimai.common.exception.BizException;
import com.example.xiaoyuanwaimai.common.result.ResultCode;
import com.example.xiaoyuanwaimai.common.utils.PhoneMaskUtil;
import com.example.xiaoyuanwaimai.merchant.dto.MerchantApplyForm;
import com.example.xiaoyuanwaimai.merchant.entity.MerchantApply;
import com.example.xiaoyuanwaimai.merchant.entity.MerchantCert;
import com.example.xiaoyuanwaimai.merchant.mapper.MerchantApplyMapper;
import com.example.xiaoyuanwaimai.merchant.mapper.MerchantCertMapper;
import com.example.xiaoyuanwaimai.merchant.service.MerchantApplyService;
import com.example.xiaoyuanwaimai.merchant.vo.ApplyStatusVO;
import com.example.xiaoyuanwaimai.merchant.vo.ApplyDetailVO;
import com.example.xiaoyuanwaimai.merchant.vo.CertVO;
import com.example.xiaoyuanwaimai.merchant.vo.MerchantApplyVO;
import com.example.xiaoyuanwaimai.shop.entity.Shop;
import com.example.xiaoyuanwaimai.shop.mapper.ShopMapper;
import com.example.xiaoyuanwaimai.thirdparty.storage.FileStorage;
import com.example.xiaoyuanwaimai.user.entity.User;
import com.example.xiaoyuanwaimai.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 商家入驻申请服务实现（M02）
 */
@Service
@RequiredArgsConstructor
public class MerchantApplyServiceImpl implements MerchantApplyService {

    private static final DateTimeFormatter DT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final MerchantApplyMapper applyMapper;
    private final MerchantCertMapper certMapper;
    private final ShopMapper shopMapper;
    private final AuditRecordMapper auditRecordMapper;
    private final UserMapper userMapper;
    private final FileStorage fileStorage;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantApplyVO apply(Long merchantUserId, MerchantApplyForm request,
                                 List<String> certTypes, List<MultipartFile> certFiles) {
        // 1. 在途申请幂等（FR-02-01，1104）
        Long pending = applyMapper.selectCount(new LambdaQueryWrapper<MerchantApply>()
                .eq(MerchantApply::getMerchantUserId, merchantUserId)
                .eq(MerchantApply::getAuditStatus, AuditConstant.STATUS_PENDING));
        if (pending != null && pending > 0) {
            throw new BizException(ResultCode.APPLY_IN_PROGRESS);
        }
        // 2. 分类合法性（FR-02-01）
        Set<String> categories = Set.of(AuditConstant.CATEGORY_FAST_FOOD, AuditConstant.CATEGORY_DRINK,
                AuditConstant.CATEGORY_MEAL, AuditConstant.CATEGORY_FRUIT, AuditConstant.CATEGORY_OTHER);
        if (!categories.contains(request.getShopCategory())) {
            throw new BizException(ResultCode.BAD_REQUEST, "店铺分类枚举非法");
        }
        // 3. 资质列表校验：至少一份、类型唯一、且与文件一一对应
        if (certTypes == null || certFiles == null
                || certTypes.isEmpty() || certTypes.size() != certFiles.size()) {
            throw new BizException(ResultCode.BAD_REQUEST, "资质图片与类型必须一一对应");
        }
        Map<String, Integer> typeCount = certTypes.stream().collect(Collectors.toMap(Function.identity(), c -> 1, Integer::sum));
        if (typeCount.containsKey("") || typeCount.size() != certTypes.size()) {
            throw new BizException(ResultCode.BAD_REQUEST, "资质类型重复或非法");
        }
        // 4. 生成申请编号 AP+yyyyMMdd+5位序号
        String applyNo = genApplyNo();
        // 5. 写入申请表
        MerchantApply apply = new MerchantApply();
        apply.setApplyNo(applyNo);
        apply.setMerchantUserId(merchantUserId);
        apply.setShopName(request.getShopName());
        apply.setShopAddress(request.getShopAddress());
        apply.setShopCategory(request.getShopCategory());
        apply.setContactName(request.getContactName());
        apply.setContactPhone(request.getContactPhone());
        apply.setDescription(request.getDescription());
        apply.setAuditStatus(AuditConstant.STATUS_PENDING);
        applyMapper.insert(apply);
        // 6. 保存资质图片并写入资质表（D-14）
        for (int i = 0; i < certTypes.size(); i++) {
            String certType = certTypes.get(i);
            String filename = fileNameOf(certType);
            if (filename == null) {
                throw new BizException(ResultCode.BAD_REQUEST, "资质类型仅支持 LICENSE/FOOD_CERT");
            }
            String url = fileStorage.save(certFiles.get(i), "apply/" + applyNo, filename);
            MerchantCert cert = new MerchantCert();
            cert.setApplyId(apply.getId());
            cert.setCertType(certType);
            cert.setCertUrl(url);
            certMapper.insert(cert);
        }
        // 7. 返回提交结果
        return MerchantApplyVO.builder()
                .id(apply.getId())
                .applyNo(applyNo)
                .auditStatus(apply.getAuditStatus())
                .submitTime(apply.getCreateTime() == null ? null : apply.getCreateTime().format(DT_FORMAT))
                .build();
    }

    @Override
    public ApplyStatusVO getStatus(Long merchantUserId) {
        // 最近一次申请（数据隔离：本人）
        MerchantApply latest = applyMapper.selectOne(new LambdaQueryWrapper<MerchantApply>()
                .eq(MerchantApply::getMerchantUserId, merchantUserId)
                .orderByDesc(MerchantApply::getId)
                .last("LIMIT 1"));
        Long hasShopCount = shopMapper.selectCount(new LambdaQueryWrapper<Shop>()
                .eq(Shop::getMerchantUserId, merchantUserId));
        boolean hasShop = hasShopCount != null && hasShopCount > 0;
        if (latest == null) {
            return ApplyStatusVO.builder().latestApplyId(null).applyNo(null).auditStatus(null)
                    .rejectReason(null).hasShop(hasShop).build();
        }
        return ApplyStatusVO.builder()
                .latestApplyId(latest.getId())
                .applyNo(latest.getApplyNo())
                .auditStatus(latest.getAuditStatus())
                .rejectReason(latest.getRejectReason())
                .hasShop(hasShop)
                .build();
    }

    @Override
    public ApplyDetailVO getDetail(Long merchantUserId, Long applyId) {
        // 数据隔离（AC-10 防水平越权：仅本人可查）
        MerchantApply apply = applyMapper.selectOne(new LambdaQueryWrapper<MerchantApply>()
                .eq(MerchantApply::getId, applyId)
                .eq(MerchantApply::getMerchantUserId, merchantUserId));
        if (apply == null) {
            throw new BizException(ResultCode.APPLY_NOT_FOUND);
        }
        List<MerchantCert> certs = certMapper.selectList(new LambdaQueryWrapper<MerchantCert>()
                .eq(MerchantCert::getApplyId, applyId));
        List<CertVO> certList = certs.stream()
                .map(c -> CertVO.builder().certType(c.getCertType()).url(c.getCertUrl()).build())
                .collect(Collectors.toList());
        return ApplyDetailVO.builder()
                .id(apply.getId())
                .applyNo(apply.getApplyNo())
                .shopName(apply.getShopName())
                .shopAddress(apply.getShopAddress())
                .shopCategory(apply.getShopCategory())
                .contactName(apply.getContactName())
                .contactPhone(PhoneMaskUtil.mask(apply.getContactPhone()))
                .description(apply.getDescription())
                .certList(certList)
                .auditStatus(apply.getAuditStatus())
                .rejectReason(apply.getRejectReason())
                .submitTime(apply.getCreateTime() == null ? null : apply.getCreateTime().format(DT_FORMAT))
                .auditRecords(buildAuditRecords(applyId))
                .build();
    }

    /** 按资质类型映射语义化文件名（与接口文档 URL 示例对齐） */
    private String fileNameOf(String certType) {
        if (AuditConstant.CERT_LICENSE.equals(certType)) {
            return "business_license.png";
        }
        if (AuditConstant.CERT_FOOD.equals(certType)) {
            return "food_cert.png";
        }
        return null;
    }

    /** 生成申请编号：AP + yyyyMMdd + 5位序号（synchronized 防并发重复，uk_apply_no 兜底） */
    private synchronized String genApplyNo() {
        String prefix = "AP" + LocalDate.now().format(NO_FORMAT);
        Long count = applyMapper.selectCount(new LambdaQueryWrapper<MerchantApply>()
                .likeRight(MerchantApply::getApplyNo, prefix));
        int seq = (count == null ? 0 : count.intValue()) + 1;
        return String.format("%s%05d", prefix, seq);
    }

    /** 组装某申请的审核记录（operatorName join user.nickname，倒序） */
    private List<AuditRecordVO> buildAuditRecords(Long applyId) {
        List<AuditRecord> records = auditRecordMapper.selectList(new LambdaQueryWrapper<AuditRecord>()
                .eq(AuditRecord::getTargetType, AuditConstant.TARGET_SHOP_APPLY)
                .eq(AuditRecord::getTargetId, applyId)
                .orderByDesc(AuditRecord::getId));
        if (records.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> operatorIds = records.stream().map(AuditRecord::getOperatorId).collect(Collectors.toSet());
        Map<Long, String> nicknames = userMapper.selectByIds(operatorIds).stream()
                .collect(Collectors.toMap(User::getId, User::getNickname));
        return records.stream().map(r -> AuditRecordVO.builder()
                        .id(r.getId())
                        .targetType(r.getTargetType())
                        .targetId(r.getTargetId())
                        .action(r.getAction())
                        .operatorName(nicknames.getOrDefault(r.getOperatorId(), null))
                        .remark(r.getRemark())
                        .auditTime(r.getCreateTime() == null ? null : r.getCreateTime().format(DT_FORMAT))
                        .build())
                .collect(Collectors.toList());
    }
}