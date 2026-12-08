package com.photography.rental.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${app.upload.path}")
    private String uploadPath;

    @Value("${app.web.frontend-dist}")
    private String frontendDistPath;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String uploadsLocation = resolveFromWorkingDirectory(uploadPath);
        String frontendLocation = resolveFromWorkingDirectory(frontendDistPath);

        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + uploadsLocation);
        registry.addResourceHandler("/**")
                .addResourceLocations("file:" + frontendLocation);
    }

    private String resolveFromWorkingDirectory(String configuredPath) {
        Path path = Paths.get(configuredPath);
        Path resolvedPath = path.isAbsolute()
                ? path
                : Paths.get(System.getProperty("user.dir")).resolve(configuredPath).normalize();
        String location = resolvedPath.toString().replace("\\", "/");
        return location.endsWith("/") ? location : location + "/";
    }
}
