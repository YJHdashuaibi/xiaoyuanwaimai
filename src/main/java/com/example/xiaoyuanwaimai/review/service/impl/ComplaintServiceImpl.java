package com.example.xiaoyuanwaimai.review.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.xiaoyuanwaimai.audit.entity.AdminOperationLog;
import com.example.xiaoyuanwaimai.audit.mapper.AdminOperationLogMapper;
import com.example.xiaoyuanwaimai.common.constant.RoleConstant;
import com.example.xiaoyuanwaimai.common.constant.StatusConstant;
import com.example.xiaoyuanwaimai.common.exception.BizException;
import com.example.xiaoyuanwaimai.common.result.PageResult;
import com.example.xiaoyuanwaimai.common.result.ResultCode;
import com.example.xiaoyuanwaimai.common.utils.PhoneMaskUtil;
import com.example.xiaoyuanwaimai.order.entity.Orders;
import com.example.xiaoyuanwaimai.order.mapper.OrdersMapper;
import com.example.xiaoyuanwaimai.review.constant.ComplaintActionConstant;
import com.example.xiaoyuanwaimai.review.constant.ComplaintReasonConstant;
import com.example.xiaoyuanwaimai.review.constant.ComplaintStatusConstant;
import com.example.xiaoyuanwaimai.review.dto.HandleComplaintForm;
import com.example.xiaoyuanwaimai.review.dto.SubmitComplaintForm;
import com.example.xiaoyuanwaimai.review.entity.Complaint;
import com.example.xiaoyuanwaimai.review.mapper.ComplaintMapper;
import com.example.xiaoyuanwaimai.review.service.ComplaintService;
import com.example.xiaoyuanwaimai.review.vo.AdminComplaintListVO;
import com.example.xiaoyuanwaimai.review.vo.ComplaintHandleVO;
import com.example.xiaoyuanwaimai.review.vo.ComplaintSubmitVO;
import com.example.xiaoyuanwaimai.review.vo.MyComplaintVO;
import com.example.xiaoyuanwaimai.shop.entity.Shop;
import com.example.xiaoyuanwaimai.shop.mapper.ShopMapper;
import com.example.xiaoyuanwaimai.user.entity.User;
import com.example.xiaoyuanwaimai.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 投诉服务实现（M08/M09，接口清单 56~59）
 * 提交校验：店铺存在(1201) → 原因类型合法 → 关联订单归属本人(1505，AC-10 防水平越权)；
 * 处理校验：投诉存在(1701) → 仅 PENDING 可处理(1702 重复处理)，
 * OFF_SHELF 联动下架店铺并写 admin_operation_log（NFR-08）
 */
@Service
@RequiredArgsConstructor
public class ComplaintServiceImpl implements ComplaintService {

    private static final DateTimeFormatter DT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    /** 分页每页上限（接口设计文档 §1.4） */
    private static final int MAX_PAGE_SIZE = 100;

    /** 投诉编号前缀（参照支付流水号 PAY 风格，uk_complaint_no 唯一） */
    private static final String NO_PREFIX = "CP";

    private static final Set<String> REASON_TYPES = Set.of(
            ComplaintReasonConstant.FOOD_SAFETY,
            ComplaintReasonConstant.SERVICE,
            ComplaintReasonConstant.DELIVERY,
            ComplaintReasonConstant.PRICE,
            ComplaintReasonConstant.OTHER);

    private static final Set<String> ACTIONS = Set.of(
            ComplaintActionConstant.NONE,
            ComplaintActionConstant.WARN,
            ComplaintActionConstant.OFF_SHELF);

