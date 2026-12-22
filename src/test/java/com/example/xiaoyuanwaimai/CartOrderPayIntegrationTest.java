package com.example.xiaoyuanwaimai;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.xiaoyuanwaimai.order.entity.Orders;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * 阶段 6 集成测试：M06 购物车 + 下单 + 模拟支付（接口清单 38~44）。
 * 覆盖：加购累加/分组列表/改量/删条目/清空、下单校验链（幂等→店铺→菜品→起送价）、
 * 金额强一致（SELF_PICKUP 免配送费）、幂等 1504、支付流转与错误码（1501/1505/1506）、角色越权 403/401。
 * @Transactional：测试事务整体回滚，不污染 data.sql 样例数据；店 1 营业时段临时改为全天确保时段断言稳定。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CartOrderPayIntegrationTest {

    // data.sql：学生 2 扎啤、店 1 扎啤餐厅、菜品 1 黑椒牛柳饭 2200 分 / 4 鸡米花 900 分 / 3 酸菜鱼（已下架）

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ShopMapper shopMapper;

    @Autowired
    private OrdersMapper ordersMapper;

    /** 购物车全生命周期（接口 38~42）：加购累加 → 分组列表 → 改量 1401 → 删条目 → 清空幂等 */
    @Test
    void cartFullLifecycle() throws Exception {
        String token = registerStudentToken("19977770001");
        // 1. 加购菜品 1 x2 + 菜品 4 x1（分两次加购验证累加，FR-06-01）
        MvcResult add1 = addItem(token, 1, 1);
        assertEquals(1, readData(add1).path("data").path("quantity").asInt());
        MvcResult add2 = addItem(token, 1, 1);
        long cartId = readData(add2).path("data").path("id").asLong();
        assertEquals(2, readData(add2).path("data").path("quantity").asInt());
        addItem(token, 4, 1);

        // 2. 分组列表：单店一条分组，含快照信息
        MvcResult list = mockMvc.perform(get("/api/cart")
                        .header("Authorization", "Bearer " + token))
                .andReturn();
        JsonNode groups = readData(list).path("data");
        assertEquals(1, groups.size());
        assertEquals(1, groups.get(0).path("shopId").asLong());
        assertEquals("扎啤餐厅", groups.get(0).path("shopName").asText());
        assertEquals(2, groups.get(0).path("items").size());
        JsonNode first = groups.get(0).path("items").get(0);
        assertEquals(1, first.path("dishId").asLong());
        assertEquals("黑椒牛柳饭", first.path("dishName").asText());
        assertEquals(2, first.path("quantity").asInt());

        // 3. 改用数量 PUT -> 3
        mockMvc.perform(put("/api/cart/item/" + cartId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 3}"))
                .andReturn();
        JsonNode afterPut = readData(mockMvc.perform(get("/api/cart")
                        .header("Authorization", "Bearer " + token))
                        .andReturn()).path("data");
        assertEquals(3, afterPut.get(0).path("items").get(0).path("quantity").asInt());

        // 4. 非本人/不存在的条目 → 1401
        MvcResult foreign = mockMvc.perform(put("/api/cart/item/99999")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 3}"))
                .andReturn();
        assertEquals(1401, readData(foreign).path("code").asInt());

        // 5. 删除鸡米花条目
        long secondId = afterPut.get(0).path("items").get(1).path("id").asLong();
        mockMvc.perform(delete("/api/cart/item/" + secondId)
                        .header("Authorization", "Bearer " + token))
                .andReturn();
        JsonNode afterDelete = readData(mockMvc.perform(get("/api/cart")
                        .header("Authorization", "Bearer " + token))
                .andReturn()).path("data");
        assertEquals(1, afterDelete.get(0).path("items").size());

        // 6. 清空（幂等：无条目也成功）二次清空均 200
        mockMvc.perform(delete("/api/cart")
                        .header("Authorization", "Bearer " + token))
                .andReturn();
        MvcResult again = mockMvc.perform(delete("/api/cart")
                        .header("Authorization", "Bearer " + token))
                .andReturn();
        assertEquals(200, readData(again).path("code").asInt());

        // 清空后列表为空数组
        JsonNode empty = readData(mockMvc.perform(get("/api/cart")
                        .header("Authorization", "Bearer " + token))
                .andReturn()).path("data");
        assertEquals(0, empty.size());
    }

    /** 下单成功 + 幂等（接口 43）：金额强一致、购物车清理、重复 orderNo 返回 1504 + data=原订单 */
    @Test
    void submitOrderSuccessAndIdempotent() throws Exception {
        String token = registerStudentToken("19977770002");
        openAllDay(1L);
        // 先加入购物车，下单后应被清理（接口文档 §4.9 注）
        addItem(token, 1, 2);
        addItem(token, 4, 1);
        long addressId = addAddress(token);
        String orderNo = "202612140000000777001";

        MvcResult submit = mockMvc.perform(post("/api/order/submit")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderNo": "%s", "shopId": 1, "addressId": %d,
                                 "remark": "不要辣", "deliveryType": "SELF_DELIVERY",
                                 "items": [{"dishId": 1, "quantity": 2}, {"dishId": 4, "quantity": 1}]}
                                """.formatted(orderNo, addressId)))
                .andReturn();
        JsonNode data = readData(submit).path("data");
        assertEquals(200, readData(submit).path("code").asInt());
        assertEquals(orderNo, data.path("orderNo").asText());
        // 金额强一致（NFR-09）：5300 = 4400 + 900，配送费 200，总 5500
        assertEquals(5300, data.path("dishAmount").asLong());
        assertEquals(200, data.path("deliveryFee").asLong());
        assertEquals(5500, data.path("totalAmount").asLong());
        assertEquals("PENDING_PAYMENT", data.path("status").asText());
        assertTrue(data.path("createTime").asText().matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}"));

        // 购物车对应条目已清理（接口文档 §4.9 下单后删除条目）
        JsonNode cartAfter = readData(mockMvc.perform(get("/api/cart")
                        .header("Authorization", "Bearer " + token))
                .andReturn()).path("data");
        assertEquals(0, cartAfter.size());

        // 幂等：相同 orderNo 再次提交 → 1504 + data=原订单（接口清单 43）
        MvcResult dup = mockMvc.perform(post("/api/order/submit")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderNo": "%s", "shopId": 1, "addressId": %d,
                                 "deliveryType": "SELF_DELIVERY",
                                 "items": [{"dishId": 1, "quantity": 2}]}
                                """.formatted(orderNo, addressId)))
                .andReturn();
        assertEquals(1504, readData(dup).path("code").asInt());
        assertEquals(orderNo, readData(dup).path("data").path("orderNo").asText());
        assertEquals(5500, readData(dup).path("data").path("totalAmount").asLong());

        // 自取 SELF_PICKUP：deliveryFee=0，总额=菜品小计（FR-07-03）
        String pickNo = "202612140000000777002";
        MvcResult pickup = mockMvc.perform(post("/api/order/submit")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderNo": "%s", "shopId": 1, "addressId": %d,
                                 "deliveryType": "SELF_PICKUP",
                                 "items": [{"dishId": 1, "quantity": 1}]}
                                """.formatted(pickNo, addressId)))
                .andReturn();
        JsonNode pick = readData(pickup).path("data");
        assertEquals(0, pick.path("deliveryFee").asLong());
        assertEquals(2200, pick.path("totalAmount").asLong());
    }

    /** 下单校验链与错误码：未审核 1202 → 停用 1203 → 打烊 1205 → 非时段 1204 → 菜品在架 1302 → 起送价 1503 */
    @Test
    void submitOrderValidationChain() throws Exception {
        String token = registerStudentToken("19977770003");
        long addressId = addAddress(token);
        String baseJson = """
                {"orderNo": "%s", "shopId": 1, "addressId": %d,
                 "deliveryType": "SELF_DELIVERY", "items": [{"dishId": 1, "quantity": 1}]}
                """.formatted("202612140000000777003", addressId);

        // 1202 未审核
        shopMapper.update(null, new LambdaUpdateWrapper<Shop>()
                .eq(Shop::getId, 1L).set(Shop::getAuditStatus, "PENDING"));
        assertEquals(1202, readData(postOrder(token, baseJson)).path("code").asInt());
        // 1203 停用（恢复审核通过、置 status=0）
        shopMapper.update(null, new LambdaUpdateWrapper<Shop>()
                .eq(Shop::getId, 1L).set(Shop::getAuditStatus, "APPROVED").set(Shop::getStatus, 0));
        assertEquals(1203, readData(postOrder(token, baseJson)).path("code").asInt());
        // 1205 打烊（恢复启用、置 businessStatus=0）
        shopMapper.update(null, new LambdaUpdateWrapper<Shop>()
                .eq(Shop::getId, 1L).set(Shop::getStatus, 1).set(Shop::getBusinessStatus, 0));
        assertEquals(1205, readData(postOrder(token, baseJson)).path("code").asInt());
        // 1204 非营业时段（恢复营业中、时段改 23:59–00:00 跨午夜，不含当前时间）
        shopMapper.update(null, new LambdaUpdateWrapper<Shop>()
                .eq(Shop::getId, 1L).set(Shop::getBusinessStatus, 1)
                .set(Shop::getOpenTime, LocalTime.of(23, 59)).set(Shop::getCloseTime, LocalTime.of(0, 0)));
        assertEquals(1204, readData(postOrder(token, baseJson)).path("code").asInt());
        // 1302 菜品在架（恢复全天营业、下单菜品 3 已下架）
        openAllDay(1L);
        String offDish = """
                {"orderNo": "%s", "shopId": 1, "addressId": %d,
                 "deliveryType": "SELF_DELIVERY", "items": [{"dishId": 3, "quantity": 1}]}
                """.formatted("202612140000000777004", addressId);
        assertEquals(1302, readData(postOrder(token, offDish)).path("code").asInt());
        // 1503 未达起送价：鸡米花 900 + 配送 200 = 1100 < 1500
        String belowMin = """
                {"orderNo": "%s", "shopId": 1, "addressId": %d,
                 "deliveryType": "SELF_DELIVERY", "items": [{"dishId": 4, "quantity": 1}]}
                """.formatted("202612140000000777005", addressId);
        assertEquals(1503, readData(postOrder(token, belowMin)).path("code").asInt());
    }

    /** 模拟支付（接口 44）：成功流转 PENDING_PAYMENT → PENDING_ACCEPT、重复支付 1506、非本人 1505、订单不存在 1501 */
    @Test
    void paymentFlow() throws Exception {
        String tokenA = registerStudentToken("19977770004");
        String tokenB = registerStudentToken("19977770005");
        openAllDay(1L);
        long addressId = addAddress(tokenA);
        String orderNo = "202612140000000777006";
        mockMvc.perform(post("/api/order/submit")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderNo": "%s", "shopId": 1, "addressId": %d,
                                 "deliveryType": "SELF_DELIVERY", "items": [{"dishId": 1, "quantity": 1}]}
                                """.formatted(orderNo, addressId)))
                .andReturn();

        // 1. 支付成功：paymentNo 以 PAY 开头、status=SUCCESS、orderStatus=PENDING_ACCEPT
        MvcResult pay = mockMvc.perform(post("/api/payment/pay")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderNo\": \"%s\", \"payPassword\": \"123456\"}".formatted(orderNo)))
                .andReturn();
        JsonNode payData = readData(pay).path("data");
        assertEquals(200, readData(pay).path("code").asInt());
        assertTrue(payData.path("paymentNo").asText().startsWith("PAY"));
        assertEquals("SUCCESS", payData.path("status").asText());
        assertEquals("PENDING_ACCEPT", payData.path("orderStatus").asText());

        // 2. 订单状态已流转
        Orders order = ordersMapper.selectOne(new LambdaQueryWrapper<Orders>()
                .eq(Orders::getOrderNo, orderNo));
        assertEquals("PENDING_ACCEPT", order.getStatus());
        assertTrue(order.getPayTime() != null);

        // 2.1 支付密码错误 → 1508
        MvcResult wrongPwd = mockMvc.perform(post("/api/payment/pay")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderNo\": \"%s\", \"payPassword\": \"000000\"}".formatted(orderNo)))
                .andReturn();
        assertEquals(1508, readData(wrongPwd).path("code").asInt());

        // 3. 重复支付 → 1506（已支付）
        MvcResult again = mockMvc.perform(post("/api/payment/pay")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderNo\": \"%s\", \"payPassword\": \"123456\"}".formatted(orderNo)))
                .andReturn();
        assertEquals(1506, readData(again).path("code").asInt());

        // 4. 非本人（学生 B 支付学生 A 的订单）→ 1505
        MvcResult foreign = mockMvc.perform(post("/api/payment/pay")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderNo\": \"%s\", \"payPassword\": \"123456\"}".formatted(orderNo)))
                .andReturn();
        assertEquals(1505, readData(foreign).path("code").asInt());

        // 5. 订单不存在 → 1501
        MvcResult missing = mockMvc.perform(post("/api/payment/pay")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderNo\": \"NO-SUCH-ORDER\", \"payPassword\": \"123456\"}"))
                .andReturn();
        assertEquals(1501, readData(missing).path("code").asInt());
    }

    /** 角色越权：未认证 401、商家访问购物车/下单/支付 403（权限与角色双重拦截） */
    @Test
    void roleGuard() throws Exception {
        String merchantToken = registerMerchantToken("19977770006");
        String studentToken = registerStudentToken("19977770007");

        MvcResult noToken = mockMvc.perform(get("/api/cart")).andReturn();
        assertEquals(401, readData(noToken).path("code").asInt());

        MvcResult merchantCart = mockMvc.perform(get("/api/cart")
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn();
        assertEquals(403, readData(merchantCart).path("code").asInt());

        MvcResult merchantOrder = mockMvc.perform(post("/api/order/submit")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andReturn();
        assertEquals(403, readData(merchantOrder).path("code").asInt());

        MvcResult merchantPay = mockMvc.perform(post("/api/payment/pay")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderNo\": \"x\"}"))
                .andReturn();
        assertEquals(403, readData(merchantPay).path("code").asInt());
    }

    // ==================== 辅助 ====================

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

    private MvcResult postOrder(String token, String bodyJson) throws Exception {
        return mockMvc.perform(post("/api/order/submit")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyJson))
                .andReturn();
    }

    private MvcResult addItem(String token, long dishId, int qty) throws Exception {
        return mockMvc.perform(post("/api/cart/item")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dishId\": %d, \"quantity\": %d}".formatted(dishId, qty)))
                .andReturn();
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