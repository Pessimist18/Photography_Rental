package com.photography.rental.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${app.upload.path}")
    private String uploadPath;

    @Value("${app.web.frontend-dist:}")
    private String frontendDistPath;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String uploadsLocation = formatDirectory(RuntimePathResolver.resolve(uploadPath));

        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + uploadsLocation);

        if (frontendDistPath != null && !frontendDistPath.isBlank()) {
            String frontendLocation = formatDirectory(RuntimePathResolver.resolve(frontendDistPath));
            registry.addResourceHandler("/assets/**")
                    .addResourceLocations("file:" + frontendLocation + "assets/");
            registry.addResourceHandler("/index.html", "/favicon.svg", "/favicon.ico", "/icons.svg", "/robots.txt")
                    .addResourceLocations("file:" + frontendLocation);
        }
    }

    private String formatDirectory(Path directory) {
        String location = directory.toString().replace("\\", "/");
        return location.endsWith("/") ? location : location + "/";
    }
}
