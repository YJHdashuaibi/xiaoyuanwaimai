package com.example.xiaoyuanwaimai;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.xiaoyuanwaimai.audit.entity.AdminOperationLog;
import com.example.xiaoyuanwaimai.audit.mapper.AdminOperationLogMapper;
import com.example.xiaoyuanwaimai.order.entity.Orders;
import com.example.xiaoyuanwaimai.order.mapper.OrdersMapper;
import com.example.xiaoyuanwaimai.review.entity.Complaint;
import com.example.xiaoyuanwaimai.review.entity.Review;
import com.example.xiaoyuanwaimai.review.mapper.ComplaintMapper;
import com.example.xiaoyuanwaimai.review.mapper.ReviewMapper;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * 阶段 8 集成测试：M08 评价投诉（接口清单 54~59，FR-08-01~04）。
 * 学生端：提交评价（仅已完成/一单一评/本人隔离/店铺平均分冗余聚合）、店铺评价列表（昵称脱敏「阿**」）、
 *         提交投诉（原因合法/店铺存在/关联订单本人）、我的投诉列表（本人数据隔离 + 状态筛选）；
 * 管理员端：投诉处理列表（默认 PENDING 队列/手机号脱敏）、处理投诉（状态机/重复处理 1702）、OFF_SHELF 联动下架店铺 + 操作日志。
 * @Transactional：测试事务整体回滚，不污染 data.sql 样例数据。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReviewModuleIntegrationTest {

    private static final String ADMIN_PHONE = "13800000001";
    private static final String ADMIN_PWD = "123456";

    // data.sql：店 1 扎啤餐厅（overall_rating 4.5）、用户 2 扎啤 review 订单1 五星 1 条、
    // 用户 3 小美 complaint 订单1 SERVICE 状态 RESOLVED 1 条

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ShopMapper shopMapper;

    @Autowired
    private OrdersMapper ordersMapper;

    @Autowired
    private ReviewMapper reviewMapper;

    @Autowired
    private ComplaintMapper complaintMapper;

    @Autowired
    private AdminOperationLogMapper adminOperationLogMapper;

    /** 学生端评价闭环（接口 54/55）：提交评价 → 重复/未完成/非本人/不存在 → 列表脱敏 → 平均分冗余聚合 */
    @Test
    void studentReviewFullCycle() throws Exception {
        JsonNode a = registerStudent("19988880601", "张三");
        String tokenA = a.path("token").asText();
        long uidA = a.path("userId").asLong();
        JsonNode b = registerStudent("19988880602", "李四");
        String tokenB = b.path("token").asText();

        // 已完成订单 O1（A 的）+ 未完成订单 O2（A 的）用于状态校验
        long orderA = insertOrder(uidA, 1L, "202612170900000888001", "COMPLETED");
        long orderInProgress = insertOrder(uidA, 1L, "202612171000000888002", "PENDING_ACCEPT");

        // 1. 提交评价成功（接口 54）：响应含 id/orderId/rating/content/createTime
        MvcResult ok = mockMvc.perform(post("/api/review")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId": %d, "rating": 3, "content": "味道不错，就是有点咸"}
                                """.formatted(orderA)))
                .andReturn();
        JsonNode rv = readData(ok).path("data");
        assertEquals(200, readData(ok).path("code").asInt());
        assertTrue(rv.path("id").asLong() > 0);
        assertEquals(orderA, rv.path("orderId").asLong());
        assertEquals(3, rv.path("rating").asInt());
        assertTrue(rv.path("createTime").asText().matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}"));

        // 2. 重复评价 → 1601（一单一评，uk_review_order）
        assertEquals(1601, readData(mockMvc.perform(post("/api/review")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId": %d, "rating": 5, "content": "再来一条"}
                                """.formatted(orderA)))
                .andReturn()).path("code").asInt());

        // 3. 未完成订单评价 → 1602（FR-08-01）
        assertEquals(1602, readData(mockMvc.perform(post("/api/review")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId": %d, "rating": 4, "content": "还没吃完"}
                                """.formatted(orderInProgress)))
                .andReturn()).path("code").asInt());

        // 4. 非本人订单评价 → 1505（AC-10 防水平越权）
        assertEquals(1505, readData(mockMvc.perform(post("/api/review")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId": %d, "rating": 5, "content": "替人评价"}
                                """.formatted(orderA)))
                .andReturn()).path("code").asInt());

        // 5. 订单不存在 → 1501
        assertEquals(1501, readData(mockMvc.perform(post("/api/review")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId": 999999, "rating": 5, "content": "不存在"}
                                """.formatted()))
                .andReturn()).path("code").asInt());

        // 6. 参数校验：评分越界 → 400
        assertEquals(400, readData(mockMvc.perform(post("/api/review")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId": %d, "rating": 6, "content": "越界"}
                                """.formatted(orderA)))
                .andReturn()).path("code").asInt());
        assertEquals(400, readData(mockMvc.perform(post("/api/review")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId": %d, "rating": 0, "content": "越界"}
                                """.formatted(orderA)))
                .andReturn()).path("code").asInt());

        // 7. 店铺评价列表（接口 55）：data.sql 扎啤五星 1 条 + 本条张三三星 = 2 条，昵称脱敏「扎**」「张**」
        JsonNode list = readData(mockMvc.perform(get("/api/review/shop/1")
                        .header("Authorization", "Bearer " + tokenA))
                .andReturn()).path("data");
        assertEquals(2, list.path("total").asInt());
        assertEquals(2, list.path("records").size());
        assertTrue(StreamSupport.stream(list.path("records").spliterator(), false)
                        .anyMatch(r -> "扎**".equals(r.path("userNickname").asText())));
        assertTrue(StreamSupport.stream(list.path("records").spliterator(), false)
                        .anyMatch(r -> "张**".equals(r.path("userNickname").asText())));
        // 新评价（3 星）应排在按时间倒序首位
        assertEquals(3, list.path("records").get(0).path("rating").asInt());

        // 8. 评价成功同步店铺整体评分（数据库设计文档 §5.6 冗余聚合）：avg(5, 3) = 4.0
        Shop shop = shopMapper.selectById(1L);
        assertTrue(shop.getOverallRating() != null
                        && shop.getOverallRating().compareTo(new BigDecimal("4.0")) == 0,
                "店铺整体评分应更新为评价均分 4.0");

        // 9. 未登录访问评价列表 → 401；商家可查看公开列表（登录即可）
        assertEquals(401, readData(mockMvc.perform(get("/api/review/shop/1")).andReturn()).path("code").asInt());
    }

    /** 投诉提交与我的列表（接口 56/57）：校验顺序 + 本人数据隔离 + 状态筛选 */
    @Test
    void studentComplaintSubmitAndMine() throws Exception {
        JsonNode a = registerStudent("19988880611", "王五");
        String tokenA = a.path("token").asText();
        long uidA = a.path("userId").asLong();
        JsonNode b = registerStudent("19988880612", "赵六");
        String tokenB = b.path("token").asText();
        long orderA = insertOrder(uidA, 1L, "202612171100000888003", "COMPLETED");

        // 1. 提交投诉成功（接口 56）：编号 CP 前缀 + PENDING
        MvcResult c1 = mockMvc.perform(post("/api/review/complaint")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shopId": 1, "reasonType": "SERVICE", "content": "出餐太慢，等了一个小时",
                                 "images": ["/uploads/complaint/1.png"]}
                                """))
                .andReturn();
        JsonNode rv = readData(c1).path("data");
        assertEquals(200, readData(c1).path("code").asInt());
        assertTrue(rv.path("id").asLong() > 0);
        assertTrue(rv.path("complaintNo").asText().matches("CP\\d{14}\\d{5}"), "投诉编号格式 CPyyyyMMddHHmmssXXXXX");
        assertEquals("PENDING", rv.path("status").asText());
        long complaintId = rv.path("id").asLong();

        // 2. 关联本人已完成订单投诉 → 成功
        assertEquals(200, readData(mockMvc.perform(post("/api/review/complaint")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shopId": 1, "orderId": %d, "reasonType": "FOOD_SAFETY", "content": "入口有异物"}
                                """.formatted(orderA)))
                .andReturn()).path("code").asInt());

        // 3. 原因类型非法 → 400
        assertEquals(400, readData(mockMvc.perform(post("/api/review/complaint")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shopId": 1, "reasonType": "XXX", "content": "乱填类型"}
                                """))
                .andReturn()).path("code").asInt());

        // 4. 店铺不存在 → 1201
        assertEquals(1201, readData(mockMvc.perform(post("/api/review/complaint")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shopId": 999999, "reasonType": "SERVICE", "content": "店铺不存在"}
                                """))
                .andReturn()).path("code").asInt());

        // 5. 关联订单不存在 → 1501
        assertEquals(1501, readData(mockMvc.perform(post("/api/review/complaint")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shopId": 1, "orderId": 999999, "reasonType": "SERVICE", "content": "订单不存在"}
                                """))
                .andReturn()).path("code").asInt());

        // 6. 关联他人订单投诉 → 1505（B 投诉 A 的订单）
        assertEquals(1505, readData(mockMvc.perform(post("/api/review/complaint")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shopId": 1, "orderId": %d, "reasonType": "SERVICE", "content": "帮人投诉"}
                                """.formatted(orderA)))
                .andReturn()).path("code").asInt());

        // 7. 我的投诉列表（接口 57）：本人 2 条（不含 data.sql 小美的投诉），店铺名/编号/状态齐全
        JsonNode mine = readData(mockMvc.perform(get("/api/review/complaint/mine")
                        .header("Authorization", "Bearer " + tokenA))
                .andReturn()).path("data");
        assertEquals(2, mine.path("total").asInt());
        JsonNode first = mine.path("records").get(0);
        assertEquals("扎啤餐厅", first.path("shopName").asText());
        assertTrue(first.path("complaintNo").asText().startsWith("CP"));
        assertEquals("PENDING", first.path("status").asText());
        assertTrue(first.path("reasonType").asText().matches("SERVICE|FOOD_SAFETY|DELIVERY|PRICE|OTHER"));

        // 8. 状态筛选：PENDING 命中 2 条，RESOLVED 命中 0 条
        assertEquals(2, readData(mockMvc.perform(get("/api/review/complaint/mine")
                        .header("Authorization", "Bearer " + tokenA)
                        .param("status", "PENDING"))
                .andReturn()).path("data").path("total").asInt());
        assertEquals(0, readData(mockMvc.perform(get("/api/review/complaint/mine")
                        .header("Authorization", "Bearer " + tokenA)
                        .param("status", "RESOLVED"))
                .andReturn()).path("data").path("total").asInt());

        // 9. 角色越权：学生访问管理员投诉接口 → 403
        assertEquals(403, readData(mockMvc.perform(get("/api/admin/complaint")
                        .header("Authorization", "Bearer " + tokenA))
                .andReturn()).path("code").asInt());
        // data.sql 样例投诉仍存在（本人隔离），管理员列表 PENDING 应包含本条新投诉
        Complaint dbComplaint = complaintMapper.selectById(complaintId);
        assertEquals("PENDING", dbComplaint.getStatus());
        assertEquals(1L, dbComplaint.getShopId());
    }

    /** 管理员投诉处理（接口 58/59）：默认 PENDING 队列、手机号脱敏、处理状态机、重复处理 1702、OFF_SHELF 联动下架 */
    @Test
    void adminComplaintHandleAndOffShelf() throws Exception {
        JsonNode a = registerStudent("19988880621", "钱七");
        String tokenA = a.path("token").asText();
        String admin = adminToken();

        // 学生提交投诉 C1（PENDING）
        MvcResult c1 = mockMvc.perform(post("/api/review/complaint")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shopId": 1, "reasonType": "DELIVERY", "content": "漏送了一份米饭",
                                 "images": ["/uploads/complaint/a.png", "/uploads/complaint/b.png"]}
                                """))
                .andReturn();
        long complaintId = readData(c1).path("data").path("id").asLong();

        // 1. 管理员列表（接口 58）默认返回 PENDING 队列，投诉人手机号脱敏
        JsonNode adminList = readData(mockMvc.perform(get("/api/admin/complaint")
                        .header("Authorization", "Bearer " + admin))
                .andReturn()).path("data");
        assertEquals(1, adminList.path("total").asInt(), "默认仅返回 PENDING 未处理队列");
        JsonNode rec = adminList.path("records").get(0);
        assertEquals(complaintId, rec.path("id").asLong());
        assertEquals(1, rec.path("shopId").asLong());
        assertEquals("扎啤餐厅", rec.path("shopName").asText());
        assertTrue(rec.path("userPhone").asText().matches("\\d{3}\\*{4}\\d{4}"), "投诉人手机号应脱敏（NFR-07）");
        assertEquals(2, rec.path("images").size(), "截图逗号拼接存储，返回数组");
        assertEquals("PENDING", rec.path("status").asText());

        // 2. 已处理样例投诉（data.sql 小美 RESOLVED）在 RESOLVED 队列可见，手机号 138****2222
        JsonNode resolvedList = readData(mockMvc.perform(get("/api/admin/complaint")
                        .header("Authorization", "Bearer " + admin)
                        .param("status", "RESOLVED"))
                .andReturn()).path("data");
        assertEquals(1, resolvedList.path("total").asInt());
        assertEquals("138****2222", resolvedList.path("records").get(0).path("userPhone").asText());

        // 3. 处理投诉（接口 59）：PENDING → RESOLVED + handleTime
        MvcResult h1 = mockMvc.perform(post("/api/admin/complaint/" + complaintId + "/handle")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"result": "已与商家协调补送并致歉", "action": "WARN"}
                                """))
                .andReturn();
        JsonNode hv = readData(h1).path("data");
        assertEquals("RESOLVED", hv.path("status").asText());
        assertTrue(hv.path("handleTime").asText().matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}"));
        Complaint handled = complaintMapper.selectById(complaintId);
        assertEquals("RESOLVED", handled.getStatus());
        assertEquals("已与商家协调补送并致歉", handled.getResult());
        assertTrue(handled.getHandleTime() != null);

        // 4. 重复处理 → 1702（FR-08-03 状态机）
        assertEquals(1702, readData(mockMvc.perform(post("/api/admin/complaint/" + complaintId + "/handle")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"result": "再次处理", "action": "NONE"}
                                """))
                .andReturn()).path("code").asInt());

        // 5. 投诉不存在 → 1701
        assertEquals(1701, readData(mockMvc.perform(post("/api/admin/complaint/999999/handle")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"result": "不存在也处理", "action": "NONE"}
                                """))
                .andReturn()).path("code").asInt());

        // 6. action 非法 → 400（新提交一条 PENDING 投诉，避免已处理状态先命中 1702）
        MvcResult cBad = mockMvc.perform(post("/api/review/complaint")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shopId": 1, "reasonType": "OTHER", "content": "非法动作校验用"}
                                """))
                .andReturn();
        long badId = readData(cBad).path("data").path("id").asLong();
        assertEquals(400, readData(mockMvc.perform(post("/api/admin/complaint/" + badId + "/handle")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"result": "非法动作", "action": "DELETE"}
                                """))
                .andReturn()).path("code").asInt());

        // ============ OFF_SHELF 联动下架 ============
        // 6.1 创建新店（审批通过启用）供下架验证，不影响店 1
        String merchantToken = registerMerchantToken("19988880631");
        long newShopId = approveShop(merchantToken);
        MvcResult c2 = mockMvc.perform(post("/api/review/complaint")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shopId": %d, "reasonType": "FOOD_SAFETY", "content": "发现鼠患，严重积垢"}
                                """.formatted(newShopId)))
                .andReturn();
        long c2Id = readData(c2).path("data").path("id").asLong();

        // 6.2 OFF_SHELF：店铺 status 置为停用 + 写 admin_operation_log（NFR-08）
        MvcResult h2 = mockMvc.perform(post("/api/admin/complaint/" + c2Id + "/handle")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"result": "存在重大食品安全隐患，依规下架停业整顿", "action": "OFF_SHELF"}
                                """))
                .andReturn();
        assertEquals("RESOLVED", readData(h2).path("data").path("status").asText());
        assertEquals(0, shopMapper.selectById(newShopId).getStatus(), "OFF_SHELF 应联动将店铺置为停用");

        // 6.3 操作日志留痕：action=DISABLE_SHOP，target=SHOP
        long logCount = adminOperationLogMapper.selectCount(new LambdaQueryWrapper<AdminOperationLog>()
                .eq(AdminOperationLog::getAction, "DISABLE_SHOP")
                .eq(AdminOperationLog::getTargetType, "SHOP")
                .eq(AdminOperationLog::getTargetId, newShopId));
        assertEquals(1, logCount, "OFF_SHELF 应写入 admin_operation_log（NFR-08）");
        // 仅下架店铺，不删除投诉数据
        assertEquals("RESOLVED", complaintMapper.selectById(c2Id).getStatus());

        // 7. 营业中的店 1 未受影响（事务隔离快照内仅操作新店）
        assertEquals(1, shopMapper.selectById(1L).getStatus());
    }

    /** 评价列表排序与分页格式对齐（接口设计文档 §1.4 PageResult） */
    @Test
    void reviewPaginationShape() throws Exception {
        JsonNode a = registerStudent("19988880641", "周八");
        String tokenA = a.path("token").asText();
        long uidA = a.path("userId").asLong();
        long orderA = insertOrder(uidA, 1L, "202612171200000888004", "COMPLETED");
        mockMvc.perform(post("/api/review")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId": %d, "rating": 4, "content": "补一条评价验证分页"}
                                """.formatted(orderA)))
                .andReturn();
        JsonNode page = readData(mockMvc.perform(get("/api/review/shop/1")
                        .header("Authorization", "Bearer " + tokenA)
                        .param("page", "1")
                        .param("size", "1"))
                .andReturn()).path("data");
        assertEquals(2, page.path("total").asInt());
        assertEquals(1, page.path("page").asInt());
        assertEquals(1, page.path("size").asInt());
        assertEquals(1, page.path("records").size());
    }

    // ==================== 辅助 ====================

    /** 注册商家 → 入驻申请 → 管理员审批通过，返回新店 id（复用 M02 闭环，multipart 一致） */
    private long approveShop(String merchantToken) throws Exception {
        MockMultipartFile license = new MockMultipartFile(
                "certFiles", "business_license.png", MediaType.IMAGE_PNG_VALUE, "lic".getBytes());
        MockMultipartFile foodCert = new MockMultipartFile(
                "certFiles", "food_cert.png", MediaType.IMAGE_PNG_VALUE, "food".getBytes());
        MvcResult apply = mockMvc.perform(multipart("/api/merchant/apply")
                        .file(license)
                        .file(foodCert)
                        .param("shopName", "测试风味小店")
                        .param("shopAddress", "大学城美食街 66 号")
                        .param("shopCategory", "FAST_FOOD")
                        .param("contactName", "测试")
                        .param("contactPhone", "13700009999")
                        .param("description", "投诉下架测试用")
                        .param("certTypes", "LICENSE")
                        .param("certTypes", "FOOD_CERT")
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn();
        long applyId = readData(apply).path("data").path("id").asLong();
        MvcResult approve = mockMvc.perform(post("/api/admin/audit/merchant-apply/" + applyId + "/approve")
                        .header("Authorization", "Bearer " + adminToken()))
                .andReturn();
        return readData(approve).path("data").path("shopId").asLong();
    }

    /** 直接落库一单订单（评价/投诉关联校验用），返回订单 id */
    private long insertOrder(long userId, long shopId, String orderNo, String status) {
        Orders order = new Orders();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setShopId(shopId);
        order.setReceiverName("测试同学");
        order.setReceiverPhone("13811112222");
        order.setReceiverAddress("东区宿舍 3 栋 502");
        order.setRemark("测试订单");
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

    private String adminToken() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "%s", "password": "%s"}
                                """.formatted(ADMIN_PHONE, ADMIN_PWD)))
                .andReturn();
        return readData(login).path("data").path("token").asText();
    }

    private String registerMerchantToken(String phone) throws Exception {
        MvcResult reg = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "%s", "password": "abc123456", "nickname": "测试商家", "role": "MERCHANT"}
                                """.formatted(phone)))
                .andReturn();
        return readData(reg).path("data").path("token").asText();
    }

    /** 注册学生并返回注册响应 data（含 userId + token），昵称可控以便验证脱敏 */
    private JsonNode registerStudent(String phone, String nickname) throws Exception {
        MvcResult reg = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "%s", "password": "abc123456", "nickname": "%s", "role": "STUDENT"}
                                """.formatted(phone, nickname)))
                .andReturn();
        return readData(reg).path("data");
    }

    private JsonNode readData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}