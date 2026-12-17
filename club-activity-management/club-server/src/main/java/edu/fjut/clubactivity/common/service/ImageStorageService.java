package edu.fjut.clubactivity.common.service;
import org.springframework.web.multipart.MultipartFile;
/** 社团 Logo 与个人头像共用的本地图片存储。调用者负责业务事务和对象权限。 */
public interface ImageStorageService {
    String save(MultipartFile file, String oldUrl);
    void removeAfterCommit(String url);
    String resourceLocation();
}
