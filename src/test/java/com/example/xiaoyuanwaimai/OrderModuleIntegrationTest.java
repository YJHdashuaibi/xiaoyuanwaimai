package com.example.xiaoyuanwaimai;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.xiaoyuanwaimai.order.entity.OrderItem;
import com.example.xiaoyuanwaimai.order.entity.OrderStatusLog;
import com.example.xiaoyuanwaimai.order.entity.Orders;
import com.example.xiaoyuanwaimai.order.mapper.OrderItemMapper;
import com.example.xiaoyuanwaimai.order.mapper.OrderStatusLogMapper;
import com.example.xiaoyuanwaimai.order.mapper.OrdersMapper;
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

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * 阶段 7 集成测试：M07 订单管理（接口清单 45~53）。
 * 学生端：我的订单列表/详情（时间线+脱敏）/取消/确认收货 + 1501/1505/1502/400 错误码、状态筛选；
 * 商家端：本店列表/详情/接单/出餐（预计时间）/统计（口径精确断言）+ 跨店 1505、学生越权 403。
 * @Transactional：测试事务整体回滚，不污染 data.sql 样例数据。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OrderModuleIntegrationTest {

    private static final String ADMIN_PHONE = "13800000001";
    private static final String ADMIN_PWD = "123456";
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // data.sql：学生 2 扎啤、店 1 扎啤餐厅、菜品 1 黑椒牛柳饭 2200 分 / 4 鸡米花 900 分 / 2 至尊鸡扒饭 1800 分

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ShopMapper shopMapper;

    @Autowired
    private OrdersMapper ordersMapper;

    @Autowired
    private OrderItemMapper orderItemMapper;

    @Autowired
    private OrderStatusLogMapper orderStatusLogMapper;

    /** 学生端闭环（接口 45~48）：下单+支付 → 列表 PROCESSING → 详情时间线+脱敏 → 取消 → 确认收货 → 状态筛选 */
    @Test
    void studentOrderFullCycle() throws Exception {
        String tokenA = registerStudentToken("19988880901");
        String tokenB = registerStudentToken("19988880902");
        openAllDay(1L);
        long addressId = addAddress(tokenA);

        // 造两单：O1 用于取消，O2 用于确认收货（每单 2200x2 + 900x1 + 200 配送 = 5500）
        String no1 = "202612151100000777901";
        String no2 = "202612151200000777902";
        submitAndPay(tokenA, no1, addressId);
        submitAndPay(tokenA, no2, addressId);
        Orders o1 = ordersMapper.selectOne(new LambdaQueryWrapper<Orders>().eq(Orders::getOrderNo, no1));
        Orders o2 = ordersMapper.selectOne(new LambdaQueryWrapper<Orders>().eq(Orders::getOrderNo, no2));

        // 1. 我的订单列表（接口 45）：PROCESSING 进行中恰好命中两单
        JsonNode list = readData(mockMvc.perform(get("/api/order/list")
                        .header("Authorization", "Bearer " + tokenA)
                        .param("status", "PROCESSING"))
                .andReturn()).path("data");
        assertEquals(2, list.path("total").asInt());
        JsonNode rec = list.path("records").get(0);
        assertEquals("扎啤餐厅", rec.path("shopName").asText());
        assertEquals("黑椒牛柳饭x2、香脆鸡米花x1", rec.path("dishSummary").asText());
        assertEquals(5500, rec.path("totalAmount").asLong());
        assertTrue(rec.path("createTime").asText().matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}"));

        // 2. 订单详情（接口 46）：明细快照 + 状态时间线（CREATE → PAY_SUCCESS）+ 电话脱敏
        JsonNode detail = readData(mockMvc.perform(get("/api/order/" + o1.getId())
                        .header("Authorization", "Bearer " + tokenA))
                .andReturn()).path("data");
        assertEquals(no1, detail.path("orderNo").asText());
        assertEquals(5500, detail.path("totalAmount").asLong());
        assertEquals(200, detail.path("deliveryFee").asLong());
        assertEquals("PENDING_ACCEPT", detail.path("status").asText());
        assertEquals(2, detail.path("items").size());
        assertEquals("黑椒牛柳饭", detail.path("items").get(0).path("dishName").asText());
        assertEquals(2, detail.path("statusLogs").size());
        assertEquals("PAY_SUCCESS", detail.path("statusLogs").get(1).path("action").asText());
        assertEquals("199****0999", detail.path("receiverPhone").asText(), "收货电话应脱敏（NFR-07）");

        // 3. 非本人订单 → 1505（学生 B 查看学生 A 的订单）
        assertEquals(1505, readData(mockMvc.perform(get("/api/order/" + o1.getId())
                        .header("Authorization", "Bearer " + tokenB))
                .andReturn()).path("code").asInt());
        // 订单不存在 → 1501
        assertEquals(1501, readData(mockMvc.perform(get("/api/order/999999")
                        .header("Authorization", "Bearer " + tokenA))
                .andReturn()).path("code").asInt());

        // 4. 取消待接单订单（接口 47，FR-06-06）：PENDING_ACCEPT → CANCELLED，标记"用户取消"
        MvcResult cancel = mockMvc.perform(post("/api/order/" + o1.getId() + "/cancel")
                        .header("Authorization", "Bearer " + tokenA))
                .andReturn();
        assertEquals("CANCELLED", readData(cancel).path("data").path("status").asText());
        Orders cancelled = ordersMapper.selectById(o1.getId());
        assertEquals("CANCELLED", cancelled.getStatus());
        assertEquals("用户取消", cancelled.getCancelReason());
        // 已取消订单再次取消 → 1502
        assertEquals(1502, readData(mockMvc.perform(post("/api/order/" + o1.getId() + "/cancel")
                        .header("Authorization", "Bearer " + tokenA))
                .andReturn()).path("code").asInt());

        // 5. 确认收货（接口 48，FR-07-02）：先置 O2 为配送中，学生端仅 DELIVERING 可确认
        ordersMapper.update(null, new LambdaUpdateWrapper<Orders>()
                .eq(Orders::getId, o2.getId()).set(Orders::getStatus, "DELIVERING"));
        orderStatusLogMapper.insert(buildLog(o2.getId(), "PREPARING", "DELIVERING", "DELIVER", "MERCHANT", "商家接单出餐"));
        MvcResult complete = mockMvc.perform(post("/api/order/" + o2.getId() + "/complete")
                        .header("Authorization", "Bearer " + tokenA))
                .andReturn();
        assertEquals("COMPLETED", readData(complete).path("data").path("status").asText());
        assertEquals("COMPLETED", ordersMapper.selectById(o2.getId()).getStatus());
        // 未完成（已取消）订单直接确认收货 → 1502
        assertEquals(1502, readData(mockMvc.perform(post("/api/order/" + o1.getId() + "/complete")
                        .header("Authorization", "Bearer " + tokenA))
                .andReturn()).path("code").asInt());

        // 6. 状态筛选：CANCELLED 命中 O1、COMPLETED 命中 O2
        assertEquals(1, readData(mockMvc.perform(get("/api/order/list")
                        .header("Authorization", "Bearer " + tokenA)
                        .param("status", "CANCELLED"))
                .andReturn()).path("data").path("total").asInt());
        assertEquals(1, readData(mockMvc.perform(get("/api/order/list")
                        .header("Authorization", "Bearer " + tokenA)
                        .param("status", "COMPLETED"))
                .andReturn()).path("data").path("total").asInt());
        // 非法 status → 400
        assertEquals(400, readData(mockMvc.perform(get("/api/order/list")
                        .header("Authorization", "Bearer " + tokenA)
                        .param("status", "XXX"))
                .andReturn()).path("code").asInt());

        // 7. O1 状态时间线完整：CREATE/PAY_SUCCESS/CANCEL
        JsonNode cancelDetail = readData(mockMvc.perform(get("/api/order/" + o1.getId())
                        .header("Authorization", "Bearer " + tokenA))
                .andReturn()).path("data");
        assertEquals(3, cancelDetail.path("statusLogs").size());
        assertEquals("CANCEL", cancelDetail.path("statusLogs").get(2).path("action").asText());
    }

    /** 商家端（接口 49~53）：开本店 → 造待接单/制作中各一单 → 列表/详情 → 接单/出餐 → 统计精确断言 */
    @Test
    void merchantOrderFullCycle() throws Exception {
        String merchantToken = registerMerchantToken("19988880910");
        long shopId = approveShop(merchantToken);
        String otherMerchantToken = registerMerchantToken("19988880911");
        long otherShopId = approveShop(otherMerchantToken);

        // 本店订单 A：待接单，黑椒牛柳饭x2 = 4400 + 配送 200 = 4600（SELF_DELIVERY）
        long orderA = insertOrder(shopId, "202612151300000777903", "PENDING_ACCEPT",
                4400, 200, 4600, "SELF_DELIVERY");
        addItem(orderA, 1L, "黑椒牛柳饭", 2200, 2);
        // 本店订单 B：制作中，至尊鸡扒饭x1 = 2500（SELF_PICKUP 免配送费）
        long orderB = insertOrder(shopId, "202612151400000777904", "PREPARING",
                2500, 0, 2500, "SELF_PICKUP");
        addItem(orderB, 2L, "至尊鸡扒饭", 2500, 1);
        // 他店订单：供越权校验（店 otherShopId 下的一单）
        long otherOrder = insertOrder(otherShopId, "202612151500000777905", "PENDING_ACCEPT",
                1000, 0, 1000, "SELF_PICKUP");

        // 1. 本店列表（接口 49）：NEW=待接单 1 单 / PROCESSING=进行中 1 单 / 不传=全部 2 单
        JsonNode newList = readData(mockMvc.perform(get("/api/merchant/order/list")
                        .header("Authorization", "Bearer " + merchantToken)
                        .param("status", "NEW"))
                .andReturn()).path("data");
        assertEquals(1, newList.path("total").asInt());
        assertEquals("PENDING_ACCEPT", newList.path("records").get(0).path("status").asText());
        assertEquals("黑椒牛柳饭x2", newList.path("records").get(0).path("dishSummary").asText());
        assertEquals("138****2222", newList.path("records").get(0).path("receiverPhone").asText(),
                "商家端收货电话同样脱敏（NFR-07）");
        JsonNode processList = readData(mockMvc.perform(get("/api/merchant/order/list")
                        .header("Authorization", "Bearer " + merchantToken)
                        .param("status", "PROCESSING"))
                .andReturn()).path("data");
        assertEquals(1, processList.path("total").asInt());
        assertEquals("PREPARING", processList.path("records").get(0).path("status").asText());
        assertEquals(2, readData(mockMvc.perform(get("/api/merchant/order/list")
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn()).path("data").path("total").asInt());
        // 非法 status → 400
        assertEquals(400, readData(mockMvc.perform(get("/api/merchant/order/list")
                        .header("Authorization", "Bearer " + merchantToken)
                        .param("status", "BAD"))
                .andReturn()).path("code").asInt());

        // 2. 本店详情（接口 50）
        JsonNode detail = readData(mockMvc.perform(get("/api/merchant/order/" + orderA)
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn()).path("data");
        assertEquals("PENDING_ACCEPT", detail.path("status").asText());
        assertEquals(1, detail.path("items").size());
        // 跨店越权 → 1505 / 不存在 → 1501
        assertEquals(1505, readData(mockMvc.perform(get("/api/merchant/order/" + otherOrder)
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn()).path("code").asInt());
        assertEquals(1501, readData(mockMvc.perform(get("/api/merchant/order/999999")
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn()).path("code").asInt());

        // 3. 统计（接口 53，FR-07-06）：口径=今日创建的本店订单，todayAmount=4600+2500，todaySales=2+1，pendingAccept=1
        shopMapper.update(null, new LambdaUpdateWrapper<Shop>()
                .eq(Shop::getId, shopId).set(Shop::getMonthSales, 128));
        JsonNode stat = readData(mockMvc.perform(get("/api/merchant/order/statistics")
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn()).path("data");
        assertEquals(2, stat.path("todayOrderCount").asInt());
        assertEquals(7100, stat.path("todayAmount").asLong(), "4600 + 2500");
        assertEquals(3, stat.path("todaySales").asLong(), "O-A 2 份 + O-B 1 份");
        assertEquals(128, stat.path("monthSales").asInt(), "取 shop.month_sales 冗余（FR-05-01）");
        assertEquals(1, stat.path("pendingAcceptCount").asInt(), "本店仅 O-A 待接单");

        // 4. 接单（接口 51）：PENDING_ACCEPT → PREPARING，记录 acceptTime；重复接单 1502
        MvcResult accept = mockMvc.perform(post("/api/merchant/order/" + orderA + "/accept")
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn();
        assertEquals("PREPARING", readData(accept).path("data").path("status").asText());
        Orders accepted = ordersMapper.selectById(orderA);
        assertEquals("PREPARING", accepted.getStatus());
        assertNotNull(accepted.getAcceptTime(), "接单应记录 acceptTime");
        assertEquals(1502, readData(mockMvc.perform(post("/api/merchant/order/" + orderA + "/accept")
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn()).path("code").asInt());

        // 5. 出餐/配送（接口 52）：PREPARING → DELIVERING + estimatedTime = 当前时间 + 预计时长
        MvcResult deliver = mockMvc.perform(post("/api/merchant/order/" + orderB + "/deliver")
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn();
        JsonNode dv = readData(deliver).path("data");
        assertEquals("DELIVERING", dv.path("status").asText());
        LocalDateTime estimated = LocalDateTime.parse(dv.path("estimatedTime").asText(), DT);
        assertTrue(estimated.isAfter(LocalDateTime.now()), "预计送达/可取时间应在当前时间之后");
        assertEquals("DELIVERING", ordersMapper.selectById(orderB).getStatus());
        // 出餐仅限制作中订单：待接单订单出餐 → 1502
        assertEquals(1502, readData(mockMvc.perform(post("/api/merchant/order/" + otherOrder + "/deliver")
                        .header("Authorization", "Bearer " + otherMerchantToken))
                .andReturn()).path("code").asInt());

        // 6. 接单后统计 pendingAcceptCount 回落为 0
        JsonNode stat2 = readData(mockMvc.perform(get("/api/merchant/order/statistics")
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn()).path("data");
        assertEquals(0, stat2.path("pendingAcceptCount").asInt());

        // 7. 角色越权：学生访问商家订单接口 403
        String studentToken = registerStudentToken("19988880920");
        assertEquals(403, readData(mockMvc.perform(get("/api/merchant/order/statistics")
                        .header("Authorization", "Bearer " + studentToken))
                .andReturn()).path("code").asInt());
    }

    // ==================== 辅助 ====================

    /** 注册商家 → 入驻申请 → 管理员审批通过，返回新店 id（M02 闭环，multipart 一致） */
    private long approveShop(String merchantToken) throws Exception {
        MockMultipartFile license = new MockMultipartFile(
                "certFiles", "business_license.png", MediaType.IMAGE_PNG_VALUE, "lic".getBytes());
        MockMultipartFile foodCert = new MockMultipartFile(
                "certFiles", "food_cert.png", MediaType.IMAGE_PNG_VALUE, "food".getBytes());
        MvcResult apply = mockMvc.perform(multipart("/api/merchant/apply")
                        .file(license)
                        .file(foodCert)
                        .param("shopName", "测试快餐厅")
                        .param("shopAddress", "大学城美食街 99 号")
                        .param("shopCategory", "MEAL")
                        .param("contactName", "测试")
                        .param("contactPhone", "13700009999")
                        .param("description", "测试用")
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

    /** 下单 + 支付（复用阶段 6 支付链路），订单状态为支付后的待接单 */
    private void submitAndPay(String studentToken, String orderNo, long addressId) throws Exception {
        mockMvc.perform(post("/api/order/submit")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderNo": "%s", "shopId": 1, "addressId": %d,
                                 "deliveryType": "SELF_DELIVERY",
                                 "items": [{"dishId": 1, "quantity": 2}, {"dishId": 4, "quantity": 1}]}
                                """.formatted(orderNo, addressId)))
                .andReturn();
        mockMvc.perform(post("/api/payment/pay")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderNo\": \"%s\", \"payPassword\": \"123456\"}".formatted(orderNo)))
                .andReturn();
    }

    /** 直接落库一单本店订单（含收货快照 + 首两条状态日志），返回订单 id */
    private long insertOrder(long shopId, String orderNo, String status, long dishAmount,
                             long deliveryFee, long totalAmount, String deliveryType) {
        Orders order = new Orders();
        order.setOrderNo(orderNo);
        order.setUserId(2L);
        order.setShopId(shopId);
        order.setReceiverName("阿豪");
        order.setReceiverPhone("13811112222");
        order.setReceiverAddress("东区宿舍 3 栋 502");
        order.setRemark("不要辣");
        order.setDeliveryType(deliveryType);
        order.setDishAmount(dishAmount);
        order.setDeliveryFee(deliveryFee);
        order.setTotalAmount(totalAmount);
        order.setStatus(status);
        order.setVersion(0);
        order.setEstimatedTime(status.equals("PREPARING") ? LocalDateTime.now().plusMinutes(30) : null);
        order.setAcceptTime(status.equals("PREPARING") ? LocalDateTime.now() : null);
        order.setCreateTime(LocalDateTime.now());
        order.setPayTime(LocalDateTime.now());
        ordersMapper.insert(order);
        orderStatusLogMapper.insert(buildLog(order.getId(), null, "PENDING_PAYMENT", "CREATE", "USER", "下单生成"));
        orderStatusLogMapper.insert(buildLog(order.getId(), "PENDING_PAYMENT", "PENDING_ACCEPT", "PAY_SUCCESS", "USER", "模拟支付成功"));
        if ("PREPARING".equals(status)) {
            orderStatusLogMapper.insert(buildLog(order.getId(), "PENDING_ACCEPT", "PREPARING", "ACCEPT", "MERCHANT", "商家接单"));
        }
        return order.getId();
    }

    private void addItem(long orderId, long dishId, String dishName, long price, int qty) {
        OrderItem item = new OrderItem();
        item.setOrderId(orderId);
        item.setDishId(dishId);
        item.setDishName(dishName);
        item.setDishPrice(price);
        item.setQuantity(qty);
        item.setSubtotal(price * qty);
        orderItemMapper.insert(item);
    }

    private OrderStatusLog buildLog(long orderId, String from, String to, String action,
                                    String operatorType, String remark) {
        OrderStatusLog log = new OrderStatusLog();
        log.setOrderId(orderId);
        log.setFromStatus(from);
        log.setToStatus(to);
        log.setAction(action);
        log.setOperatorType(operatorType);
        log.setOperatorId(4L);
        log.setRemark(remark);
        return log;
    }

    /** 店 1 全天营业（00:00–23:59:59），审核通过 + 启用 + 营业中，避免时段类断言受运行时间影响 */
    private void openAllDay(Long shopId) {
        shopMapper.update(null, new LambdaUpdateWrapper<Shop>()
                .eq(Shop::getId, shopId)
                .set(Shop::getAuditStatus, "APPROVED")
                .set(Shop::getStatus, 1)
                .set(Shop::getBusinessStatus, 1)
                .set(Shop::getOpenTime, LocalTime.MIDNIGHT)
                .set(Shop::getCloseTime, LocalTime.of(23, 59, 59)));
    }

    private long addAddress(String token) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/user/address")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"receiverName": "阿豪", "receiverPhone": "19977770999",
                                 "detail": "3号宿舍楼 501 室", "defaultFlag": 1}
                                """))
                .andReturn();
        return readData(r).path("data").path("id").asLong();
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

    private String registerStudentToken(String phone) throws Exception {
        MvcResult reg = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "%s", "password": "abc123456", "nickname": "阿豪", "role": "STUDENT"}
                                """.formatted(phone)))
                .andReturn();
        return readData(reg).path("data").path("token").asText();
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

    private JsonNode readData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}