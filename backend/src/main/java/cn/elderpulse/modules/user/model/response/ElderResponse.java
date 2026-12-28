package cn.elderpulse.modules.user.model.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ElderResponse {
    private String elderId;
    private String displayName;
}
