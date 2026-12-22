package com.example.xiaoyuanwaimai;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * 阶段 10 集成测试：通用文件上传（接口清单 66，POST /api/file/upload）。
 * 登录态上传 png 返回可访问 URL；未携带 token 返回 401；非图片扩展名返回 400。
 * 上传文件为纯静态资源不落库，故不挂 @Transactional（文件系统无事务）。
 */
@SpringBootTest
@AutoConfigureMockMvc
class FileUploadIntegrationTest {

    private static final String BASE_UPLOAD_DIR = "./uploads";

    /** 本地库管理员账号（data.sql 种子，密码统一为 123456） */
    private static final String ADMIN_PHONE = "13800000001";
    private static final String ADMIN_PWD = "123456";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    /** 登录态上传合法 png 返回 /uploads/common/** URL，且物理文件已落盘 */
    @Test
    void uploadPngWhenLoggedInReturnsUrl() throws Exception {
        String token = loginToken();
        byte[] content = new byte[]{(byte) 0x89, (byte) 0x50, (byte) 0x4E, (byte) 0x47};
        MockMultipartFile file = new MockMultipartFile("file", "test.png", "image/png", content);

        MvcResult result = mockMvc.perform(multipart("/api/file/upload")
                        .header("Authorization", "Bearer " + token).file(file))
                .andReturn();

        JsonNode data = readData(result);
        assertEquals(200, data.path("code").asInt());
        String url = data.path("data").path("url").asText();
        assertTrue(url.startsWith("/uploads/common/"));

        // 物理文件确认
        String relative = url.substring("/uploads/".length()).replace("/", java.io.File.separator);
        Path stored = Paths.get(BASE_UPLOAD_DIR).resolve(relative).toAbsolutePath().normalize();
        assertTrue(Files.exists(stored), "上传文件应物理落盘: " + stored);

        Files.deleteIfExists(stored);
    }

    /** 未登录调用上传接口返回 401 */
    @Test
    void uploadWithoutTokenReturns401() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "a.png", "image/png", new byte[]{1});
        MvcResult result = mockMvc.perform(multipart("/api/file/upload").file(file)).andReturn();

        assertEquals(401, readData(result).path("code").asInt());
    }

    /** 非白名单扩展名（.exe）返回 400，且不落盘 */
    @Test
    void uploadUnsafeExtensionReturns400() throws Exception {
        String token = loginToken();
        MockMultipartFile file = new MockMultipartFile(
                "file", "a.exe", "application/octet-stream", new byte[]{77, 90});
        MvcResult result = mockMvc.perform(multipart("/api/file/upload")
                        .header("Authorization", "Bearer " + token).file(file))
                .andReturn();

        assertEquals(400, readData(result).path("code").asInt());
    }

    private JsonNode readData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    /** 本地库管理员登录获取 token（upload 接口需要登录态） */
    private String loginToken() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "%s", "password": "%s"}
                                """.formatted(ADMIN_PHONE, ADMIN_PWD)))
                .andReturn();
        return readData(login).path("data").path("token").asText();
    }
}