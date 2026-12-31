package cn.elderpulse.modules.health.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.elderpulse.common.PageQuery;
import cn.elderpulse.common.PageResult;
import cn.elderpulse.modules.chat.service.Inbox;
import cn.elderpulse.modules.health.domain.HealthRules;
import cn.elderpulse.modules.health.domain.HealthRules.Alert;
import cn.elderpulse.modules.health.domain.HealthRules.Match;
import java.util.Set;

import cn.elderpulse.modules.health.model.request.ArchiveRequest;
import cn.elderpulse.modules.health.model.request.HealthRecordCreateRequest;
import cn.elderpulse.modules.health.model.request.ThresholdRequest;
import cn.elderpulse.modules.health.model.entity.AlertRecord;
import cn.elderpulse.modules.health.model.entity.ElderProfile;
import cn.elderpulse.modules.health.model.entity.HealthRecord;
import cn.elderpulse.modules.health.model.entity.ThresholdConfig;
import cn.elderpulse.modules.health.mapper.AlertRecordMapper;
import cn.elderpulse.modules.health.mapper.ElderProfileMapper;
import cn.elderpulse.modules.health.mapper.HealthRecordMapper;
import cn.elderpulse.modules.health.service.MetricCatalog;
import cn.elderpulse.modules.health.mapper.ThresholdConfigMapper;
import cn.elderpulse.modules.health.service.HealthService;
import cn.elderpulse.modules.health.model.response.ThresholdResponse;
import cn.elderpulse.modules.health.model.response.ArchiveResponse;
import cn.elderpulse.modules.health.model.response.AlertResponse;
import cn.elderpulse.modules.health.model.response.HealthPointResponse;
import cn.elderpulse.modules.health.model.response.HealthRecordResponse;
import cn.elderpulse.modules.health.model.response.HealthStatsResponse;
import cn.elderpulse.modules.health.model.response.RecordSavedResponse;
import cn.elderpulse.modules.user.mapper.DoctorElderMapper;
import cn.elderpulse.modules.user.mapper.UserMapper;
import cn.elderpulse.security.*;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.math.*;
import java.time.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Profile("mysql")
@RequiredArgsConstructor
public class HealthServiceImpl implements HealthService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private final UserMapper users;
    private final DoctorElderMapper doctors;
    private final MetricCatalog metrics;
    private final HealthRecordMapper records;
    private final AlertRecordMapper alerts;
    private final ElderProfileMapper profiles;
    private final ThresholdConfigMapper thresholds;
    private final AccessGuard guard;
    private final Inbox inbox;

    private void doctor(long elder) {
        if (guard.requireElderAccess(elder) != Role.DOCTOR) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    @Override
    public ArchiveResponse archive(long elder) {
        guard.requireElderAccess(elder);
        var row = profiles.selectOne(Wrappers.<ElderProfile>lambdaQuery().eq(ElderProfile::getElderUserId, elder));
        if (row == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return new ArchiveResponse(row.getMedicalHistory(), row.getAllergyHistory(), row.getBloodType(), row.getHeightCm());
    }

    @Override
    public ArchiveResponse saveArchive(long elder, ArchiveRequest body) {
        doctor(elder);
        var row = new ElderProfile();
        row.setElderUserId(elder);
        row.setMedicalHistory(body.medicalHistory());
        row.setAllergyHistory(body.allergyHistory());
        row.setBloodType(body.bloodType());
        row.setHeightCm(body.heightCm());
        row.setUpdatedBy(StpUtil.getLoginIdAsLong());
        profiles.upsert(row);
        return new ArchiveResponse(body.medicalHistory(), body.allergyHistory(), body.bloodType(), body.heightCm());
    }

    @Override
    public PageResult<HealthRecordResponse> history(long elder, PageQuery page) {
        guard.requireElderAccess(elder);
        return PageResult.from(records.history(page.toPage(), elder));
    }

    @Override
    public ThresholdResponse configure(long elder, String code, ThresholdRequest limits) {
        doctor(elder);
        if (limits.lower().compareTo(limits.upper()) > 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var row = new ThresholdConfig();
        row.setElderUserId(elder);
        row.setMetricId(metrics.active(code).getMetricId());
        row.setLowerLimit(limits.lower());
        row.setUpperLimit(limits.upper());
        row.setSetBy(StpUtil.getLoginIdAsLong());
        thresholds.upsert(row);
        return new ThresholdResponse(limits.lower(), limits.upper());
    }

    @Override
    public PageResult<AlertResponse> alerts(long elder, PageQuery page) {
        guard.requireElderAccess(elder);
        return PageResult.from(alerts.alerts(page.toPage(), elder));
    }

    @Transactional
    @Override
    public void voidRecord(long elder, long id, String reason) {
        if (users.lockElder(elder) == null) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        doctor(elder);
        if (records.voidRecord(elder, id, StpUtil.getLoginIdAsLong(), reason.strip()) != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "记录已作废或不存在");
        }
    }

    @Override
    public void handle(long elder, long alert) {
        doctor(elder);
        // 在一条 UPDATE 内同时判断所属老人和当前状态，防止重复处理。
        int changed = alerts.update(null, Wrappers.<AlertRecord>lambdaUpdate()
                .exists("select 1 from health_record h where h.record_id=alert_record.record_id and h.voided_at is null")
                .eq(AlertRecord::getElderUserId, elder).eq(AlertRecord::getAlertId, alert)
                .eq(AlertRecord::getStatus, "PENDING").set(AlertRecord::getStatus, "HANDLED")
                .set(AlertRecord::getHandledBy, StpUtil.getLoginIdAsLong())
                .set(AlertRecord::getHandledAt, LocalDateTime.now()));
        if (changed == 0) throw new ResponseStatusException(HttpStatus.CONFLICT, "预警不存在或已处理");
    }

    private static final Set<String> SUPPORTED_METRICS = Set.of("SYS_BP", "DIA_BP", "GLU", "HR", "WEIGHT");

    @Transactional
    @Override
    public RecordSavedResponse record(long elder, HealthRecordCreateRequest body) {
        var time = body.measuredAt().atZoneSameInstant(ZONE).toLocalDateTime().withNano(0);
        long actor = StpUtil.getLoginIdAsLong();
        // 先锁定再读，避免等待锁前就建立旧的 MySQL 一致性读快照。
        if (users.lockElder(elder) == null) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        var context = records.recordContext(actor, elder, body.metric(), time.minusMinutes(1), time.plusMinutes(1));
        if (context == null) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权访问");
        if (context.metricId() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "指标不存在或已停用");
        if (!SUPPORTED_METRICS.contains(context.metricCode()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "暂不支持此指标");
        var value = body.value();
        if (!context.unit().equals(body.unit()) || (context.inputMin() != null && value.compareTo(context.inputMin()) < 0)
                || (context.inputMax() != null && value.compareTo(context.inputMax()) > 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "单位或数值超出指标字典规定");
        }
        Match match = context.match(value);
        if (match != Match.NEW && !body.confirmDuplicate()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, match == Match.CONFLICT ? "相近测量值冲突" : "疑似重复测量");
        }
        Alert assessment = HealthRules.evaluate(value, context.range(), null);
        // 未设置阈值时保留 NULL，避免把未评估的测量记为正常。
        Boolean abnormal = switch (assessment) {
            case UNASSESSED -> null;
            case NORMAL -> false;
            case LOW, HIGH -> true;
        };
        // 测量、预警、站内通知要么一起写入，要么一起回滚。
        var record = new HealthRecord();
        record.setElderUserId(elder);
        record.setMetricId(context.metricId());
        record.setMetricValue(value);
        record.setMeasuredAt(time);
        record.setSource(context.actorRole().name());
        record.setEnteredBy(actor);
        record.setIsAbnormal(abnormal);
        records.insert(record);
        if (Boolean.TRUE.equals(abnormal)) {
            var alert = new AlertRecord();
            alert.setRecordId(record.getRecordId());
            alert.setElderUserId(elder);
            alert.setMetricId(context.metricId());
            alert.setMetricValue(value);
            alert.setAlertType(assessment == Alert.LOW ? "BELOW_LOWER" : "ABOVE_UPPER");
            alerts.insert(alert);
            for (Long id : doctors.activeDoctors(elder)) {
                inbox.notify(id, "新的异常预警", "ALERT", alert.getAlertId());
            }
        }
        return new RecordSavedResponse(record.getRecordId().toString(), context.actorRole(), abnormal, assessment, match);
    }

    @Override
    public HealthStatsResponse stats(long elder, String code, String start, String end) {
        guard.requireElderAccess(elder);
        var from=MeasurementTime.parse(start);
        var until=MeasurementTime.parse(end);
        if (!from.isBefore(until)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "时间范围无效");
        var m = metrics.forStats(code);
        // 采用左闭右开区间，连续查询两天不会重复计算午夜的记录。
        var points = records.selectList(Wrappers.<HealthRecord>lambdaQuery()
                .eq(HealthRecord::getElderUserId, elder).eq(HealthRecord::getMetricId, m.getMetricId())
                .isNull(HealthRecord::getVoidedAt)
                .ge(HealthRecord::getMeasuredAt, from).lt(HealthRecord::getMeasuredAt, until)
                .orderByAsc(HealthRecord::getMeasuredAt).orderByAsc(HealthRecord::getRecordId))
                .stream().map(row -> new HealthPointResponse(row.getMeasuredAt().atZone(ZONE).toOffsetDateTime(),
                        row.getMetricValue(), row.getSource(), row.getIsAbnormal())).toList();
        BigDecimal average = points.isEmpty()? null : points.stream().map(HealthPointResponse::value)
                .reduce(BigDecimal.ZERO, BigDecimal::add).divide(BigDecimal.valueOf(points.size()),2, RoundingMode.HALF_UP);
        long abnormalCount = points.stream().filter(point -> Boolean.TRUE.equals(point.abnormal())).count();
        return new HealthStatsResponse(points, points.size(), average, abnormalCount, m.getUnit());
    }
}
