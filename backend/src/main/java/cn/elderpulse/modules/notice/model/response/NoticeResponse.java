package cn.elderpulse.modules.notice.model.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class NoticeResponse {
    private String noticeId;
    private String title;
    private String content;
    private LocalDateTime createdAt;
}
