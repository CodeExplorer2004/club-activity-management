package edu.fjut.clubactivity.common.service.impl;

import edu.fjut.clubactivity.common.BusinessException;
import edu.fjut.clubactivity.common.LocalUploads;
import edu.fjut.clubactivity.common.service.ImageStorageService;
import java.nio.file.Path;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** 本地图片存储实现；文件生命周期与调用者的数据库事务绑定。 */
@Service
public class ImageStorageServiceImpl implements ImageStorageService {
    private static final Logger log = LoggerFactory.getLogger(ImageStorageServiceImpl.class);
    private static final String PREFIX = "/uploads/images/";
    private final Path directory;
    public ImageStorageServiceImpl(@Value("${club.upload.image-dir:./uploads/images}") String directory) {
        this.directory = Path.of(directory).toAbsolutePath().normalize();
    }
    /** 静态资源目录需以斜杠结尾，防止目录 URI 被当作文件路径拼接。 */
    @Override
    public String resourceLocation() { String location = directory.toUri().toString(); return location.endsWith("/") ? location : location + "/"; }

    /** 同时校验文件名、类型和签名，生成新文件名，不复用客户端提供的路径。 */
    @Override
    public String save(MultipartFile file, String oldUrl) {
        if (file.isEmpty() || file.getSize() > 2 * 1024 * 1024) throw BusinessException.badRequest("请选择不超过2MB的图片");
        byte[] bytes = LocalUploads.read(file, true);
        String filename = UUID.randomUUID() + ("image/png".equals(file.getContentType()) ? ".png" : ".jpg");
        LocalUploads.save(directory.resolve(filename), bytes);
        removeAfterCommit(oldUrl);
        return PREFIX + filename;
    }
    /** 只清理本服务生成的图片引用，提交成功前不删除仍可能被数据库引用的旧文件。 */
    @Override
    public void removeAfterCommit(String url) {
        if (url == null) return;
        if (!url.matches("/uploads/images/[0-9a-f-]{36}[.](png|jpg)")) {
            log.warn("未清理不属于图片存储目录的旧引用");
            return;
        }
        LocalUploads.removeAfterCommit(directory.resolve(url.substring(PREFIX.length())));
    }
}
