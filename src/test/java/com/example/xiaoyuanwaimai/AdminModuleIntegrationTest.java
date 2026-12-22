package com.example.xiaoyuanwaimai;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.xiaoyuanwaimai.audit.entity.AdminOperationLog;
import com.example.xiaoyuanwaimai.audit.mapper.AdminOperationLogMapper;
import com.example.xiaoyuanwaimai.order.entity.Orders;
import com.example.xiaoyuanwaimai.order.mapper.OrdersMapper;
import com.example.xiaoyuanwaimai.review.entity.Complaint;
import com.example.xiaoyuanwaimai.review.mapper.ComplaintMapper;
import com.example.xiaoyuanwaimai.shop.entity.Shop;
import com.example.xiaoyuanwaimai.shop.mapper.ShopMapper;
import com.example.xiaoyuanwaimai.user.entity.User;
import com.example.xiaoyuanwaimai.user.mapper.UserMapper;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * 阶段 9 集成测试：M09 后台管理（接口清单 60~65，FR-09-01~04）。
 * 用户管理（列表脱敏/筛选 + 封禁解封 + 操作日志 + 禁止封禁管理员 AC-10）、
 * 商家管理（列表脱敏/筛选 + 启用停用商铺 + 停用后学生端不可见 GO-06 + 操作日志）、
 * 订单监管（关键字/状态/店铺/日期筛选 + 手机号脱敏）、平台运营总览（今日单量/交易额/各计数）。
 * 角色越权：学生访问 /api/admin/** 一律 403。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminModuleIntegrationTest {

    private static final String ADMIN_PHONE = "13800000001";
    private static final String ADMIN_PWD = "123456";

    // data.sql：admin 用户1、学生2/3、商家4~6（各有店铺1~3、审核通过）、商家7（入驻待审核无店铺）；
    // 订单表样例若干（今日 create_time 2026-12-14），complaint 样例 1 条 RESOLVED

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private ShopMapper shopMapper;

    @Autowired
    private OrdersMapper ordersMapper;

    @Autowired
    private ComplaintMapper complaintMapper;

    @Autowired
    private AdminOperationLogMapper adminOperationLogMapper;

    /** 用户管理：列表脱敏 + 筛选 + 封禁/解封 + 操作日志 + 禁封管理员 */
    @Test
    void adminUserManageFullCycle() throws Exception {
        String admin = adminToken();

        // 1. 列表默认：手机号脱敏、角色/状态字段齐全（接口 60）
        JsonNode page = readData(mockMvc.perform(get("/api/admin/user")
                        .header("Authorization", "Bearer " + admin))
                .andReturn()).path("data");
        assertTrue(page.path("total").asLong() >= 7);
        JsonNode first = page.path("records").get(0);
        assertTrue(first.path("phone").asText().matches("\\d{3}\\*{4}\\d{4}"));
        assertTrue(first.path("role").asText().matches("STUDENT|MERCHANT|ADMIN"));
        assertTrue(first.path("status").asInt() == 0 || first.path("status").asInt() == 1);

        // 2. keyword 昵称筛选（扎啤 + STUDENT 限定后恰好 1 条：昵称「扎啤」的学生）
        JsonNode keywordPage = readData(mockMvc.perform(get("/api/admin/user")
                        .header("Authorization", "Bearer " + admin)
                        .param("keyword", "扎啤")
                        .param("role", "STUDENT"))
                .andReturn()).path("data");
        assertEquals(1, keywordPage.path("total").asLong());
        assertEquals("扎啤", keywordPage.path("records").get(0).path("nickname").asText());

        // 3. role 筛选：STUDENT 恰好 5 条（本地库学生 2/3/11/12/395）
        JsonNode studentPage = readData(mockMvc.perform(get("/api/admin/user")
                        .header("Authorization", "Bearer " + admin)
                        .param("role", "STUDENT"))
                .andReturn()).path("data");
        assertEquals(5, studentPage.path("total").asLong());

        // 4. 封禁用户2（接口 61）：响应 status=0，落库 0，写操作日志；登录被拒 1003
        MvcResult ban = mockMvc.perform(put("/api/admin/user/2/status")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": 0}
                                """))
                .andReturn();
        assertEquals(200, readData(ban).path("code").asInt());
        assertEquals(0, readData(ban).path("data").path("status").asInt());
        assertEquals(0, userMapper.selectById(2L).getStatus());
        assertLog(AdminOperationLog.class, "DISABLE_USER", "USER", 2L);
        assertEquals(1003, readData(mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "13800001111", "password": "123456"}
                                """))
                .andReturn()).path("code").asInt());

        // 5. 解封用户2（接口 61）：status=1
        MvcResult unban = mockMvc.perform(put("/api/admin/user/2/status")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": 1}
                                """))
                .andReturn();
        assertEquals(1, readData(unban).path("data").path("status").asInt());
        assertEquals(1, userMapper.selectById(2L).getStatus());
        assertLog(AdminOperationLog.class, "ENABLE_USER", "USER", 2L);

        // 6. 禁止封禁管理员（AC-10 合理受限）：403
        assertEquals(403, readData(mockMvc.perform(put("/api/admin/user/1/status")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": 0}
                                """))
                .andReturn()).path("code").asInt());
        // 用户不存在 → 404
        assertEquals(404, readData(mockMvc.perform(put("/api/admin/user/999999/status")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": 0}
                                """))
                .andReturn()).path("code").asInt());
        // status 非法 → 400
        assertEquals(400, readData(mockMvc.perform(put("/api/admin/user/2/status")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": 2}
                                """))
                .andReturn()).path("code").asInt());
    }

    /** 商家管理：列表脱敏 + 筛选 + 停用/启用 + GO-06 联动 + 操作日志 */
    @Test
    void adminShopManageFullCycle() throws Exception {
        String admin = adminToken();

        // 1. 列表默认：经营者手机号脱敏、全量店铺可见（含未审核/停用，GO-06 管控入口）
        JsonNode page = readData(mockMvc.perform(get("/api/admin/shop")
                        .header("Authorization", "Bearer " + admin))
                .andReturn()).path("data");
        assertTrue(page.path("total").asLong() >= 3);
        JsonNode first = page.path("records").get(0);
        assertTrue(first.path("ownerPhone").isNull()
                        || first.path("ownerPhone").asText().matches("\\d{3}\\*{4}\\d{4}"));
        assertTrue(first.path("auditStatus").asText().matches("PENDING|APPROVED|REJECTED|PENDING_REVIEW"));
        assertTrue(first.path("monthSales").asInt() >= 0);

        // 2. keyword=扎啤 筛选到店1（扎啤餐厅）
        JsonNode kp = readData(mockMvc.perform(get("/api/admin/shop")
                        .header("Authorization", "Bearer " + admin)
                        .param("keyword", "扎啤"))
                .andReturn()).path("data");
        assertTrue(kp.path("total").asLong() >= 1);

        // 3. 停用店1（接口 63，FR-09-01）：响应 id+status=0
        MvcResult disable = mockMvc.perform(put("/api/admin/shop/1/status")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": 0}
                                """))
                .andReturn();
        assertEquals(200, readData(disable).path("code").asInt());
        assertEquals(1L, readData(disable).path("data").path("id").asLong());
        assertEquals(0, readData(disable).path("data").path("status").asInt());
        assertEquals(0, shopMapper.selectById(1L).getStatus());
        assertLog(AdminOperationLog.class, "DISABLE_SHOP", "SHOP", 1L);

        // 越权校验：学生登录访问 /api/admin/** 一律 403
        JsonNode stu = registerStudent("19988890911", "监管测试生");
        String stuToken = stu.path("token").asText();
        assertEquals(403, readData(mockMvc.perform(get("/api/admin/shop")
                        .header("Authorization", "Bearer " + stuToken))
                .andReturn()).path("code").asInt());
        assertEquals(403, readData(mockMvc.perform(get("/api/admin/statistics/overview")
                        .header("Authorization", "Bearer " + stuToken))
                .andReturn()).path("code").asInt());

        // 4. 店铺不存在 → 1201
        assertEquals(1201, readData(mockMvc.perform(put("/api/admin/shop/999999/status")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": 0}
                                """))
                .andReturn()).path("code").asInt());

        // 5. 启用店1（接口 63）
        MvcResult enable = mockMvc.perform(put("/api/admin/shop/1/status")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": 1}
                                """))
                .andReturn();
        assertEquals(1, readData(enable).path("data").path("status").asInt());
        assertEquals(1, shopMapper.selectById(1L).getStatus());
        assertLog(AdminOperationLog.class, "ENABLE_SHOP", "SHOP", 1L);
    }

    /** 订单监管：关键字（单号/手机号）、状态、店铺、日期筛选 + 手机号脱敏 */
    @Test
    void adminOrderFilter() throws Exception {
        String admin = adminToken();

        // 1. 关键字=订单号（data.sql 订单1：202612140900000010001）→ 命中订单1
        JsonNode byNo = readData(mockMvc.perform(get("/api/admin/order")
                        .header("Authorization", "Bearer " + admin)
                        .param("keyword", "202612140900000010001"))
                .andReturn()).path("data");
        assertTrue(byNo.path("total").asLong() >= 1);
        JsonNode r0 = byNo.path("records").path(0);
        assertTrue(r0.path("orderNo").asText().contains("202612140900000010001"));
        assertTrue(r0.path("userPhone").asText().matches("\\d{3}\\*{4}\\d{4}"));
        assertTrue(r0.path("shopName").asText().length() > 0);
        assertTrue(r0.path("totalAmount").asLong() > 0);
        assertTrue(r0.path("status").asText().length() > 0);

        // 2. 关键字=手机号（13800001111 阿豪）→ 命中其订单
        JsonNode byPhone = readData(mockMvc.perform(get("/api/admin/order")
                        .header("Authorization", "Bearer " + admin)
                        .param("keyword", "13800001111"))
                .andReturn()).path("data");
        assertTrue(byPhone.path("total").asLong() >= 1);

        // 3. status=COMPLETED 筛选
        JsonNode byStatus = readData(mockMvc.perform(get("/api/admin/order")
                        .header("Authorization", "Bearer " + admin)
                        .param("status", "COMPLETED"))
                .andReturn()).path("data");
        assertTrue(byStatus.path("total").asLong() >= 1);

        // 4. shopId=1 限定店1订单（data.sql 订单1属于店1）
        JsonNode byShop = readData(mockMvc.perform(get("/api/admin/order")
                        .header("Authorization", "Bearer " + admin)
                        .param("shopId", "1"))
                .andReturn()).path("data");
        assertTrue(byShop.path("total").asLong() >= 1);

        // 5. date 非法格式 → 400（AC-14）
        assertEquals(400, readData(mockMvc.perform(get("/api/admin/order")
                        .header("Authorization", "Bearer " + admin)
                        .param("date", "2026/12/14"))
                .andReturn()).path("code").asInt());
    }

    /** 平台运营总览（接口 65，FR-09-04）：今日单量/交易额/店铺数/用户数/待审核/待处理投诉 */
    @Test
    void statisticsOverview() throws Exception {
        String admin = adminToken();

        // 1. data.sql 基准盘点
        JsonNode overview = readData(mockMvc.perform(get("/api/admin/statistics/overview")
                        .header("Authorization", "Bearer " + admin))
                .andReturn()).path("data");
        // 今日订单（data.sql 多笔 create_time=2026-12-14，脚本按当日生成，断言 ≥1）
        assertTrue(overview.path("todayOrderCount").asLong() >= 1);
        assertTrue(overview.path("todayAmount").asLong() > 0, "今日交易额应大于 0（分）");
        // 本地库盘点：9 家店铺、16 个用户、入驻 PENDING 1 + 资质 PENDING_REVIEW 1 = 待审核 2、投诉样例 RESOLVED → 0
        assertEquals(Long.valueOf(9L), overview.path("shopCount").asLong(), "本地库共 9 家店铺");
        assertEquals(Long.valueOf(16L), overview.path("userCount").asLong(), "本地库共 16 个用户");
        // 待审核：入驻 PENDING 1 条 + 店4 资质 PENDING_REVIEW 1 条 → 2
        assertEquals(Long.valueOf(2L), overview.path("pendingAuditCount").asLong(),
                "待审核=入驻PENDING+资质PENDING_REVIEW，本地库为 1+1=2");
        // 待处理投诉：本地库样例均为 RESOLVED → 0
        assertEquals(Long.valueOf(0L), overview.path("pendingComplaintCount").asLong());

        // 2. 新增一笔今日订单 + 1 条 PENDING 投诉 + 1 家待审核申请后重新盘点差异
        long uid = registerStudent("19988890912", "盘点员").path("userId").asLong();
        long newOrderId = insertOrder(uid, 1L, genOrderNo(), "COMPLETED");
        JsonNode c = readData(mockMvc.perform(post("/api/review/complaint")
                        .header("Authorization", "Bearer " + registerStudentTokenAgain("19988890912"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shopId": 1, "reasonType": "SERVICE", "content": "总览盘点的投诉"}
                                """))
                .andReturn());
        assertEquals(200, c.path("code").asInt());
        JsonNode overview2 = readData(mockMvc.perform(get("/api/admin/statistics/overview")
                        .header("Authorization", "Bearer " + admin))
                .andReturn()).path("data");
        assertEquals(overview.path("todayOrderCount").asLong() + 1, overview2.path("todayOrderCount").asLong());
        assertEquals(1L, overview2.path("pendingComplaintCount").asLong());
        assertTrue(ordersMapper.selectById(newOrderId) != null);
    }

    // ==================== 辅助 ====================

    private void assertLog(Class<?> clazz, String action, String targetType, Long targetId) {
        long n = adminOperationLogMapper.selectCount(new LambdaQueryWrapper<AdminOperationLog>()
                .eq(AdminOperationLog::getAction, action)
                .eq(AdminOperationLog::getTargetType, targetType)
                .eq(AdminOperationLog::getTargetId, targetId));
        assertTrue(n >= 1, "应写入 admin_operation_log：" + action);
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

    /** 登录并返回 token 字符串 */
    private String registerStudentTokenAgain(String phone) throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "%s", "password": "abc123456"}
                                """.formatted(phone)))
                .andReturn();
        return readData(login).path("data").path("token").asText();
    }

    private JsonNode registerStudent(String phone, String nickname) throws Exception {
        MvcResult reg = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "%s", "password": "abc123456", "nickname": "%s", "role": "STUDENT"}
                                """.formatted(phone, nickname)))
                .andReturn();
        return readData(reg).path("data");
    }

    /** 直接落库一笔今日订单，返回订单 id */
    private long insertOrder(long userId, long shopId, String orderNo, String status) {
        Orders order = new Orders();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setShopId(shopId);
        order.setReceiverName("监管测试");
        order.setReceiverPhone("13811112222");
        order.setReceiverAddress("东区宿舍 3 栋 502");
        order.setRemark("监管统计测试");
        order.setDeliveryType("SELF_DELIVERY");
        order.setDishAmount(2200L);
        order.setDeliveryFee(200L);
        order.setTotalAmount(2400L);
        order.setStatus(status);
        order.setVersion(0);
        order.setCreateTime(LocalDateTime.now());
        order.setPayTime(LocalDateTime.now());
        ordersMapper.insert(order);
        return order.getId();
    }

    private String genOrderNo() {
        return String.format("%021d", System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(1000));
    }

    private JsonNode readData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}