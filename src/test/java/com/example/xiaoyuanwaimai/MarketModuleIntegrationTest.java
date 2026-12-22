package com.example.xiaoyuanwaimai;

import com.example.xiaoyuanwaimai.shop.entity.Shop;
import com.example.xiaoyuanwaimai.shop.mapper.ShopMapper;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 阶段 5 集成测试：M05 浏览检索（接口清单 34~37）。
 * 覆盖：商店明单/详情/菜单/菜品搜索、关键词/分类/排序、营业状态与营业时段过滤（GO-06）、
 * PENDING_REVIEW 与停用店铺不展示、未上架菜品过滤、售罄标记、手机号脱敏、未登录 401。
 * @Transactional：测试事务整体回滚，不污染 data.sql 样例数据。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MarketModuleIntegrationTest {

    private static final String ADMIN_PHONE = "13800000001";
    private static final String ADMIN_PWD = "123456";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ShopMapper shopMapper;

    /** 闭环：两店入驻审核 → A 店营业中并配菜、B 店休息中 → 学生端列表/详情/菜单/搜索全部正确 */
    @Test
    void marketBrowseLifecycle() throws Exception {
        String tokenA = registerMerchantToken("19977770001");
        String tokenB = registerMerchantToken("19977770002");
        String adminToken = adminToken();
        approveForBoth(tokenA, tokenB, adminToken);

        // A 店设为营业中 + 档案完善（logo/起送价/配送费）
        mockMvc.perform(put("/api/merchant/shop/business-status")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"businessStatus\": 1}"))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/merchant/shop")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"logo": "/uploads/shop/logo_a.png", "minPrice": 1500, "deliveryFee": 200}
                                """))
                .andExpect(status().isOk());
        // B 店保持休息中（businessStatus=0）

        // A 店建 2 个分类 + 2 个菜品（其一库存 0），B 店建菜品但不营业
        long catId1 = createCategory(tokenA, "招牌主食", 0);
        long dish1 = createDish(tokenA, catId1, "黄焖鸡米饭", 1800, 100, "微辣");
        long catId2 = createCategory(tokenA, "汤类", 1);
        long dish2 = createDish(tokenA, catId2, "老火汤", 800, 0, "清淡");
        long catB = createCategory(tokenB, "烧烤", 0);
        createDish(tokenB, catB, "烤串", 500, 50, "孜然");

        String studentToken = registerStudentToken("19977770003");

        // 1. 商家列表（34）：仅营业中、审核通过、启用的店铺 → A 店在列（样例数据 3 店为开放店铺，不冲突）
        JsonNode list = readData(mockMvc.perform(get("/api/market/shop")
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn()).path("data");
        assertTrue(list.path("total").asLong() >= 1);
        JsonNode item = findRecordByName(list, "老王黄焖鸡");
        long shopIdA = item.path("id").asLong();
        assertEquals("老王黄焖鸡", item.path("name").asText());
        assertEquals("MEAL", item.path("category").asText());
        assertEquals(1500, item.path("minPrice").asLong());
        assertEquals(200, item.path("deliveryFee").asLong());
        assertEquals(30, item.path("estimatedDeliveryMin").asInt());
        assertEquals(5.0, item.path("overallRating").asDouble(), 0.001);
        // 招牌菜 top3（FR-05-01 卡面售卖内容）：按月售降序，A 店"黄焖鸡米饭"（月售 100）应居首
        assertTrue(item.path("featuredDishes").isArray() && item.path("featuredDishes").size() > 0);
        assertEquals("黄焖鸡米饭", item.path("featuredDishes").get(0).path("name").asText());
        assertEquals(1800, item.path("featuredDishes").get(0).path("price").asLong());

        // 2. 关键词（FR-05-02）：按菜品名命中 A 店；按店铺名命中
        JsonNode byDishName = readData(mockMvc.perform(get("/api/market/shop")
                        .param("keyword", "黄焖鸡")
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn()).path("data");
        assertEquals(1, byDishName.path("total").asLong());
        assertEquals(shopIdA, byDishName.path("records").get(0).path("id").asLong());
        JsonNode byShopName = readData(mockMvc.perform(get("/api/market/shop")
                        .param("keyword", "老王")
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn()).path("data");
        assertTrue(findRecordByName(byShopName, "老王黄焖鸡") != null);

        // 3. 分类筛选 + 排序（FR-05-03）：MEAL 分类下 A 店在列，且评分 5.0 最高应排首位
        JsonNode byCat = readData(mockMvc.perform(get("/api/market/shop")
                        .param("category", "MEAL")
                        .param("sort", "rating")
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn()).path("data");
        assertTrue(byCat.path("total").asLong() >= 1);
        assertEquals(shopIdA, byCat.path("records").get(0).path("id").asLong());

        // 3.5 配送商圈（定位）过滤（FR-05-01 多区域点餐）：zone 仅在指定商圈内过滤店铺
        // 入驻审核通过创建的店铺 zone 为空，需商家在店铺管理中设置配送商圈后再对学生的定位过滤生效
        mockMvc.perform(put("/api/merchant/shop")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"zone\": \"SCHOOL_TOWN\"}"))
                .andExpect(status().isOk());
        Shop shopA = shopMapper.selectById(shopIdA);
        assertEquals("SCHOOL_TOWN", shopA.getZone());
        // A 店（大学城美食街 12 号）应出现在 SCHOOL_TOWN，不出现在 SOUTH_GATE / NORTH_GATE
        JsonNode city = readData(mockMvc.perform(get("/api/market/shop")
                        .param("zone", "SCHOOL_TOWN")
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn()).path("data");
        assertTrue(isPresent(city, shopIdA));
        assertEquals("SCHOOL_TOWN", findRecordByName(city, "老王黄焖鸡").path("zone").asText());
        JsonNode south = readData(mockMvc.perform(get("/api/market/shop")
                        .param("zone", "SOUTH_GATE")
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn()).path("data");
        assertTrue(isPresent(south, shopIdA) == false);
        JsonNode north = readData(mockMvc.perform(get("/api/market/shop")
                        .param("zone", "NORTH_GATE")
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn()).path("data");
        assertTrue(isPresent(north, shopIdA) == false);
        // 样例店铺：陈姐奶茶在大学城、小林果切在南门，互为可见性对照
        assertTrue(findRecordByName(city, "陈姐奶茶") != null);
        assertEquals("SOUTH_GATE", findRecordByName(south, "小林果切").path("zone").asText());

        // 4. 商家详情（35）：资质展示 + 电话脱敏（NFR-07）
        JsonNode detail = readData(mockMvc.perform(get("/api/market/shop/" + shopIdA)
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn()).path("data");
        assertEquals("老王黄焖鸡", detail.path("name").asText());
        assertEquals("137****1234", detail.path("contactPhone").asText());
        assertTrue(detail.path("licenseUrl").asText().startsWith("/uploads/"));
        assertTrue(detail.path("foodCertUrl").asText().startsWith("/uploads/"));
        assertEquals(1, detail.path("businessStatus").asInt());

        // 5. 商家菜单（36）：仅上架菜品、售罄标记
        JsonNode menu = readData(mockMvc.perform(get("/api/market/shop/" + shopIdA + "/menu")
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn()).path("data");
        assertEquals(shopIdA, menu.path("shopId").asLong());
        assertEquals(2, menu.path("categories").size());
        JsonNode cat0 = menu.path("categories").get(0);
        assertEquals("招牌主食", cat0.path("name").asText());
        assertEquals(1, cat0.path("dishes").size());
        assertEquals("黄焖鸡米饭", cat0.path("dishes").get(0).path("name").asText());
        assertEquals(1800, cat0.path("dishes").get(0).path("price").asLong());
        assertEquals(1, cat0.path("dishes").get(0).path("stockStatus").asInt());
        JsonNode cat1 = menu.path("categories").get(1);
        assertEquals("老火汤", cat1.path("dishes").get(0).path("name").asText());
        assertEquals(0, cat1.path("dishes").get(0).path("stockStatus").asInt()); // 库存 0 → 售罄

        // 6. 菜品搜索（37）：命中 A 店上架菜品并带店铺信息
        JsonNode search = readData(mockMvc.perform(get("/api/market/dish")
                        .param("keyword", "黄焖鸡")
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn()).path("data");
        assertEquals(1, search.path("total").asLong());
        JsonNode hit = search.path("records").get(0);
        assertEquals("黄焖鸡米饭", hit.path("name").asText());
        assertEquals(shopIdA, hit.path("shopId").asLong());
        assertEquals("老王黄焖鸡", hit.path("shopName").asText());
        assertEquals("/uploads/shop/logo_a.png", hit.path("shopLogo").asText());

        // 7. 未上架菜品不可见：下架"老火汤"后搜索与菜单均不再返回
        mockMvc.perform(put("/api/merchant/menu/dish/" + dish2 + "/status")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": 0}"))
                .andExpect(status().isOk());
        JsonNode afterDown = readData(mockMvc.perform(get("/api/market/dish")
                        .param("keyword", "老火汤")
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn()).path("data");
        assertEquals(0, afterDown.path("total").asLong());
        JsonNode menuAfter = readData(mockMvc.perform(get("/api/market/shop/" + shopIdA + "/menu")
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn()).path("data");
        assertEquals(0, menuAfter.path("categories").get(1).path("dishes").size());

        // 8. B 店休息中：列表/详情/菜单均不可见（GO-06）→ 1201
        // 通过 DB 直查拿到 B 店 id 断言其不可见
        Shop shopB = shopMapper.selectOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Shop>()
                .eq(Shop::getMerchantUserId, queryUserId(tokenB)));
        JsonNode list2 = readData(mockMvc.perform(get("/api/market/shop")
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn()).path("data");
        assertTrue(isPresent(list2, shopB.getId()) == false);
        assertTrue(isPresent(list2, shopIdA));
        JsonNode detailClosed = readData(mockMvc.perform(get("/api/market/shop/" + shopB.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn());
        assertEquals(1201, detailClosed.path("code").asInt());
        JsonNode menuClosed = readData(mockMvc.perform(get("/api/market/shop/" + shopB.getId() + "/menu")
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn());
        assertEquals(1201, menuClosed.path("code").asInt());
    }

    /** 可见性地调试：未登录 401、停用店铺/超营业时段/PENDING_REVIEW 不可见、菜品搜索缺关键词 400 */
    @Test
    void visibilityRules() throws Exception {
        // 0. 未登录（仅登录用户可浏览，白名单之外）→ 401
        MvcResult anon = mockMvc.perform(get("/api/market/shop")).andReturn();
        assertEquals(401, readData(anon).path("code").asInt());

        // 1. 准备营业中的 A 店
        String tokenA = registerMerchantToken("19977770004");
        String adminToken = adminToken();
        approveForBoth(tokenA, adminToken);
        mockMvc.perform(put("/api/merchant/shop/business-status")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"businessStatus\": 1}"))
                .andExpect(status().isOk());
        long catId = createCategory(tokenA, "招牌", 0);
        createDish(tokenA, catId, "招牌饭", 1200, 10, "微辣");

        String studentToken = registerStudentToken("19977770005");
        Shop shopA = shopMapper.selectOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Shop>()
                .eq(Shop::getMerchantUserId, queryUserId(tokenA)));

        // 2. 超营业时段（open_time 未来/全天之外）→ 列表与菜单、菜品搜索均不可见
        shopMapper.updateById(with(shopA, LocalTime.now().plusHours(3), null));
        JsonNode outOfHours = readData(mockMvc.perform(get("/api/market/shop")
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn()).path("data");
        assertTrue(isPresent(outOfHours, shopA.getId()) == false);
        JsonNode menuOut = readData(mockMvc.perform(get("/api/market/shop/" + shopA.getId() + "/menu")
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn());
        assertEquals(1201, menuOut.path("code").asInt());
        JsonNode searchOut = readData(mockMvc.perform(get("/api/market/dish")
                        .param("keyword", "招牌饭")
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn()).path("data");
        assertEquals(0, searchOut.path("total").asLong());

        // 3. 恢复全天营业 → 可见；再置停用（status=0，平台管控对应接口在 M09）→ 不可见
        resetOpenHours(shopA);
        shopA = shopMapper.selectById(shopA.getId());
        shopA.setBusinessStatus(1);
        shopMapper.updateById(shopA);
        JsonNode visible = readData(mockMvc.perform(get("/api/market/shop")
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn()).path("data");
        assertTrue(isPresent(visible, shopA.getId()));
        shopA.setStatus(0);
        shopMapper.updateById(shopA);
        JsonNode disabled = readData(mockMvc.perform(get("/api/market/shop")
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn()).path("data");
        assertTrue(isPresent(disabled, shopA.getId()) == false);
        shopA.setStatus(1);
        shopMapper.updateById(shopA);

        // 4. 资质变更（25）→ PENDING_REVIEW → 对外不可展示（GO-06，接口设计文档 §4.5/§4.8）
        MockMultipartFile license = new MockMultipartFile(
                "certFiles", "new_license.png", MediaType.IMAGE_PNG_VALUE, "new-lic".getBytes());
        mockMvc.perform(multipart("/api/merchant/shop/cert")
                        .file(license)
                        .param("certTypes", "LICENSE")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());
        JsonNode pendingShops = readData(mockMvc.perform(get("/api/market/shop")
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn()).path("data");
        assertTrue(isPresent(pendingShops, shopA.getId()) == false);
        JsonNode detailPending = readData(mockMvc.perform(get("/api/market/shop/" + shopA.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn());
        assertEquals(1201, detailPending.path("code").asInt());

        // 5. 菜品搜索缺关键词 → 400
        JsonNode noKeyword = readData(mockMvc.perform(get("/api/market/dish")
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn());
        assertEquals(400, noKeyword.path("code").asInt());
    }

    // ==================== 辅助 ====================

    /** 只读 Shop 赋值后写库：openTime/closeTime 可空（全天营业） */
    private Shop with(Shop shop, LocalTime open, LocalTime close) {
        if (open == null) {
            shop.setOpenTime(null);
        } else {
            shop.setOpenTime(open);
        }
        shop.setCloseTime(close);
        return shop;
    }

    /** 显式将营业时段置空（全天营业）：updateById 的 NOT_NULL 策略不会写入 null 列，需 UpdateWrapper.set */
    private void resetOpenHours(Shop shop) {
        shopMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Shop>()
                .eq(Shop::getId, shop.getId())
                .set(Shop::getOpenTime, null)
                .set(Shop::getCloseTime, null));
    }

    private long createCategory(String token, String name, int sortOrder) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/merchant/menu/category")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "%s", "sortOrder": %d}
                                """.formatted(name, sortOrder)))
                .andReturn();
        return readData(res).path("data").path("id").asLong();
    }

    private long createDish(String token, Long categoryId, String name, long price, Integer stock, String tag)
            throws Exception {
        MvcResult res = mockMvc.perform(post("/api/merchant/menu/dish")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"categoryId": %d, "name": "%s", "image": "/uploads/dish_%s.png",
                                 "price": %d, "stock": %d, "tag": "%s"}
                                """.formatted(categoryId, name, name, price, stock, tag)))
                .andReturn();
        return readData(res).path("data").path("id").asLong();
    }

    private void approveForBoth(String tokenA, String adminToken) throws Exception {
        MvcResult applyResult = submitApply(tokenA);
        long applyId = readData(applyResult).path("data").path("id").asLong();
        mockMvc.perform(post("/api/admin/audit/merchant-apply/" + applyId + "/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    private void approveForBoth(String tokenA, String tokenB, String adminToken) throws Exception {
        approveForBoth(tokenA, adminToken);
        approveForBoth(tokenB, adminToken);
    }

    private MvcResult submitApply(String token) throws Exception {
        MockMultipartFile license = new MockMultipartFile(
                "certFiles", "business_license.png", MediaType.IMAGE_PNG_VALUE, "lic-data".getBytes());
        MockMultipartFile foodCert = new MockMultipartFile(
                "certFiles", "food_cert.png", MediaType.IMAGE_PNG_VALUE, "food-data".getBytes());
        return mockMvc.perform(multipart("/api/merchant/apply")
                        .file(license)
                        .file(foodCert)
                        .param("shopName", "老王黄焖鸡")
                        .param("shopAddress", "大学城美食街 12 号")
                        .param("shopCategory", "MEAL")
                        .param("contactName", "老王")
                        .param("contactPhone", "13700001234")
                        .param("description", "现做黄焖鸡")
                        .param("certTypes", "LICENSE")
                        .param("certTypes", "FOOD_CERT")
                        .header("Authorization", "Bearer " + token))
                .andReturn();
    }

    private String registerMerchantToken(String phone) throws Exception {
        MvcResult reg = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "%s", "password": "abc123456", "nickname": "老王", "role": "MERCHANT"}
                                """.formatted(phone)))
                .andReturn();
        return readData(reg).path("data").path("token").asText();
    }

    private String registerStudentToken(String phone) throws Exception {
        MvcResult reg = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "%s", "password": "abc123456", "nickname": "阿豪", "role": "STUDENT"}
                                """.formatted(phone)))
                .andReturn();
        return readData(reg).path("data").path("token").asText();
    }

    private String adminToken() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "%s", "password": "%s"}
                                """.formatted(ADMIN_PHONE, ADMIN_PWD)))
                .andReturn();
        return readData(login).path("data").path("token").asText();
    }

    private Long queryUserId(String token) throws Exception {
        return readData(mockMvc.perform(get("/api/user/info")
                        .header("Authorization", "Bearer " + token))
                .andReturn()).path("data").path("id").asLong();
    }

    private JsonNode readData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    /** 在当前分页数据 records 中按店铺名查找记录，未命中返回 null */
    private JsonNode findRecordByName(JsonNode pageData, String name) {
        JsonNode records = pageData.path("records");
        for (int i = 0; i < records.size(); i++) {
            if (name.equals(records.get(i).path("name").asText())) {
                return records.get(i);
            }
        }
        return null;
    }

    /** 判断当前分页数据 records 中是否包含指定店铺 id */
    private boolean isPresent(JsonNode pageData, long shopId) {
        JsonNode records = pageData.path("records");
        for (int i = 0; i < records.size(); i++) {
            if (records.get(i).path("id").asLong() == shopId) {
                return true;
            }
        }
        return false;
    }
}