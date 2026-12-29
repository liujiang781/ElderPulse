package cn.elderpulse.modules.user.service;

import cn.elderpulse.modules.user.model.request.RelationBindRequest;
import cn.elderpulse.modules.user.model.response.BindingResponse;
import cn.elderpulse.modules.user.model.response.ElderResponse;
import cn.elderpulse.modules.user.model.response.RelationStatusResponse;
import cn.elderpulse.modules.user.model.response.RelationResponse;
import java.util.List;

public interface RelationService {
    List<ElderResponse> elders();

    List<RelationResponse> relations(long elder);

    BindingResponse bind(long elder, RelationBindRequest input);

    RelationStatusResponse unbind(long elder, String relation);
}
