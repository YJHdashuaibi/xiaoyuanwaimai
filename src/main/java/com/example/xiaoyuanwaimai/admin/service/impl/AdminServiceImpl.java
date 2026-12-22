package com.example.xiaoyuanwaimai.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.xiaoyuanwaimai.admin.constant.AdminOperationConstant;
import com.example.xiaoyuanwaimai.admin.service.AdminService;
import com.example.xiaoyuanwaimai.admin.vo.AdminOrderListVO;
import com.example.xiaoyuanwaimai.admin.vo.AdminShopListVO;
import com.example.xiaoyuanwaimai.admin.vo.AdminUserListVO;
import com.example.xiaoyuanwaimai.admin.vo.StatisticsOverviewVO;
import com.example.xiaoyuanwaimai.admin.vo.StatusChangeVO;
import com.example.xiaoyuanwaimai.audit.entity.AdminOperationLog;
import com.example.xiaoyuanwaimai.audit.mapper.AdminOperationLogMapper;
import com.example.xiaoyuanwaimai.common.constant.AuditConstant;
import com.example.xiaoyuanwaimai.common.constant.RoleConstant;
import com.example.xiaoyuanwaimai.common.constant.StatusConstant;
import com.example.xiaoyuanwaimai.common.exception.BizException;
import com.example.xiaoyuanwaimai.common.result.PageResult;
import com.example.xiaoyuanwaimai.common.result.ResultCode;
import com.example.xiaoyuanwaimai.common.utils.PhoneMaskUtil;
import com.example.xiaoyuanwaimai.merchant.entity.MerchantApply;
import com.example.xiaoyuanwaimai.merchant.mapper.MerchantApplyMapper;
import com.example.xiaoyuanwaimai.order.entity.Orders;
import com.example.xiaoyuanwaimai.order.mapper.OrdersMapper;
import com.example.xiaoyuanwaimai.review.constant.ComplaintStatusConstant;
import com.example.xiaoyuanwaimai.review.entity.Complaint;
import com.example.xiaoyuanwaimai.review.mapper.ComplaintMapper;
import com.example.xiaoyuanwaimai.shop.entity.Shop;
import com.example.xiaoyuanwaimai.shop.mapper.ShopMapper;
import com.example.xiaoyuanwaimai.user.entity.User;
import com.example.xiaoyuanwaimai.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 后台管理服务实现（M09，接口清单 60~65，FR-09-01~04）
 * 监管动作（封禁/停用）强制写 admin_operation_log（NFR-08）；身份一律取自 LoginUserContext（D-05）。
 * AC-10 管理员最高权限合理受限：禁止封禁/停用 ADMIN 角色账号（防止平台自锁）。
 */
