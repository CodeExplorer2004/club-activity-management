package edu.fjut.clubactivity.common;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

/** 公开图片与私有活动资料共用文件校验、事务清理。目录和用途由对应业务指定。 */
public final class LocalUploads {
    private static final Logger log = LoggerFactory.getLogger(LocalUploads.class);
    private static final byte[] PNG = {(byte) 137, 80, 78, 71, 13, 10, 26, 10};
    private static final byte[] JPEG = {(byte) 255, (byte) 216, (byte) 255};
    private static final byte[] PDF = {'%', 'P', 'D', 'F', '-'};

    private LocalUploads() {}

    /** 文件名仅用于下载展示，不作为存储路径。 */
    public static byte[] read(MultipartFile file, boolean image) {
        String name = file.getOriginalFilename();
        if (name == null || name.length() > 255 || name.lastIndexOf('.') <= 0
                || name.contains("/") || name.contains("\\") || name.chars().anyMatch(Character::isISOControl)) {
            throw BusinessException.badRequest("文件名格式不正确或超过255个字符");
        }
        String suffix = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException exception) {
            throw BusinessException.badRequest("文件读取失败，请重新选择");
        }
        String type = file.getContentType();
        if (image) {
            if ("png".equals(suffix) && "image/png".equals(type) && startsWith(bytes, PNG)) return bytes;
            if (("jpg".equals(suffix) || "jpeg".equals(suffix)) && "image/jpeg".equals(type) && startsWith(bytes, JPEG)) return bytes;
            throw BusinessException.badRequest("仅支持内容与格式一致的JPG或PNG图片");
        }
        if ("pdf".equals(suffix) && "application/pdf".equals(type) && startsWith(bytes, PDF)) return bytes;
        throw BusinessException.badRequest("策划书和总结仅支持PDF文件");
    }

    private static boolean startsWith(byte[] bytes, byte[] signature) {
        return bytes.length >= signature.length && Arrays.equals(bytes, 0, signature.length, signature, 0, signature.length);
    }

    /** 写入新文件，业务事务未提交时清理。 */
    public static void save(Path target, byte[] bytes) {
        try {
            Files.createDirectories(target.getParent());
            try (var out = Files.newOutputStream(target, StandardOpenOption.CREATE_NEW)) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        if (status != STATUS_COMMITTED) delete(target);
                    }
                });
                out.write(bytes);
            }
        } catch (IOException exception) {
            log.error("文件存储失败，异常类型={}", exception.getClass().getSimpleName());
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "文件保存失败，请稍后重试");
        }
    }

    public static void removeAfterCommit(Path path) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() { delete(path); }
        });
    }

    private static void delete(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException exception) {
            log.warn("文件清理失败，文件={}，异常类型={}", path.getFileName(), exception.getClass().getSimpleName());
        }
    }
}
