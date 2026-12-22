package com.example.xiaoyuanwaimai;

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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 阶段 1 集成测试：M01 认证 + 用户信息 + 收货地址（接口清单 1~10）。
 * 覆盖：注册/登录、JWT 鉴权（401/403）、白名单、脱敏（NFR-07）、地址事务（默认地址唯一）。
 * @Transactional：测试事务整体回滚，不污染 data.sql 样例数据。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UserModuleIntegrationTest {

    private static final String TEST_PHONE = "19988886666";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    /** 注册成功：返回 token + userId + role */
    @Test
    void registerAndLogin() throws Exception {
        MvcResult reg = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "phone": "%s",
                                  "password": "abc123456",
                                  "nickname": "阿豪",
                                  "role": "STUDENT"
                                }
                                """.formatted(TEST_PHONE)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode regData = readData(reg);
        assertEquals(200, regData.path("code").asInt());
        assertTrue(regData.path("data").path("userId").asLong() > 0);
        assertNotNull(regData.path("data").path("token").asText());
        assertEquals("STUDENT", regData.path("data").path("role").asText());

        // 登录成功
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "%s", "password": "abc123456"}
                                """.formatted(TEST_PHONE)))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(200, readData(login).path("code").asInt());
    }

    /** 错误码：重复注册 1002、密码错误 1001 */
    @Test
    void errorCodes() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "%s", "password": "abc123456", "nickname": "阿豪"}
                                """.formatted(TEST_PHONE)))
                .andExpect(status().isOk());
        // 重复注册
        MvcResult dup = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "%s", "password": "abc123456", "nickname": "阿豪"}
                                """.formatted(TEST_PHONE)))
                .andReturn();
        assertEquals(1002, readData(dup).path("code").asInt());

        // 密码错误
        MvcResult wrongPwd = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "%s", "password": "wrong-pass"}
                                """.formatted(TEST_PHONE)))
                .andReturn();
        assertEquals(1001, readData(wrongPwd).path("code").asInt());
    }

    /** 未带 token 访问受保护接口返回 401；携带有效 token 正常访问且手机号脱敏 */
    @Test
    void jwtGuardAndMask() throws Exception {
        // 未认证 → 401
        MvcResult noToken = mockMvc.perform(get("/api/user/info"))
                .andReturn();
        assertEquals(401, readData(noToken).path("code").asInt());

        // 注册拿到 token
        String token = registerToken(TEST_PHONE);

        // 携带 token 正常访问，手机号脱敏（NFR-07）
        MvcResult info = mockMvc.perform(get("/api/user/info")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode data = readData(info).path("data");
        assertEquals("199****6666", data.path("phone").asText());
        assertEquals("阿豪", data.path("nickname").asText());
        assertEquals("STUDENT", data.path("role").asText());
    }

    /** 角色越权：商家 token 访问学生专属地址接口返回 403（接口清单 6~10 标注「学生」） */
    @Test
    void roleForbidden() throws Exception {
        String merchantToken = registerMerchantToken("19977775555");

        MvcResult forbidden = mockMvc.perform(get("/api/user/address")
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn();
        assertEquals(403, readData(forbidden).path("code").asInt());

        // 商家仍可访问通用接口（个人信息）
        MvcResult info = mockMvc.perform(get("/api/user/info")
                        .header("Authorization", "Bearer " + merchantToken))
                .andReturn();
        assertEquals(200, readData(info).path("code").asInt());
    }

    /** 修改个人信息 + 修改密码 */
    @Test
    void updateInfoAndPassword() throws Exception {
        String token = registerToken(TEST_PHONE);

        // 修改昵称
        mockMvc.perform(put("/api/user/info")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\": \"阿豪同学\"}"))
                .andExpect(status().isOk());
        MvcResult info = mockMvc.perform(get("/api/user/info")
                        .header("Authorization", "Bearer " + token))
                .andReturn();
        assertEquals("阿豪同学", readData(info).path("data").path("nickname").asText());

        // 原密码错误 → 1001
        MvcResult badOld = mockMvc.perform(put("/api/user/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oldPassword\": \"wrong\", \"newPassword\": \"newpass123\"}"))
                .andReturn();
        assertEquals(1001, readData(badOld).path("code").asInt());

        // 正确改密 → 新密码可登录
        mockMvc.perform(put("/api/user/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oldPassword\": \"abc123456\", \"newPassword\": \"newpass123\"}"))
                .andExpect(status().isOk());
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "%s", "password": "newpass123"}
                                """.formatted(TEST_PHONE)))
                .andReturn();
        assertEquals(200, readData(login).path("code").asInt());
    }

    /** 收货地址：新增（首条自动默认）→ 列表（脱敏）→ 改默认 → 删除默认自动指定最近地址 */
    @Test
    void addressLifecycle() throws Exception {
        String token = registerToken(TEST_PHONE);

        // 新增两条地址
        long id1 = addAddress(token, "3号宿舍楼 501", 1);
        long id2 = addAddress(token, "4号宿舍楼 601", 0);

        // 列表：2 条，手机号脱敏
        MvcResult list = mockMvc.perform(get("/api/user/address")
                        .header("Authorization", "Bearer " + token))
                .andReturn();
        JsonNode listData = readData(list).path("data");
        assertEquals(2, listData.size());
        assertEquals("138****6666", listData.get(0).path("receiverPhone").asText());

        // 设为 id2 为默认 → 仅一条默认
        mockMvc.perform(put("/api/user/address/" + id2 + "/default")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        JsonNode afterDefault = readList(token);
        long defaultCount = 0;
        for (JsonNode node : afterDefault) {
            if (node.path("defaultFlag").asInt() == 1) {
                defaultCount++;
            }
        }
        assertEquals(1, defaultCount);

        // 删除仍是默认的 id2 → 自动指定最近地址（id1）为默认
        mockMvc.perform(delete("/api/user/address/" + id2)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        JsonNode afterDelete = readList(token);
        assertEquals(1, afterDelete.size());
        assertEquals(1, afterDelete.get(0).path("defaultFlag").asInt());
    }

    // ==================== 辅助 ====================

    private String registerToken(String phone) throws Exception {
        MvcResult reg = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "phone": "%s",
                                  "password": "abc123456",
                                  "nickname": "阿豪",
                                  "role": "STUDENT"
                                }
                                """.formatted(phone)))
                .andReturn();
        return readData(reg).path("data").path("token").asText();
    }

    private String registerMerchantToken(String phone) throws Exception {
        MvcResult reg = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "phone": "%s",
                                  "password": "abc123456",
                                  "nickname": "阿伟",
                                  "role": "MERCHANT"
                                }
                                """.formatted(phone)))
                .andReturn();
        assertEquals(200, readData(reg).path("code").asInt());
        return readData(reg).path("data").path("token").asText();
    }

    private long addAddress(String token, String detail, int defaultFlag) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/user/address")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "receiverName": "阿豪",
                                  "receiverPhone": "13800006666",
                                  "detail": "%s",
                                  "defaultFlag": %d
                                }
                                """.formatted(detail, defaultFlag)))
                .andReturn();
        return readData(result).path("data").path("id").asLong();
    }

    private JsonNode readList(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/user/address")
                        .header("Authorization", "Bearer " + token))
                .andReturn();
        return readData(result).path("data");
    }

    private JsonNode readData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}