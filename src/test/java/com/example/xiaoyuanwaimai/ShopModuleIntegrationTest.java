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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 阶段 3 集成测试：M03 店铺管理（接口清单 22~25）。
 * 覆盖：未入驻返回 null、店铺详情获取、基础信息修改（不传字段保持原值）、
 * 营业状态切换与 1202/1203、资质变更（25，回归 M02 闭环）。
 * @Transactional：测试事务整体回滚，不污染 data.sql 样例数据。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ShopModuleIntegrationTest {

    private static final String ADMIN_PHONE = "13800000001";
    private static final String ADMIN_PWD = "123456";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private com.example.xiaoyuanwaimai.shop.mapper.ShopMapper shopMapper;

    /** 完整闭环：注册商家 → 未入驻 data:null → 申请+审核通过 → 获取店铺 → 修改信息 → 营业状态切换 */
    @Test
    void shopLifecycle() throws Exception {
        String merchantToken = registerMerchantToken("19955551111");
        String adminToken = adminToken();

        // 1. 未入驻成功 → data:null（前端跳转入驻页）
        MvcResult noShop = mockMvc.perform(get("/api/merchant/shop")
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn();
        JsonNode noShopData = readData(noShop).path("data");
        assertTrue(noShopData.isNull(), "未入驻时 GET /api/merchant/shop 应返回 data:null");

        // 2. 提交入住申请并由管理员通过（复用 M02 闭环获取店铺）
        MvcResult applyResult = submitApply(merchantToken);
        long applyId = readData(applyResult).path("data").path("id").asLong();
        MvcResult approve = mockMvc.perform(post("/api/admin/audit/merchant-apply/" + applyId + "/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andReturn();
        assertEquals(200, readData(approve).path("code").asInt());

        // 3. 获取我的店铺：字段与接口文档 §4.6 响应对齐
        MvcResult myShop = mockMvc.perform(get("/api/merchant/shop")
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn();
        JsonNode shop = readData(myShop).path("data");
        assertTrue(shop.path("id").asLong() > 0);
        assertEquals("老王黄焖鸡", shop.path("name").asText());
        assertEquals("MEAL", shop.path("category").asText());
        assertEquals("APPROVED", shop.path("auditStatus").asText());
        assertEquals(0, shop.path("businessStatus").asInt());
        assertEquals(1, shop.path("status").asInt());
        assertEquals("13700001234", shop.path("contactPhone").asText());
        // 营业时间段为店开 HH:mm:ss 格式
        assertEquals(9, Integer.parseInt(shop.path("openTime").asText("09:00:00").split(":")[0]));

        // 4. 修改基础信息（部分字段）：不传 name，只改公告与起送价
        mockMvc.perform(put("/api/merchant/shop")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"notices": "今日特价：黄焖鸡 15 元", "minPrice": 1200}
                                """))
                .andExpect(status().isOk());
        MvcResult updated = mockMvc.perform(get("/api/merchant/shop")
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn();
        JsonNode shop2 = readData(updated).path("data");
        assertEquals("老王黄焖鸡", shop2.path("name").asText(), "未传字段应保持原值");
        assertEquals(1200, shop2.path("minPrice").asLong());
        assertEquals("今日特价：黄焖鸡 15 元", shop2.path("notices").asText());

        // 5. 切换营业状态：休息中 → 营业中（FR-03-02）
        MvcResult close = mockMvc.perform(put("/api/merchant/shop/business-status")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"businessStatus\": 1}"))
                .andReturn();
        assertEquals(1, readData(close).path("data").path("businessStatus").asInt());
    }

    /** 错误分支：无店铺 1201 → 未通过审核 1202 → 平台停用 1203；营业状态取值/分类枚举非法 400 */
    @Test
    void errornBranch() throws Exception {
        String merchantToken = registerMerchantToken("19955552222");
        String adminToken = adminToken();

        // 0. 无店铺商家操作店铺接口 → 1201
        MvcResult noShop = mockMvc.perform(put("/api/merchant/shop/business-status")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"businessStatus\": 1}"))
                .andReturn();
        assertEquals(1201, readData(noShop).path("code").asInt());

        // 1. 走审核闭环拿到已通过店铺
        MvcResult applyResult = submitApply(merchantToken);
        long applyId = readData(applyResult).path("data").path("id").asLong();
        MvcResult approve = mockMvc.perform(post("/api/admin/audit/merchant-apply/" + applyId + "/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andReturn();
        long shopId = readData(approve).path("data").path("shopId").asLong();
        com.example.xiaoyuanwaimai.shop.entity.Shop shop = shopMapper.selectById(shopId);

        // 2. 构造未通过审核（REJECTED）→ 1202
        shop.setAuditStatus(com.example.xiaoyuanwaimai.common.constant.AuditConstant.STATUS_REJECTED);
        shopMapper.updateById(shop);
        MvcResult notApproved = mockMvc.perform(put("/api/merchant/shop/business-status")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"businessStatus\": 1}"))
                .andReturn();
        assertEquals(1202, readData(notApproved).path("code").asInt());

        // 3. 恢复 APPROVED 后平台停用（status=0）→ 1203
        shop.setAuditStatus(com.example.xiaoyuanwaimai.common.constant.AuditConstant.STATUS_APPROVED);
        shop.setStatus(com.example.xiaoyuanwaimai.common.constant.StatusConstant.DISABLED);
        shopMapper.updateById(shop);
        MvcResult disabled = mockMvc.perform(put("/api/merchant/shop/business-status")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"businessStatus\": 1}"))
                .andReturn();
        assertEquals(1203, readData(disabled).path("code").asInt());

        // 4. 恢复启用后营业状态取值非法（businessStatus=2）→ 400
        shop.setStatus(com.example.xiaoyuanwaimai.common.constant.StatusConstant.ENABLED);
        shopMapper.updateById(shop);
        MvcResult badBiz = mockMvc.perform(put("/api/merchant/shop/business-status")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"businessStatus\": 2}"))
                .andReturn();
        assertEquals(400, readData(badBiz).path("code").asInt());

        // 5. 分类枚举非法 → 400
        MvcResult badCategory = mockMvc.perform(put("/api/merchant/shop")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\": \"UNKNOWN\"}"))
                .andReturn();
        assertEquals(400, readData(badCategory).path("code").asInt());
    }

    /** 角色越权：学生访问店铺管理接口 403（M03 标注「商家」） */
    @Test
    void roleGuard() throws Exception {
        String studentToken = registerStudentToken("19955553333");
        MvcResult forbidden = mockMvc.perform(get("/api/merchant/shop")
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn();
        assertEquals(403, readData(forbidden).path("code").asInt());
    }

    /** 资质变更接口（25）在新控制器下仍可用（回归） */
    @Test
    void certSubmitAvailable() throws Exception {
        String merchantToken = registerMerchantToken("19955554444");
        String adminToken = adminToken();

        // 走入驻审核闭环拿到店铺
        MvcResult applyResult = submitApply(merchantToken);
        long applyId = readData(applyResult).path("data").path("id").asLong();
        mockMvc.perform(post("/api/admin/audit/merchant-apply/" + applyId + "/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // 提交资质变更 → PENDING_REVIEW
        MockMultipartFile license = new MockMultipartFile(
                "certFiles", "pending_license.png", MediaType.IMAGE_PNG_VALUE, "lic2".getBytes());
        MvcResult cert = mockMvc.perform(multipart("/api/merchant/shop/cert")
                        .file(license)
                        .param("certTypes", "LICENSE")
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn();
        assertEquals("PENDING_REVIEW", readData(cert).path("data").path("auditStatus").asText());

        // PENDING_REVIEW 期间店铺仍正常营业（接口设计文档 §4.5 资质展示规则），营业切换应放行而非 1202
        MvcResult bizSwitch = mockMvc.perform(put("/api/merchant/shop/business-status")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"businessStatus\": 1}"))
                .andReturn();
        assertEquals(200, readData(bizSwitch).path("code").asInt());
        assertEquals(1, readData(bizSwitch).path("data").path("businessStatus").asInt());
    }

    // ==================== 辅助 ====================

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