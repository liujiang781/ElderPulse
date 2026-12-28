package cn.elderpulse.modules.health.service;

import cn.elderpulse.common.PageQuery;
import cn.elderpulse.common.PageResult;
import cn.elderpulse.modules.health.model.request.ReportCreateRequest;
import cn.elderpulse.modules.health.model.response.ReportSentResponse;
import cn.elderpulse.modules.health.model.response.ReportResponse;

public interface ReportService {
    ReportSentResponse send(long elder, ReportCreateRequest request);

    PageResult<ReportResponse> list(long elder, PageQuery page);
}
