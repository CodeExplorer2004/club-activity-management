package edu.fjut.clubactivity.config;
import edu.fjut.clubactivity.common.service.ImageStorageService;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
/** 仅将专用图片目录映射为公开静态资源；上传权限仍由业务接口校验。 */
@Configuration
public class ImageResourceConfig implements WebMvcConfigurer {
    private final ImageStorageService images;
    public ImageResourceConfig(ImageStorageService images) { this.images = images; }
    /** Logo 和头像共用同源读取路径，部署代理也需转发该路径。 */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/images/**").addResourceLocations(images.resourceLocation());
    }
}
