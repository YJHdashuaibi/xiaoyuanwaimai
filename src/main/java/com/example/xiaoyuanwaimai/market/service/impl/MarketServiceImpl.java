package com.example.xiaoyuanwaimai.market.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.xiaoyuanwaimai.common.constant.AuditConstant;
import com.example.xiaoyuanwaimai.common.constant.StatusConstant;
import com.example.xiaoyuanwaimai.common.exception.BizException;
import com.example.xiaoyuanwaimai.common.result.PageResult;
import com.example.xiaoyuanwaimai.common.result.ResultCode;
import com.example.xiaoyuanwaimai.common.utils.PhoneMaskUtil;
import com.example.xiaoyuanwaimai.market.service.MarketService;
import com.example.xiaoyuanwaimai.market.vo.CategoryDishesVO;
import com.example.xiaoyuanwaimai.market.vo.DishMenuVO;
import com.example.xiaoyuanwaimai.market.vo.DishSearchItemVO;
import com.example.xiaoyuanwaimai.market.vo.FeaturedDishVO;
import com.example.xiaoyuanwaimai.market.vo.ShopDetailVO;
import com.example.xiaoyuanwaimai.market.vo.ShopListItemVO;
import com.example.xiaoyuanwaimai.market.vo.ShopMenuVO;
import com.example.xiaoyuanwaimai.menu.entity.Dish;
import com.example.xiaoyuanwaimai.menu.entity.MenuCategory;
import com.example.xiaoyuanwaimai.menu.mapper.DishMapper;
import com.example.xiaoyuanwaimai.menu.mapper.MenuCategoryMapper;
import com.example.xiaoyuanwaimai.shop.entity.Shop;
import com.example.xiaoyuanwaimai.shop.mapper.ShopMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 浏览检索服务实现（M05，接口清单 34~37）
 * 统一过滤规则（GO-06/FR-03-02/03，数据库设计文档 §5.6 idx_shop_audit）：
 * 仅返回 auditStatus=APPROVED + status=启用 + businessStatus=营业中 + 当前时间在营业时段内 的店铺；
 * openTime 为空视为全天营业，跨午夜（close<open）按环形时段处理。
 */
@Service
@RequiredArgsConstructor
public class MarketServiceImpl implements MarketService {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final int MAX_SIZE = 100;

    private final ShopMapper shopMapper;
    private final DishMapper dishMapper;
    private final MenuCategoryMapper categoryMapper;