@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private static final DateTimeFormatter DT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final int MAX_PAGE_SIZE = 100;

    private final UserMapper userMapper;
    private final ShopMapper shopMapper;
    private final OrdersMapper ordersMapper;
    private final MerchantApplyMapper applyMapper;
    private final ComplaintMapper complaintMapper;
    private final AdminOperationLogMapper adminOperationLogMapper;

    @Override
    @Transactional(readOnly = true)
    public PageResult<AdminUserListVO> pageUsers(String keyword, String role, Integer status, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(User::getPhone, keyword).or().like(User::getNickname, keyword));
        }
        if (StringUtils.hasText(role)) {
            wrapper.eq(User::getRole, role);
        }
        if (status != null) {
            wrapper.eq(User::getStatus, status);
        }
        wrapper.orderByDesc(User::getCreateTime).orderByDesc(User::getId);
        Page<User> p = userMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        List<AdminUserListVO> records = p.getRecords().stream()
                .map(u -> AdminUserListVO.builder()
                        .id(u.getId())
                        .phone(PhoneMaskUtil.mask(u.getPhone()))
                        .nickname(u.getNickname())
                        .role(u.getRole())
                        .status(u.getStatus())
                        .createTime(formatCreateTime(u.getCreateTime()))
                        .build())
                .collect(Collectors.toList());
        return new PageResult<>(p.getTotal(), safePage, safeSize, records);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StatusChangeVO changeUserStatus(Long operatorId, Long userId, Integer status) {
        User user = requireUser(userId);
        // AC-10 管理员合理受限：不得封禁管理员角色（含自身），防止平台失控
        if (RoleConstant.ADMIN.equals(user.getRole())) {
            throw new BizException(ResultCode.FORBIDDEN);
        }
        Integer target = status == null ? StatusConstant.DISABLED : status;
        user.setStatus(target);
        userMapper.updateById(user);
        AdminOperationLog log = buildLog(operatorId, target == StatusConstant.DISABLED
                        ? AdminOperationConstant.ACTION_DISABLE_USER
                        : AdminOperationConstant.ACTION_ENABLE_USER,
                AdminOperationConstant.TARGET_USER, userId, "用户：" + user.getNickname());
        adminOperationLogMapper.insert(log);
        return StatusChangeVO.builder().status(target).build();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<AdminShopListVO> pageShops(String keyword, String auditStatus, Integer businessStatus,
                                                 Integer status, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        LambdaQueryWrapper<Shop> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            // 店铺名 或 经营者手机号（关联 user 表，脱敏后仍可精确/前缀检索合规场景）
            wrapper.and(w -> w.like(Shop::getName, keyword)
                    .or(o -> o.apply("EXISTS (SELECT 1 FROM user u WHERE u.deleted = 0 "
                            + "AND u.id = shop.merchant_user_id AND u.phone LIKE CONCAT('%', {0}, '%'))", keyword)));
        }
        if (StringUtils.hasText(auditStatus)) {
            wrapper.eq(Shop::getAuditStatus, auditStatus);
        }
        if (businessStatus != null) {
            wrapper.eq(Shop::getBusinessStatus, businessStatus);
        }
        if (status != null) {
            wrapper.eq(Shop::getStatus, status);
        }
        wrapper.orderByDesc(Shop::getCreateTime).orderByDesc(Shop::getId);
        Page<Shop> p = shopMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        Map<Long, User> ownerMap = batchLoadOwners(p.getRecords());
        List<AdminShopListVO> records = p.getRecords().stream()
                .map(s -> {
                    User owner = ownerMap.get(s.getMerchantUserId());
                    return AdminShopListVO.builder()
                            .id(s.getId())
                            .name(s.getName())
                            .ownerPhone(owner == null ? null : PhoneMaskUtil.mask(owner.getPhone()))
                            .category(s.getCategory())
                            .minPrice(s.getMinPrice())
                            .deliveryFee(s.getDeliveryFee())
                            .auditStatus(s.getAuditStatus())
                            .businessStatus(s.getBusinessStatus())
                            .status(s.getStatus())
                            .monthSales(s.getMonthSales())
                            .overallRating(s.getOverallRating())
                            .createTime(formatCreateTime(s.getCreateTime()))
                            .build();
                })
                .collect(Collectors.toList());
        return new PageResult<>(p.getTotal(), safePage, safeSize, records);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StatusChangeVO changeShopStatus(Long operatorId, Long shopId, Integer status) {
        Shop shop = requireShop(shopId);
        Integer target = status == null ? StatusConstant.DISABLED : status;
        shop.setStatus(target);
        // 平台停用时联动强制休息（businessStatus=休息中），商家端工作台显示「已被禁用」且不可重新开始营业（FR-09-01）
        if (StatusConstant.DISABLED.equals(target)) {
            shop.setBusinessStatus(StatusConstant.DISABLED);
        }
        shopMapper.updateById(shop);
        AdminOperationLog log = buildLog(operatorId, target == StatusConstant.DISABLED
                        ? AdminOperationConstant.ACTION_DISABLE_SHOP
                        : AdminOperationConstant.ACTION_ENABLE_SHOP,
                AdminOperationConstant.TARGET_SHOP, shopId, "店铺：" + shop.getName());
        adminOperationLogMapper.insert(log);
        // 停用后学生端市场列表立即不展示且不可下单（GO-06 延伸，查询侧按 status=1 过滤）；管理端列表仍保留，可随时启用恢复
        return StatusChangeVO.builder().id(shopId).status(target).build();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<AdminOrderListVO> pageOrders(String keyword, String status, Long shopId,
                                                   String date, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        LambdaQueryWrapper<Orders> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            // 订单号 或 下单用户手机号（关联 user 表）模糊搜索（FR-09-04）
            wrapper.and(w -> w.like(Orders::getOrderNo, keyword)
                    .or(o -> o.apply("EXISTS (SELECT 1 FROM user u WHERE u.deleted = 0 "
                            + "AND u.id = orders.user_id AND u.phone LIKE CONCAT('%', {0}, '%'))", keyword)));
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(Orders::getStatus, status);
        }
        if (shopId != null) {
            wrapper.eq(Orders::getShopId, shopId);
        }
        LocalDateTime[] dayRange = parseDayRange(date);
        if (dayRange != null) {
            wrapper.ge(Orders::getCreateTime, dayRange[0]).lt(Orders::getCreateTime, dayRange[1]);
        }
        wrapper.orderByDesc(Orders::getCreateTime).orderByDesc(Orders::getId);
        Page<Orders> p = ordersMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        if (p.getRecords().isEmpty()) {
            return new PageResult<>(p.getTotal(), safePage, safeSize, List.of());
        }
        Map<Long, Shop> shopMap = p.getRecords().stream()
                .map(Orders::getShopId).distinct().collect(Collectors.toMap(
                        id -> id, id -> shopMapper.selectById(id)));
        Map<Long, User> userMap = p.getRecords().stream()
                .map(Orders::getUserId).distinct().collect(Collectors.toMap(
                        id -> id, id -> userMapper.selectById(id)));
        List<AdminOrderListVO> records = p.getRecords().stream().map(o -> {
            Shop shop = shopMap.get(o.getShopId());
            User user = userMap.get(o.getUserId());
            return AdminOrderListVO.builder()
                    .id(o.getId())
                    .orderNo(o.getOrderNo())
                    .shopId(o.getShopId())
                    .shopName(shop == null ? null : shop.getName())
                    .userPhone(user == null ? null : PhoneMaskUtil.mask(user.getPhone()))
                    .totalAmount(o.getTotalAmount())
                    .status(o.getStatus())
                    .createTime(formatCreateTime(o.getCreateTime()))
                    .build();
        }).collect(Collectors.toList());
        return new PageResult<>(p.getTotal(), safePage, safeSize, records);
    }

    @Override
    @Transactional(readOnly = true)
    public StatisticsOverviewVO overview() {
        LocalDateTime dayStart = LocalDate.now().atStartOfDay();
        Long todayOrderCount = ordersMapper.selectCount(new LambdaQueryWrapper<Orders>()
                .ge(Orders::getCreateTime, dayStart));
        Long todayAmount = ordersMapper.sumAllTodayAmount(dayStart);
        Long shopCount = shopMapper.selectCount(null);
        Long userCount = userMapper.selectCount(null);
        // 待审核 = 入驻申请 PENDING + 资质变更 PENDING_REVIEW（FR-09-03）
        Long pendingApply = applyMapper.selectCount(new LambdaQueryWrapper<MerchantApply>()
                .eq(MerchantApply::getAuditStatus, AuditConstant.STATUS_PENDING));
        Long pendingReview = shopMapper.selectCount(new LambdaQueryWrapper<Shop>()
                .eq(Shop::getAuditStatus, AuditConstant.STATUS_PENDING_REVIEW));
        Long pendingComplaint = complaintMapper.selectCount(new LambdaQueryWrapper<Complaint>()
                .eq(Complaint::getStatus, ComplaintStatusConstant.PENDING));
        return StatisticsOverviewVO.builder()
                .todayOrderCount(todayOrderCount)
                .todayAmount(todayAmount == null ? 0L : todayAmount)
                .shopCount(shopCount)
                .userCount(userCount)
                .pendingAuditCount(pendingApply + pendingReview)
                .pendingComplaintCount(pendingComplaint)
                .build();
    }

    /** 用户不存在 → 404（接口文档 §2 无专属错误码，采用通用 404 资源不存在） */
    private User requireUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ResultCode.NOT_FOUND);
        }
        return user;
    }

    /** 店铺不存在 → 1201 */
    private Shop requireShop(Long shopId) {
        Shop shop = shopMapper.selectById(shopId);
        if (shop == null) {
            throw new BizException(ResultCode.SHOP_NOT_FOUND);
        }
        return shop;
    }

    private Map<Long, User> batchLoadOwners(List<Shop> shops) {
        if (shops == null || shops.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> ids = shops.stream().map(Shop::getMerchantUserId).distinct().collect(Collectors.toList());
        return userMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
    }

    /** 解析 yyyy-MM-dd → [当日零点, 次日零点)；格式非法返回 400（AC-14） */
    private LocalDateTime[] parseDayRange(String date) {
        if (!StringUtils.hasText(date)) {
            return null;
        }
        try {
            LocalDate day = LocalDate.parse(date.trim(), DATE_FORMAT);
            return new LocalDateTime[]{day.atStartOfDay(), day.plusDays(1).atStartOfDay()};
        } catch (DateTimeParseException e) {
            throw new BizException(ResultCode.BAD_REQUEST, "date 需为 yyyy-MM-dd");
        }
    }

    private AdminOperationLog buildLog(Long operatorId, String action, String targetType,
                                       Long targetId, String detail) {
        AdminOperationLog log = new AdminOperationLog();
        log.setOperatorId(operatorId);
        log.setOperatorRole(RoleConstant.ADMIN);
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setDetail(detail);
        log.setCreateTime(LocalDateTime.now());
        return log;
    }

    private String formatCreateTime(LocalDateTime time) {
        return time == null ? null : time.format(DT_FORMAT);
    }
}