package edu.fjut.clubactivity.activity.service;

import edu.fjut.clubactivity.activity.enums.AttachmentCategory;
import edu.fjut.clubactivity.activity.vo.ActivityAttachmentVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

/** 活动资料读写，下载内容只通过鉴权接口返回。 */
public interface ActivityAttachmentService {
    record Download(String originalName, Resource resource) {}

    PageResult<ActivityAttachmentVO> list(long activityId, long userId, PageQuery page);
    Download download(long activityId, long id, long userId);
    void upload(long activityId, long userId, AttachmentCategory category, MultipartFile file);
    void remove(long activityId, long id, long userId);
}
