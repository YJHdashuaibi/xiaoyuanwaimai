package com.example.xiaoyuanwaimai;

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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 阶段 4 集成测试：M04 菜单管理（接口清单 26~33）。
 * 覆盖：分类增改查删（1303 校验）、菜品增改查、上下架（1302）、
 * 跨店数据隔离（AC-10）、角色越权、分类/菜品不存在错误码。
 * @Transactional：测试事务整体回滚，不污染 data.sql 样例数据。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MenuModuleIntegrationTest {

    private static final String ADMIN_PHONE = "13800000001";
    private static final String ADMIN_PWD = "123456";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    /** 完整闭环：入驻+审核 → 建分类 → 增菜品 → 越权校验（1301）→ 上下架 → 删分类（1303） */
    @Test
    void menuLifecycle() throws Exception {
        String merchantToken = registerMerchantToken("19966660001");
        String adminToken = adminToken();

        // 1. 走入驻审核闭环
        MvcResult applyResult = submitApply(merchantToken);
        long applyId = readData(applyResult).path("data").path("id").asLong();
        mockMvc.perform(post("/api/admin/audit/merchant-apply/" + applyId + "/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // 2. 新增分类（27）：返回 { id }
        MvcResult createCat = mockMvc.perform(post("/api/merchant/menu/category")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "招牌主食", "sortOrder": 1}
                                """))
                .andReturn();
        long categoryId = readData(createCat).path("data").path("id").asLong();
        assertTrue(categoryId > 0);

        MvcResult createCat2 = mockMvc.perform(post("/api/merchant/menu/category")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "汤类", "sortOrder": 0}
                                """))
                .andReturn();
        long categoryId2 = readData(createCat2).path("data").path("id").asLong();

        // 3. 分类列表（26）：sortOrder 值小在前 → [汤类(0), 招牌主食(1)]
        MvcResult catList = mockMvc.perform(get("/api/merchant/menu/category")
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn();
        JsonNode cats = readData(catList).path("data");
        assertEquals(2, cats.size());
        assertEquals("汤类", cats.get(0).path("name").asText());
        assertEquals("招牌主食", cats.get(1).path("name").asText());

        // 4. 修改分类（28）
        mockMvc.perform(put("/api/merchant/menu/category/" + categoryId2)
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "鲜汤", "sortOrder": 2}
                                """))
                .andExpect(status().isOk());

        // 5. 新增菜品（31）：price 单位为分
        MvcResult createDish = mockMvc.perform(post("/api/merchant/menu/dish")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"categoryId": %d, "name": "黄焖鸡", "image": "/uploads/dish1.png",
                                 "price": 1500, "description": "现做", "tag": "微辣", "stock": 100}
                                """.formatted(categoryId)))
                .andReturn();
        long dishId = readData(createDish).path("data").path("id").asLong();
        assertTrue(dishId > 0);

        // 6. 未分类菜品（categoryId 空）
        mockMvc.perform(post("/api/merchant/menu/dish")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "米饭", "price": 200}
                                """))
                .andExpect(status().isOk());

        // 7. 菜品列表（30）：按 categoryId 筛选
        MvcResult dishList = mockMvc.perform(get("/api/merchant/menu/dish")
                        .param("categoryId", String.valueOf(categoryId))
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn();
        JsonNode dishesNode = readData(dishList).path("data");
        assertEquals(1, dishesNode.path("total").asLong());
        assertEquals(1, dishesNode.path("records").size());
        JsonNode dish = dishesNode.path("records").get(0);
        assertEquals("黄焖鸡", dish.path("name").asText());
        assertEquals(1500, dish.path("price").asLong());
        assertEquals(1, dish.path("status").asInt());
        assertEquals(0, dish.path("monthSales").asInt()); // 新增菜品月售冗余初始 0（数据库默认）

        // 8. 菜品部分更新（32）：只改 price，name 保持原值
        mockMvc.perform(put("/api/merchant/menu/dish/" + dishId)
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"price": 1600}
                                """))
                .andExpect(status().isOk());
        MvcResult updatedList = mockMvc.perform(get("/api/merchant/menu/dish")
                        .param("categoryId", String.valueOf(categoryId))
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn();
        JsonNode updatedDish = readData(updatedList).path("data").path("records").get(0);
        assertEquals(1600, updatedDish.path("price").asLong());
        assertEquals("黄焖鸡", updatedDish.path("name").asText());

        // 9. 下架（33 → status=0）
        MvcResult down = mockMvc.perform(put("/api/merchant/menu/dish/" + dishId + "/status")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": 0}"))
                .andReturn();
        assertEquals(0, readData(down).path("data").path("status").asInt());

        // 10. 分类下存在菜品 → 删除分类 1303
        MvcResult del = mockMvc.perform(delete("/api/merchant/menu/category/" + categoryId)
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn();
        assertEquals(1303, readData(del).path("code").asInt());

        // 11. 无菜品的分类 → 删除成功
        mockMvc.perform(delete("/api/merchant/menu/category/" + categoryId2)
                        .header("Authorization", "Bearer " + merchantToken))
                .andExpect(status().isOk());
    }

    /** 错误分支：无店铺 1201、分类不存在 1301、菜品不存在 1302、跨店操作 1301/1302 */
    @Test
    void errorBranch() throws Exception {
        String merchantToken = registerMerchantToken("19966660002");
        String adminToken = adminToken();

        // 0. 无店铺商家操作菜单 → 1201
        MvcResult noShop = mockMvc.perform(get("/api/merchant/menu/category")
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn();
        assertEquals(1201, readData(noShop).path("code").asInt());

        // 1. 走入驻审核闭环
        MvcResult applyResult = submitApply(merchantToken);
        long applyId = readData(applyResult).path("data").path("id").asLong();
        mockMvc.perform(post("/api/admin/audit/merchant-apply/" + applyId + "/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // 2. 修改不存在的分类 → 1301
        MvcResult badCat = mockMvc.perform(put("/api/merchant/menu/category/99999")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "测试"}
                                """))
                .andReturn();
        assertEquals(1301, readData(badCat).path("code").asInt());

        // 3. 新增菜品挂在不存在分类 → 1301
        MvcResult badDishCat = mockMvc.perform(post("/api/merchant/menu/dish")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"categoryId": 99999, "name": "鸡腿", "price": 800}
                                """))
                .andReturn();
        assertEquals(1301, readData(badDishCat).path("code").asInt());

        // 4. 修改不存在的菜品 → 1302
        MvcResult badDish = mockMvc.perform(put("/api/merchant/menu/dish/99999")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"price": 800}
                                """))
                .andReturn();
        assertEquals(1302, readData(badDish).path("code").asInt());

        // 5. 上下架不存在的菜品 → 1302
        MvcResult badDishStatus = mockMvc.perform(put("/api/merchant/menu/dish/99999/status")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": 0}"))
                .andReturn();
        assertEquals(1302, readData(badDishStatus).path("code").asInt());

        // 6. 上下架状态取值非法（status=2）→ 400
        MvcResult badStatus = mockMvc.perform(put("/api/merchant/menu/dish/1/status")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": 2}"))
                .andReturn();
        assertEquals(400, readData(badStatus).path("code").asInt());
    }

    /** 跨店数据隔离（AC-10）：A 店商家无法修改 B 店的分类/菜品 */
    @Test
    void crossShopBlocked() throws Exception {
        String tokenA = registerMerchantToken("19966660003");
        String tokenB = registerMerchantToken("19966660004");
        String adminToken = adminToken();

        // A、B 两店均走入驻审核闭环
        approveForBoth(tokenA, tokenB, adminToken);

        // A 店建分类+菜品
        MvcResult catA = mockMvc.perform(post("/api/merchant/menu/category")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "A店分类"}
                                """))
                .andReturn();
        long categoryA = readData(catA).path("data").path("id").asLong();
        MvcResult dishA = mockMvc.perform(post("/api/merchant/menu/dish")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "A店菜", "price": 1000}
                                """))
                .andReturn();
        long dishIdA = readData(dishA).path("data").path("id").asLong();

        // B 店修改 A 店分类 → 1301（requireCategory 校验 shop_id 归属）
        MvcResult crossCat = mockMvc.perform(put("/api/merchant/menu/category/" + categoryA)
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "劫持"}
                                """))
                .andReturn();
        assertEquals(1301, readData(crossCat).path("code").asInt());

        // B 店修改 A 店菜品 → 1302
        MvcResult crossDish = mockMvc.perform(put("/api/merchant/menu/dish/" + dishIdA)
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"price": 1}
                                """))
                .andReturn();
        assertEquals(1302, readData(crossDish).path("code").asInt());

        // B 店查菜单只看得到自己的空列表
        MvcResult listB = mockMvc.perform(get("/api/merchant/menu/dish")
                        .header("Authorization", "Bearer " + tokenB))
                .andReturn();
        assertEquals(0, readData(listB).path("data").path("total").asLong());
    }

    /** 角色越权：学生访问菜单管理接口 403（M04 标注「商家」） */
    @Test
    void roleGuard() throws Exception {
        String studentToken = registerStudentToken("19966660005");
        MvcResult forbidden = mockMvc.perform(post("/api/merchant/menu/category")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "测试"}
                                """))
                .andReturn();
        assertEquals(403, readData(forbidden).path("code").asInt());
    }

    // ==================== 辅助 ====================

    private void approveForBoth(String tokenA, String tokenB, String adminToken) throws Exception {
        for (String token : new String[]{tokenA, tokenB}) {
            MvcResult applyResult = submitApply(token);
            long applyId = readData(applyResult).path("data").path("id").asLong();
            mockMvc.perform(post("/api/admin/audit/merchant-apply/" + applyId + "/approve")
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk());
        }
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

    private JsonNode readData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}