    private final ComplaintMapper complaintMapper;
    private final OrdersMapper ordersMapper;
    private final ShopMapper shopMapper;
    private final UserMapper userMapper;
    private final AdminOperationLogMapper adminOperationLogMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ComplaintSubmitVO submitComplaint(Long userId, SubmitComplaintForm form) {
        // 1. 被投诉店铺必须存在（1201，FR-08-02）
        Shop shop = shopMapper.selectById(form.getShopId());
        if (shop == null) {
            throw new BizException(ResultCode.SHOP_NOT_FOUND);
        }
        // 2. 原因类型必须合法
        if (!REASON_TYPES.contains(form.getReasonType())) {
            throw new BizException(ResultCode.BAD_REQUEST);
        }
        // 3. 可选关联订单：存在且属于本人（1501/1505，防恶意关联他人订单）
        if (form.getOrderId() != null) {
            Orders order = ordersMapper.selectById(form.getOrderId());
            if (order == null) {
                throw new BizException(ResultCode.ORDER_NOT_FOUND);
            }
            if (!order.getUserId().equals(userId)) {
                throw new BizException(ResultCode.ORDER_NO_PERMISSION);
            }
        }
        // 4. 生成投诉编号与状态（PENDING 待处理）
        String complaintNo = NO_PREFIX + LocalDateTime.now().format(NO_FORMAT)
                + String.format("%05d", ThreadLocalRandom.current().nextInt(100000));
        Complaint complaint = new Complaint();
        complaint.setComplaintNo(complaintNo);
        complaint.setUserId(userId);
        complaint.setOrderId(form.getOrderId());
        complaint.setShopId(form.getShopId());
        complaint.setReasonType(form.getReasonType());
        complaint.setContent(form.getContent());
        complaint.setImages(joinImages(form.getImages()));
        complaint.setStatus(ComplaintStatusConstant.PENDING);
        complaint.setCreateTime(LocalDateTime.now());
        complaint.setUpdateTime(LocalDateTime.now());
        try {
            complaintMapper.insert(complaint);
        } catch (DuplicateKeyException e) {
            // 并发撞号：uk_complaint_no 兜底，随机段重试一次
            complaint.setId(null);
            complaint.setComplaintNo(NO_PREFIX + LocalDateTime.now().format(NO_FORMAT)
                    + String.format("%05d", ThreadLocalRandom.current().nextInt(100000)));
            complaintMapper.insert(complaint);
        }
        // 5. 响应：id + complaintNo + status（接口清单 56）
        return ComplaintSubmitVO.builder()
                .id(complaint.getId())
                .complaintNo(complaint.getComplaintNo())
                .status(ComplaintStatusConstant.PENDING)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<MyComplaintVO> pageMine(Long userId, String status, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        LambdaQueryWrapper<Complaint> wrapper = new LambdaQueryWrapper<Complaint>()
                .eq(Complaint::getUserId, userId);
        if (StringUtils.hasText(status)) {
            wrapper.eq(Complaint::getStatus, status);
        }
        wrapper.orderByDesc(Complaint::getCreateTime).orderByDesc(Complaint::getId);
        Page<Complaint> p = complaintMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        if (p.getRecords().isEmpty()) {
            return new PageResult<>(p.getTotal(), safePage, safeSize, List.of());
        }
        Map<Long, Shop> shopMap = batchLoadShop(p.getRecords().stream()
                .map(Complaint::getShopId).collect(Collectors.toList()));
        List<MyComplaintVO> records = p.getRecords().stream().map(c -> {
            Shop shop = shopMap.get(c.getShopId());
            return MyComplaintVO.builder()
                    .id(c.getId())
                    .complaintNo(c.getComplaintNo())
                    .shopId(c.getShopId())
                    .shopName(shop == null ? null : shop.getName())
                    .reasonType(c.getReasonType())
                    .content(c.getContent())
                    .status(c.getStatus())
                    .handleResult(c.getResult())
                    .handleTime(c.getHandleTime() == null ? null : c.getHandleTime().format(DT_FORMAT))
                    .createTime(c.getCreateTime() == null ? null : c.getCreateTime().format(DT_FORMAT))
                    .build();
        }).collect(Collectors.toList());
        return new PageResult<>(p.getTotal(), safePage, safeSize, records);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<AdminComplaintListVO> pageAdmin(String status, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        // 默认返回 PENDING 未处理队列（接口设计文档 §4.12）
        String safeStatus = StringUtils.hasText(status) ? status : ComplaintStatusConstant.PENDING;
        LambdaQueryWrapper<Complaint> wrapper = new LambdaQueryWrapper<Complaint>()
                .eq(Complaint::getStatus, safeStatus)
                .orderByDesc(Complaint::getCreateTime)
                .orderByDesc(Complaint::getId);
        Page<Complaint> p = complaintMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        if (p.getRecords().isEmpty()) {
            return new PageResult<>(p.getTotal(), safePage, safeSize, List.of());
        }
        Map<Long, Shop> shopMap = batchLoadShop(p.getRecords().stream()
                .map(Complaint::getShopId).collect(Collectors.toList()));
        Map<Long, User> userMap = batchLoadUser(p.getRecords().stream()
                .map(Complaint::getUserId).collect(Collectors.toList()));
        List<AdminComplaintListVO> records = p.getRecords().stream().map(c -> {
            Shop shop = shopMap.get(c.getShopId());
            User user = userMap.get(c.getUserId());
            return AdminComplaintListVO.builder()
                    .id(c.getId())
                    .complaintNo(c.getComplaintNo())
                    .shopId(c.getShopId())
                    .shopName(shop == null ? null : shop.getName())
                    .userPhone(user == null ? null : PhoneMaskUtil.mask(user.getPhone()))
                    .reasonType(c.getReasonType())
                    .content(c.getContent())
                    .images(splitImages(c.getImages()))
                    .status(c.getStatus())
                    .createTime(c.getCreateTime() == null ? null : c.getCreateTime().format(DT_FORMAT))
                    .build();
        }).collect(Collectors.toList());
        return new PageResult<>(p.getTotal(), safePage, safeSize, records);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ComplaintHandleVO handle(Long adminUserId, Long complaintId, HandleComplaintForm form) {
        // 1. 投诉不存在 → 1701
        Complaint complaint = complaintMapper.selectById(complaintId);
        if (complaint == null) {
            throw new BizException(ResultCode.COMPLAINT_NOT_FOUND);
        }
        // 2. 仅 PENDING 可处理，重复处理 → 1702（FR-08-03）
        if (!ComplaintStatusConstant.PENDING.equals(complaint.getStatus())) {
            throw new BizException(ResultCode.COMPLAINT_STATUS_ERROR);
        }
        String action = StringUtils.hasText(form.getAction()) ? form.getAction() : ComplaintActionConstant.NONE;
        if (!ACTIONS.contains(action)) {
            throw new BizException(ResultCode.BAD_REQUEST);
        }
        // 3. 更新为已处理（RESOLVED）
        LocalDateTime handleTime = LocalDateTime.now();
        complaint.setStatus(ComplaintStatusConstant.RESOLVED);
        complaint.setResult(form.getResult());
        complaint.setHandlerId(adminUserId);
        complaint.setHandleTime(handleTime);
        complaint.setUpdateTime(handleTime);
        complaintMapper.updateById(complaint);
        // 4. OFF_SHELF：店铺置为停用并记操作日志（NFR-08）
        if (ComplaintActionConstant.OFF_SHELF.equals(action)) {
            shopMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Shop>()
                    .eq(Shop::getId, complaint.getShopId())
                    .set(Shop::getStatus, StatusConstant.DISABLED)
                    .set(Shop::getUpdateTime, handleTime));
            AdminOperationLog log = new AdminOperationLog();
            log.setOperatorId(adminUserId);
            log.setOperatorRole(RoleConstant.ADMIN);
            log.setAction("DISABLE_SHOP");
            log.setTargetType("SHOP");
            log.setTargetId(complaint.getShopId());
            log.setDetail("投诉处理下架：" + form.getResult());
            log.setCreateTime(handleTime);
            adminOperationLogMapper.insert(log);
        }
        // 5. 响应：status + handleTime（接口清单 59）
        return ComplaintHandleVO.builder()
                .status(ComplaintStatusConstant.RESOLVED)
                .handleTime(handleTime.format(DT_FORMAT))
                .build();
    }

    private Map<Long, Shop> batchLoadShop(List<Long> shopIds) {
        if (shopIds == null || shopIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return shopMapper.selectBatchIds(shopIds.stream().distinct().collect(Collectors.toList())).stream()
                .collect(Collectors.toMap(Shop::getId, Function.identity()));
    }

    private Map<Long, User> batchLoadUser(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return userMapper.selectBatchIds(userIds.stream().distinct().collect(Collectors.toList())).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
    }

    private String joinImages(List<String> images) {
        if (images == null || images.isEmpty()) {
            return null;
        }
        return images.stream().filter(StringUtils::hasText).collect(Collectors.joining(","));
    }

    private List<String> splitImages(String images) {
        if (!StringUtils.hasText(images)) {
            return Collections.emptyList();
        }
        return Arrays.stream(images.split(","))
                .filter(StringUtils::hasText)
                .collect(Collectors.toList());
    }
}