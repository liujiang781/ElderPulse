package cn.elderpulse.modules.health.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.elderpulse.common.*;
import cn.elderpulse.modules.chat.service.Inbox;
import cn.elderpulse.modules.health.model.request.ReportCreateRequest;
import cn.elderpulse.modules.health.model.entity.HealthReport;
import cn.elderpulse.modules.health.model.entity.MetricDict;
import cn.elderpulse.modules.health.mapper.HealthReportMapper;
import cn.elderpulse.modules.health.mapper.MetricDictMapper;
import cn.elderpulse.modules.health.service.HealthService;
import cn.elderpulse.modules.health.service.ReportService;
import cn.elderpulse.modules.health.model.response.ReportSentResponse;
import cn.elderpulse.modules.health.model.response.ReportResponse;
import cn.elderpulse.security.*;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.time.LocalDateTime;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Profile("mysql")
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {
    private final HealthReportMapper reports;
    private final MetricDictMapper metricsMapper;
    private final AccessGuard guard;
    private final AccessDirectory directory;
    private final HealthService health;
    private final Inbox inbox;

    @Transactional
    @Override
    public ReportSentResponse send(long elder, ReportCreateRequest request) {
        long recipient=request.recipientId();
        if (guard.requireElderAccess(elder)!=Role.DOCTOR || (recipient!=elder &&
                (directory.activeRole(recipient).orElse(null)!=Role.FAMILY || !directory.isBoundFamily(recipient, elder)))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        // 未指定指标时按各指标分别计算，避免将不同单位的数值混在一起求平均。
        var metrics = request.metric()==null
                ? metricsMapper.selectList(Wrappers.<MetricDict>lambdaQuery()
                    .eq(MetricDict::getStatus, 1).orderByAsc(MetricDict::getMetricId))
                    .stream().map(MetricDict::getMetricCode).toList()
                : List.of(request.metric());
        var summary=new StringJoiner("；");
        for (String code:metrics) {
            var stats=health.stats(elder, code, request.start(), request.end());
            if (stats.count()>0) summary.add("%s 共%d条，均值%s %s，异常%d次".formatted(
                    code, stats.count(), stats.average(), stats.unit(), stats.abnormalCount()));
        }
        if (summary.length()==0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "所选时段没有记录");
        // 数据库保存首尾日期，结束时刻为次日零点时应归到前一天。
        var start=MeasurementTime.parse(request.start()).toLocalDate();
        var end=MeasurementTime.parse(request.end()).minusNanos(1).toLocalDate();
        var row = new HealthReport();
        row.setElderUserId(elder);
        row.setDoctorUserId(StpUtil.getLoginIdAsLong());
        row.setPeriodStart(start);
        row.setPeriodEnd(end);
        row.setSummary(summary.toString());
        row.setSuggestion(request.advice());
        row.setReceiverId(recipient);
        row.setStatus("SENT");
        row.setSentAt(java.time.LocalDateTime.now());
        reports.insert(row);
        long id = row.getReportId();
        inbox.notify(recipient, "健康建议报告已送达", "REPORT", id);
        return new ReportSentResponse(Long.toString(id), "SENT", summary.toString());
    }

    @Override
    public PageResult<ReportResponse> list(long elder, PageQuery page) {
        Role role=guard.requireElderAccess(elder);
        return PageResult.from(reports.visible(page.toPage(), elder,
                StpUtil.getLoginIdAsLong(), role == Role.DOCTOR));
    }
}