    @Override
    @Transactional(readOnly = true)
    public PageResult<ShopListItemVO> pageShops(String keyword, String category, String zone, String sort, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(Math.min(size, MAX_SIZE), 1), MAX_SIZE);
        String now = LocalTime.now().format(TIME_FORMAT);
        LambdaQueryWrapper<Shop> wrapper = new LambdaQueryWrapper<Shop>()
                .eq(Shop::getAuditStatus, AuditConstant.STATUS_APPROVED)
                .eq(Shop::getStatus, StatusConstant.ENABLED)
                .eq(Shop::getBusinessStatus, StatusConstant.ENABLED)
                .and(w -> w.isNull(Shop::getOpenTime)
                        .or(o -> o.apply("(open_time <= {0} AND close_time >= {0})", now))
                        .or(o -> o.apply("(open_time > close_time AND (open_time <= {0} OR close_time >= {0}))", now)));
        // 配送商圈：学生端定位切换后仅返回该区域可配送店铺（多区域点餐）
        if (StringUtils.hasText(zone)) {
            wrapper.eq(Shop::getZone, zone);
        }
        // 关键词：店铺名 或 该店存在匹配的菜品名（FR-05-02，join 转到 exists 子查询命中菜品所在店）
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Shop::getName, keyword)
                    .or(o -> o.apply("EXISTS (SELECT 1 FROM dish d WHERE d.deleted = 0 AND d.shop_id = shop.id "
                            + "AND d.status = {0} AND d.name LIKE CONCAT('%', {1}, '%'))",
                            StatusConstant.ENABLED, keyword)));
        }
        if (StringUtils.hasText(category)) {
            wrapper.eq(Shop::getCategory, category);
        }
        applySort(wrapper, sort);
        Page<Shop> p = shopMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        List<ShopListItemVO> records = p.getRecords().stream()
                .map(shop -> toShopListItem(shop, featuredDishesOf(shop.getId())))
                .collect(Collectors.toList());
        return new PageResult<>(p.getTotal(), safePage, safeSize, records);
    }

    /** 查询指定店铺的招牌菜 top3：仅上架菜品，按月售(降)及 id 排序截取（FR-05-01 卡面售卖内容） */
    private List<FeaturedDishVO> featuredDishesOf(Long shopId) {
        if (shopId == null) {
            return Collections.emptyList();
        }
        return dishMapper.selectList(new LambdaQueryWrapper<Dish>()
                        .eq(Dish::getShopId, shopId)
                        .eq(Dish::getStatus, StatusConstant.ENABLED)
                        .orderByDesc(Dish::getMonthSales)
                        .orderByAsc(Dish::getId)
                        .last("LIMIT 3"))
                .stream()
                .map(d -> FeaturedDishVO.builder()
                        .id(d.getId())
                        .name(d.getName())
                        .image(d.getImage())
                        .price(d.getPrice())
                        .monthSales(d.getMonthSales())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ShopDetailVO getShopDetail(Long shopId) {
        Shop shop = requireVisibleShop(shopId);
        return ShopDetailVO.builder()
                .id(shop.getId())
                .name(shop.getName())
                .logo(shop.getLogo())
                .category(shop.getCategory())
                .address(shop.getAddress())
                .contactPhone(PhoneMaskUtil.mask(shop.getContactPhone()))
                .description(shop.getDescription())
                .notices(shop.getNotices())
                .minPrice(shop.getMinPrice())
                .deliveryFee(shop.getDeliveryFee())
                .deliveryRange(shop.getDeliveryRange())
                .overallRating(shop.getOverallRating())
                .monthSales(shop.getMonthSales())
                .estimatedDeliveryMin(shop.getEstimatedDeliveryMin())
                // 资质仅在审核通过（APPROVED）时展示（FR-02-05/FR-05-05，数据库设计文档 §5.6）
                .licenseUrl(shop.getLicenseUrl())
                .foodCertUrl(shop.getFoodCertUrl())
                .businessStatus(shop.getBusinessStatus())
                .openTime(shop.getOpenTime() == null ? null : shop.getOpenTime().format(TIME_FORMAT))
                .closeTime(shop.getCloseTime() == null ? null : shop.getCloseTime().format(TIME_FORMAT))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ShopMenuVO getShopMenu(Long shopId) {
        Shop shop = requireVisibleShop(shopId);
        List<MenuCategory> categories = categoryMapper.selectList(new LambdaQueryWrapper<MenuCategory>()
                .eq(MenuCategory::getShopId, shopId)
                .orderByAsc(MenuCategory::getSortOrder)
                .orderByAsc(MenuCategory::getId));
        List<Dish> dishes = dishMapper.selectList(new LambdaQueryWrapper<Dish>()
                .eq(Dish::getShopId, shopId)
                .eq(Dish::getStatus, StatusConstant.ENABLED)
                .orderByAsc(Dish::getId));
        // 仅分类内上架菜品入组；未分类（categoryId 为空）菜品不在菜单中展示
        Map<Long, List<Dish>> dishByCategory = dishes.stream()
                .filter(d -> d.getCategoryId() != null)
                .collect(Collectors.groupingBy(Dish::getCategoryId));
        List<CategoryDishesVO> categoryVO = categories.stream()
                .map(c -> CategoryDishesVO.builder()
                        .id(c.getId())
                        .name(c.getName())
                        .dishes(dishByCategory.getOrDefault(c.getId(), Collections.emptyList()).stream()
                                .map(this::toDishMenuVO)
                                .collect(Collectors.toList()))
                        .build())
                .collect(Collectors.toList());
        return ShopMenuVO.builder()
                .shopId(shop.getId())
                .shopName(shop.getName())
                .categories(categoryVO)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<DishSearchItemVO> searchDishes(String keyword, int page, int size) {
        // 关键词必填（接口设计文档 §4.8，FR-05-02）
        if (!StringUtils.hasText(keyword)) {
            throw new BizException(ResultCode.BAD_REQUEST, "菜品搜索关键词不能为空");
        }
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(Math.min(size, MAX_SIZE), 1), MAX_SIZE);
        String now = LocalTime.now().format(TIME_FORMAT);
        // 过滤规则同商家列表：仅返回营业中店铺的在架菜品（接口设计文档 §4.8）
        LambdaQueryWrapper<Dish> wrapper = new LambdaQueryWrapper<Dish>()
                .eq(Dish::getStatus, StatusConstant.ENABLED)
                .like(Dish::getName, keyword)
                .apply("EXISTS (SELECT 1 FROM shop s WHERE s.deleted = 0 AND s.id = dish.shop_id "
                                + "AND s.audit_status = {0} AND s.status = {1} AND s.business_status = {1} "
                                + "AND (s.open_time IS NULL OR (s.open_time <= {2} AND s.close_time >= {2}) "
                                + "OR (s.open_time > s.close_time AND (s.open_time <= {2} OR s.close_time >= {2}))))",
                        AuditConstant.STATUS_APPROVED, StatusConstant.ENABLED, now)
                .orderByAsc(Dish::getId);
        Page<Dish> p = dishMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        List<Long> shopIds = p.getRecords().stream().map(Dish::getShopId).distinct().collect(Collectors.toList());
        Map<Long, Shop> shopMap = shopIds.isEmpty() ? Collections.emptyMap()
                : shopMapper.selectByIds(shopIds).stream()
                        .collect(Collectors.toMap(Shop::getId, Function.identity()));
        List<DishSearchItemVO> records = p.getRecords().stream()
                .map(d -> {
                    Shop shop = shopMap.get(d.getShopId());
                    return DishSearchItemVO.builder()
                            .id(d.getId())
                            .name(d.getName())
                            .image(d.getImage())
                            .price(d.getPrice())
                            .tag(d.getTag())
                            .monthSales(d.getMonthSales())
                            .shopId(d.getShopId())
                            .shopName(shop == null ? null : shop.getName())
                            .shopLogo(shop == null ? null : shop.getLogo())
                            .build();
                })
                .collect(Collectors.toList());
        return new PageResult<>(p.getTotal(), safePage, safeSize, records);
    }

    // ==================== 辅助 ====================

    private ShopListItemVO toShopListItem(Shop s, List<FeaturedDishVO> featured) {
        return ShopListItemVO.builder()
                .id(s.getId())
                .name(s.getName())
                .logo(s.getLogo())
                .category(s.getCategory())
                .zone(s.getZone())
                .minPrice(s.getMinPrice())
                .deliveryFee(s.getDeliveryFee())
                .overallRating(s.getOverallRating())
                .monthSales(s.getMonthSales())
                .estimatedDeliveryMin(s.getEstimatedDeliveryMin())
                .notices(s.getNotices())
                .featuredDishes(featured)
                .openTime(s.getOpenTime() == null ? null : s.getOpenTime().format(TIME_FORMAT))
                .closeTime(s.getCloseTime() == null ? null : s.getCloseTime().format(TIME_FORMAT))
                .build();
    }

    private DishMenuVO toDishMenuVO(Dish d) {
        // stockStatus：1=可售 0=售罄/限售（stock=0），stock 为空视为不限购
        Integer stockStatus = (d.getStock() == null || d.getStock() > 0) ? StatusConstant.ENABLED : StatusConstant.DISABLED;
        return DishMenuVO.builder()
                .id(d.getId())
                .name(d.getName())
                .image(d.getImage())
                .price(d.getPrice())
                .tag(d.getTag())
                .monthSales(d.getMonthSales())
                .stockStatus(stockStatus)
                .build();
    }

    /** 排序约定（接口设计文档 §4.8）：default 综合（月售+评分）、rating 评分、sales 销量 */
    private void applySort(LambdaQueryWrapper<Shop> wrapper, String sort) {
        if ("rating".equals(sort)) {
            wrapper.orderByDesc(Shop::getOverallRating).orderByDesc(Shop::getMonthSales).orderByAsc(Shop::getId);
            return;
        }
        if ("sales".equals(sort)) {
            wrapper.orderByDesc(Shop::getMonthSales).orderByDesc(Shop::getOverallRating).orderByAsc(Shop::getId);
            return;
        }
        wrapper.orderByDesc(Shop::getMonthSales).orderByDesc(Shop::getOverallRating).orderByAsc(Shop::getId);
    }

    /** 商家在浏览端可见：APPROVED + 启用 + 营业中 + 当前营业时段；否则按不存在处理（1201） */
    private Shop requireVisibleShop(Long shopId) {
        Shop shop = shopMapper.selectById(shopId);
        boolean visible = shop != null
                && AuditConstant.STATUS_APPROVED.equals(shop.getAuditStatus())
                && StatusConstant.ENABLED.equals(shop.getStatus())
                && StatusConstant.ENABLED.equals(shop.getBusinessStatus())
                && withinOpenHours(shop);
        if (!visible) {
            throw new BizException(ResultCode.SHOP_NOT_FOUND);
        }
        return shop;
    }

    /** 当前时间是否在营业时段内：openTime 为空=全天；跨午夜（close<open）按环形时段处理 */
    private boolean withinOpenHours(Shop shop) {
        if (shop.getOpenTime() == null) {
            return true;
        }
        LocalTime now = LocalTime.now();
        LocalTime open = shop.getOpenTime();
        LocalTime close = shop.getCloseTime() == null ? open : shop.getCloseTime();
        if (open.isAfter(close)) {
            return !now.isBefore(open) || !now.isAfter(close);
        }
        return !now.isBefore(open) && !now.isAfter(close);
    }
}