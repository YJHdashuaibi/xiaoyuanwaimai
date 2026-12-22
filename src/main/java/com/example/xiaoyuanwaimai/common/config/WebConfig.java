package com.example.xiaoyuanwaimai.common.config;

import com.example.xiaoyuanwaimai.security.interceptor.JwtInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

/**
 * Web 配置（系统设计文档 §4.1 common/config）
 * 1) 注册 JwtInterceptor，拦截 /api/**，放行白名单（系统设计 §5.1）
 * 2) CORS：前后端分离跨域（NFR-05 前端独立工程）
 * 3) /uploads/** 静态资源映射本地磁盘（D-14 文件存储）
 */
@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final JwtInterceptor jwtInterceptor;

    @Value("${file.storage.base-path:./uploads}")
    private String basePath;

    @Value("${file.storage.url-prefix:/uploads}")
    private String urlPrefix;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 白名单：登录/注册公开、上传文件公开（系统设计 §5.1）
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/auth/login",
                        "/api/auth/register",
                        "/uploads/**");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }

    @Override
    public void addResourceHandlers(org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry registry) {
        // Spring 要求目录 location 以 "/" 结尾，统一转 file:/ 协议 + 前缀
        String location = "file:"
                + Paths.get(basePath).toAbsolutePath().normalize().toString().replace("\\", "/")
                + "/";
        registry.addResourceHandler(urlPrefix + "/**")
                .addResourceLocations(location);
    }
}