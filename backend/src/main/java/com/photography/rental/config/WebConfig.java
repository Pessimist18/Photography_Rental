package com.photography.rental.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String userDir = System.getProperty("user.dir").replace("\\", "/");
        String uploadsPath = userDir + "/uploads/";
        String distPath = userDir + "/frontend/dist/";
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + uploadsPath);
        registry.addResourceHandler("/**")
                .addResourceLocations("file:" + distPath);
    }
}
