package edu.fjut.clubactivity.config;
import edu.fjut.clubactivity.common.service.ImageStorageService;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
@Configuration
public class ImageResourceConfig implements WebMvcConfigurer {
    private final ImageStorageService images;
    public ImageResourceConfig(ImageStorageService images) { this.images = images; }
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/images/**").addResourceLocations(images.resourceLocation());
    }
}
