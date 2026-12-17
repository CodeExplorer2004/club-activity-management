package edu.fjut.clubactivity.common.service.impl;

import edu.fjut.clubactivity.common.BusinessException;
import edu.fjut.clubactivity.common.service.ImageStorageService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import java.nio.file.StandardOpenOption;

@Service
public class ImageStorageServiceImpl implements ImageStorageService {
    private static final Logger log = LoggerFactory.getLogger(ImageStorageServiceImpl.class);
    private static final String PREFIX = "/uploads/images/";
    private final Path directory;
    public ImageStorageServiceImpl(@Value("${club.upload.image-dir:./uploads/images}") String directory) {
        this.directory = Path.of(directory).toAbsolutePath().normalize();
    }
    @Override
    public String resourceLocation() { String location = directory.toUri().toString(); return location.endsWith("/") ? location : location + "/"; }

    @Override
    public String save(MultipartFile file, String oldUrl) {
        if (file.isEmpty() || file.getSize() > 2 * 1024 * 1024) throw BusinessException.badRequest("请选择不超过2MB的图片");
        String name = file.getOriginalFilename();
        if (name == null || name.lastIndexOf('.') <= 0 || name.indexOf('/') >= 0 || name.indexOf((char) 92) >= 0) {
            throw BusinessException.badRequest("图片文件名格式不正确");
        }
        String suffix = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        byte[] bytes;
        try { bytes = file.getBytes(); }
        catch (IOException exception) { throw BusinessException.badRequest("图片读取失败，请重新选择"); }
        boolean png = "png".equals(suffix) && "image/png".equals(file.getContentType()) && bytes.length >= 8
                && Arrays.equals(Arrays.copyOf(bytes, 8), new byte[]{(byte) 137, 80, 78, 71, 13, 10, 26, 10});
        boolean jpeg = ("jpg".equals(suffix) || "jpeg".equals(suffix)) && "image/jpeg".equals(file.getContentType())
                && bytes.length >= 3 && bytes[0] == (byte) 255 && bytes[1] == (byte) 216 && bytes[2] == (byte) 255;
        if (!png && !jpeg) throw BusinessException.badRequest("仅支持内容与格式一致的JPG或PNG图片");
        String filename = UUID.randomUUID() + (png ? ".png" : ".jpg");
        Path target = directory.resolve(filename);
        try {
            Files.createDirectories(directory);
            Files.write(target, bytes, StandardOpenOption.CREATE_NEW);
        } catch (IOException exception) {
            delete(target);
            log.error("图片存储失败，异常类型={}", exception.getClass().getSimpleName());
            throw BusinessException.badRequest("图片保存失败，请稍后重试");
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) delete(target);
            }
        });
        removeAfterCommit(oldUrl);
        return PREFIX + filename;
    }
    @Override
    public void removeAfterCommit(String url) {
        if (url == null) return;
        if (!url.matches("/uploads/images/[0-9a-f-]{36}[.](png|jpg)")) {
            log.warn("未清理不属于图片存储目录的旧引用");
            return;
        }
        Path old = directory.resolve(url.substring(PREFIX.length()));
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() { delete(old); }
        });
    }
    private void delete(Path path) {
        try { Files.deleteIfExists(path); }
        catch (IOException exception) { log.warn("图片清理失败，文件={}，异常类型={}", path.getFileName(), exception.getClass().getSimpleName()); }
    }
}
