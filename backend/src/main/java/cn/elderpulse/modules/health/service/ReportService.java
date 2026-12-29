package cn.elderpulse.modules.health.service;

import cn.elderpulse.common.PageQuery;
import cn.elderpulse.common.PageResult;
import cn.elderpulse.modules.health.model.request.ReportCreateRequest;
import cn.elderpulse.modules.health.model.request.ReportDraftRequest;
import cn.elderpulse.modules.health.model.response.ReportDraftResponse;
import cn.elderpulse.modules.health.model.response.ReportSentResponse;
import cn.elderpulse.modules.health.model.response.ReportResponse;

public interface ReportService {
    PageResult<ReportDraftResponse> drafts(long elder, PageQuery page);

    ReportDraftResponse createDraft(long elder, ReportDraftRequest body);

    ReportDraftResponse editDraft(long elder, long id, ReportDraftRequest body);

    ReportSentResponse sendDraft(long elder, long id, long recipient);

    ReportSentResponse send(long elder, ReportCreateRequest request);

    PageResult<ReportResponse> list(long elder, PageQuery page);
}
