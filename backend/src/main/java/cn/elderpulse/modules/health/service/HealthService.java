package cn.elderpulse.modules.health.service;

import cn.elderpulse.common.PageQuery;
import cn.elderpulse.common.PageResult;
import cn.elderpulse.modules.health.model.request.ArchiveRequest;
import cn.elderpulse.modules.health.model.request.HealthRecordCreateRequest;
import cn.elderpulse.modules.health.model.request.ThresholdRequest;
import cn.elderpulse.modules.health.model.response.ThresholdResponse;
import cn.elderpulse.modules.health.model.response.ArchiveResponse;
import cn.elderpulse.modules.health.model.response.AlertResponse;
import cn.elderpulse.modules.health.model.response.HealthRecordResponse;
import cn.elderpulse.modules.health.model.response.HealthStatsResponse;
import cn.elderpulse.modules.health.model.response.RecordSavedResponse;

public interface HealthService {
    ArchiveResponse archive(long elder);

    ArchiveResponse saveArchive(long elder, ArchiveRequest body);

    PageResult<HealthRecordResponse> history(long elder, PageQuery page);

    ThresholdResponse configure(long elder, String code, ThresholdRequest limits);

    PageResult<AlertResponse> alerts(long elder, PageQuery page);

    void voidRecord(long elder, long id, String reason);

    void handle(long elder, long alert);

    RecordSavedResponse record(long elder, HealthRecordCreateRequest body);

    HealthStatsResponse stats(long elder, String code, String start, String end);
}
