package cn.elderpulse.modules.notice.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("announcement")
public class Announcement {
    @TableId(type = IdType.AUTO)
    private Long announcementId;
    private String title;
    private String content;
    private Long publisherId;
    private String status;
    private LocalDateTime createdAt;
}
