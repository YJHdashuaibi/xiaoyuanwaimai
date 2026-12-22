package com.example.xiaoyuanwaimai;

import com.example.xiaoyuanwaimai.user.entity.User;
import com.example.xiaoyuanwaimai.user.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * D-13 冒烟测试：验证 MyBatis-Plus 与 Spring Boot 4.2.0 兼容性、数据库连通性与逻辑删除（D-10）。
 * 使用独立手机号，测试后物理清理数据，不污染 data.sql 样例数据。
 */
@SpringBootTest
class MybatisPlusSmokeTest {

    private static final String SMOKE_PHONE = "19900000000";

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void contextLoadsAndCrud() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        User user = new User();
        user.setPhone(SMOKE_PHONE);
        user.setPassword(encoder.encode("123456"));
        user.setNickname("冒烟测试用户");
        user.setRole("STUDENT");
        user.setStatus(1);
        int inserted = userMapper.insert(user);
        assertNotNull(user.getId());
        assertEquals(1, inserted);

        // 回查：NFR-04 密码必须为 BCrypt 密文，且不等于明文
        User loaded = userMapper.selectById(user.getId());
        assertNotNull(loaded);
        assertEquals(SMOKE_PHONE, loaded.getPhone());
        assertEquals(true, loaded.getPassword().startsWith("$2"));
        assertNotEquals("123456", loaded.getPassword());

        // 更新
        loaded.setNickname("冒烟测试用户-改");
        userMapper.updateById(loaded);
        assertEquals("冒烟测试用户-改", userMapper.selectById(user.getId()).getNickname());

        // 逻辑删除（D-10）：selectById 默认注入 deleted=0，应查不到
        userMapper.deleteById(user.getId());
        assertNull(userMapper.selectById(user.getId()));

        // 物理清理（避免 uk_user_phone 占用污染后续使用）
        jdbcTemplate.update("DELETE FROM user WHERE id = ?", user.getId());
    }
}