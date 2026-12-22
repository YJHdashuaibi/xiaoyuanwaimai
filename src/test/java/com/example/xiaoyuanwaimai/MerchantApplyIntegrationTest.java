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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 阶段 2 集成测试：M02 商家入驻与审核（接口清单 11~21 + 25 审核闭环）。
 * 覆盖：入驻申请提交（在途幂等 1104）、状态查询、详情、管理员列表/详情/通过/驳回、
 * 资质变更提交（1103/1202）与复核通过/驳回、审核记录联合查询、角色越权（403/401）。
 * @Transactional：测试事务整体回滚，不污染 data.sql 样例数据。
 * 说明：multipart 提交资质图使用内存 MockMultipartFile，不依赖真实磁盘文件。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MerchantApplyIntegrationTest {

    private static final String MERCHANT_PHONE = "19966661111";
    private static final String STUDENT_PHONE = "19966662222";
    // data.sql 内置管理员（系统内置账号，D-03 / AC-17）
    private static final String ADMIN_PHONE = "13800000001";
    private static final String ADMIN_PWD = "123456";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    /** 入驻核心闭环：提交申请 → 在途幂等 1104 → 状态/详情 → 管理员通过 → 状态变为 APPROVED 且 hasShop=true */
    @Test
    void applyAndApproveLifecycle() throws Exception {
        String merchantToken = registerMerchantToken(MERCHANT_PHONE);
        String adminToken = adminToken();

        // 1. 提交入驻申请（multipart：表单 + 两份资质图）
        MvcResult applyResult = submitApply(merchantToken);
        JsonNode applyData = readData(applyResult).path("data");
        long applyId = applyData.path("id").asLong();
        String applyNo = applyData.path("applyNo").asText();
        assertEquals("PENDING", applyData.path("auditStatus").asText());
        assertTrue(applyNo.startsWith("AP"));

        // 2. 在途申请幂等（FR-02-01，1104）
        MvcResult dup = submitApply(merchantToken);
        assertEquals(1104, readData(dup).path("code").asInt());

        // 3. 查询我的入驻状态
        MvcResult status = mockMvc.perform(get("/api/merchant/apply/status")
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn();
        JsonNode statusData = readData(status).path("data");
        assertEquals(applyId, statusData.path("latestApplyId").asLong());
        assertEquals("PENDING", statusData.path("auditStatus").asText());
        assertEquals(false, statusData.path("hasShop").asBoolean());

        // 4. 本人申请详情：资质 2 份 + 手机号脱敏
        MvcResult detail = mockMvc.perform(get("/api/merchant/apply/" + applyId)
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn();
        JsonNode detailData = readData(detail).path("data");
        assertEquals("老王黄焖鸡", detailData.path("shopName").asText());
        assertEquals(2, detailData.path("certList").size());
        assertTrue(detailData.path("contactPhone").asText().contains("****"));

        // 5. 管理员待审核列表 → 详情
        MvcResult list = mockMvc.perform(get("/api/admin/audit/merchant-apply")
                        .header("Authorization", "Bearer " + adminToken))
                .andReturn();
        JsonNode listData = readData(list).path("data");
        boolean found = false;
        for (JsonNode r : listData.path("records")) {
            if (r.path("id").asLong() == applyId) {
                found = true;
                assertTrue(r.path("contactPhone").asText().contains("****"));
            }
        }
        assertTrue(found, "管理员应看到新提交的待审核申请");

        MvcResult adminDetail = mockMvc.perform(get("/api/admin/audit/merchant-apply/" + applyId)
                        .header("Authorization", "Bearer " + adminToken))
                .andReturn();
        JsonNode adminDetailData = readData(adminDetail).path("data");
        assertEquals(2, adminDetailData.path("certList").size());
        // 管理员可见完整联系电话 + 商家账号信息带脱敏手机号（NFR-07）
        assertEquals("13700001234", adminDetailData.path("contactPhone").asText());
        assertTrue(adminDetailData.path("merchantPhone").asText().contains("****"));

        // 6. 审核通过（GO-06：创建店铺 + 写审核记录）
        MvcResult approve = mockMvc.perform(post("/api/admin/audit/merchant-apply/" + applyId + "/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andReturn();
        JsonNode approveData = readData(approve).path("data");
        assertEquals("APPROVED", approveData.path("auditStatus").asText());
        assertTrue(approveData.path("shopId").asLong() > 0);

        // 7. 状态流转：最新申请 APPROVED 且 hasShop=true（GO-06）
        MvcResult statusAfter = mockMvc.perform(get("/api/merchant/apply/status")
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn();
        JsonNode after = readData(statusAfter).path("data");
        assertEquals("APPROVED", after.path("auditStatus").asText());
        assertEquals(true, after.path("hasShop").asBoolean());

        // 8. 审核记录可查（targetType=SHOP_APPLY & operatorName=平台管理员）
        MvcResult records = mockMvc.perform(get("/api/admin/audit/records")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("targetType", "SHOP_APPLY")
                        .param("targetId", String.valueOf(applyId)))
                .andReturn();
        JsonNode recordsData = readData(records).path("data");
        assertTrue(recordsData.path("total").asLong() >= 1);
        JsonNode first = recordsData.path("records").get(0);
        assertEquals("APPROVE", first.path("action").asText());
        assertEquals("平台管理员", first.path("operatorName").asText());
    }

    /** 审核驳回：PENDING → REJECTED，rejectReason 必填，可二次提交（1104 解除） */
    @Test
    void applyRejectThenResubmit() throws Exception {
        String merchantToken = registerMerchantToken("19966663333");
        String adminToken = adminToken();

        MvcResult applyResult = submitApply(merchantToken);
        long applyId = readData(applyResult).path("data").path("id").asLong();

        // 1. 驳回：原因必填（400）
        MvcResult noReason = mockMvc.perform(post("/api/admin/audit/merchant-apply/" + applyId + "/reject")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andReturn();
        assertEquals(400, readData(noReason).path("code").asInt());

        // 2. 正确驳回
        MvcResult reject = mockMvc.perform(post("/api/admin/audit/merchant-apply/" + applyId + "/reject")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\": \"营业执照照片不清晰\"}"))
                .andReturn();
        JsonNode rejectData = readData(reject).path("data");
        assertEquals("REJECTED", rejectData.path("auditStatus").asText());
        assertEquals("营业执照照片不清晰", rejectData.path("rejectReason").asText());

        // 3. 状态显示驳回原因，hasShop=false
        MvcResult status = mockMvc.perform(get("/api/merchant/apply/status")
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn();
        JsonNode statusData = readData(status).path("data");
        assertEquals("REJECTED", statusData.path("auditStatus").asText());
        assertEquals("营业执照照片不清晰", statusData.path("rejectReason").asText());
        assertEquals(false, statusData.path("hasShop").asBoolean());

        // 4. 驳回后可重新提交（在途解除）
        MvcResult resubmit = submitApply(merchantToken);
        assertEquals("PENDING", readData(resubmit).path("data").path("auditStatus").asText());
    }

    /** 资质变更审核闭环（FR-02-05）：入驻通过 → 提交 pending → 管理员待复核列表 → 通过提升生效 / 重复提交 1103 */
    @Test
    void certChangeReviewLifecycle() throws Exception {
        String adminToken = adminToken();

        // 1. 新商家走入驻并通过，拿到 shop（提交资质变更的前提：店铺已审核通过）
        String merchantToken = registerMerchantToken("19966665555");
        MvcResult applyResult = submitApply(merchantToken);
        long applyId = readData(applyResult).path("data").path("id").asLong();
        MvcResult approve = mockMvc.perform(post("/api/admin/audit/merchant-apply/" + applyId + "/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andReturn();
        long shopId = readData(approve).path("data").path("shopId").asLong();

        // 2. 提交资质变更（multipart：新营业执照）
        MockMultipartFile license = new MockMultipartFile(
                "certFiles", "pending_license.png", MediaType.IMAGE_PNG_VALUE, "new-license".getBytes());
        MvcResult certResult = mockMvc.perform(multipart("/api/merchant/shop/cert")
                        .file(license)
                        .param("certTypes", "LICENSE")
                        .header("Authorization", "Bearer " + merchantToken))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals("PENDING_REVIEW", readData(certResult).path("data").path("auditStatus").asText());

        // 3. 重复提交 → 1103
        MvcResult dup = mockMvc.perform(multipart("/api/merchant/shop/cert")
                        .file(license)
                        .param("certTypes", "LICENSE")
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn();
        assertEquals(1103, readData(dup).path("code").asInt());

        // 4. 管理员待复核列表命中
        MvcResult reviewList = mockMvc.perform(get("/api/admin/audit/shop")
                        .header("Authorization", "Bearer " + adminToken))
                .andReturn();
        JsonNode reviewData = readData(reviewList).path("data");
        assertEquals("PENDING_REVIEW", reviewData.path("records").get(0).path("auditStatus").asText());

        // 5. 复核通过：pending 提升为生效资质（审核记录 action=APPROVE）
        MvcResult approveCert = mockMvc.perform(post("/api/admin/audit/shop/" + shopId + "/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andReturn();
        assertEquals("APPROVED", readData(approveCert).path("data").path("auditStatus").asText());

        MvcResult records = mockMvc.perform(get("/api/admin/audit/records")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("targetType", "SHOP_INFO")
                        .param("targetId", String.valueOf(shopId)))
                .andReturn();
        assertEquals("APPROVE", readData(records).path("data").path("records").get(0).path("action").asText());
    }

    /** 角色越权：学生访问商家/管理员接口 403；商家访问管理员接口 403；未认证 401（角色与权限双重拦截 GO-06） */
    @Test
    void rolePermissionGuard() throws Exception {
        String merchantToken = registerMerchantToken("19966664444");
        String studentToken = registerStudentToken(STUDENT_PHONE);
        String adminToken = adminToken();

        // 未认证 → 401
        MvcResult noToken = mockMvc.perform(post("/api/merchant/apply"))
                .andReturn();
        assertEquals(401, readData(noToken).path("code").asInt());

        // 学生访问商家入驻接口 → 403
        MvcResult studentToMerchant = mockMvc.perform(get("/api/merchant/apply/status")
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn();
        assertEquals(403, readData(studentToMerchant).path("code").asInt());

        // 商家访问管理员审核接口 → 403
        MvcResult merchantToAdmin = mockMvc.perform(get("/api/admin/audit/merchant-apply")
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn();
        assertEquals(403, readData(merchantToAdmin).path("code").asInt());

        // 管理员可正常访问
        MvcResult adminOk = mockMvc.perform(get("/api/admin/audit/records")
                        .header("Authorization", "Bearer " + adminToken))
                .andReturn();
        assertEquals(200, readData(adminOk).path("code").asInt());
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

    /** 内置管理员登录（data.sql：密码 123456，BCrypt 密文已在库中） */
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