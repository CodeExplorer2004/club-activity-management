package edu.fjut.clubactivity.common.service;
import org.springframework.web.multipart.MultipartFile;
/** 社团 Logo 与个人头像共用的本地图片存储。调用者负责业务事务和对象权限。 */
public interface ImageStorageService {
    /**
     * 校验并保存新图，返回同源相对 URL；回滚清理新图，提交后清理旧图。
     * @param file 待上传的 JPG 或 PNG 文件，非空且不超过 2 MiB
     * @param oldUrl 原图片引用，首次上传时为空
     */
    String save(MultipartFile file, String oldUrl);
    /** 登记旧图片的提交后清理任务；必须在更新引用的业务事务内调用。 */
    void removeAfterCommit(String url);
    /** 返回带末尾斜杠的本地目录 URI，供 Spring MVC 映射公开图片资源。 */
    String resourceLocation();
}
