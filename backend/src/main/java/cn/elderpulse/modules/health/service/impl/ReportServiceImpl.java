package cn.elderpulse.modules.health.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.elderpulse.common.*;
import cn.elderpulse.modules.chat.service.Inbox;
import cn.elderpulse.modules.health.model.request.ReportCreateRequest;
import cn.elderpulse.modules.health.model.request.ReportDraftRequest;
import cn.elderpulse.modules.health.model.response.ReportDraftResponse;
import cn.elderpulse.modules.health.model.entity.HealthReport;
import java.math.BigDecimal;
import java.math.RoundingMode;
import cn.elderpulse.modules.health.mapper.HealthReportMapper;
import cn.elderpulse.modules.health.mapper.HealthRecordMapper;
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
    private final HealthRecordMapper records;
    private final AccessGuard guard;
    private final AccessDirectory directory;
    private final Inbox inbox;

    private long requireDoctor(long elder) {
        if (guard.requireElderAccess(elder) != Role.DOCTOR) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return StpUtil.getLoginIdAsLong();
    }

    @Override
    public PageResult<ReportDraftResponse> drafts(long elder, PageQuery page) {
        long author = requireDoctor(elder);
        var result = reports.selectPage(page.toPage(), Wrappers.<HealthReport>lambdaQuery()
                .eq(HealthReport::getElderUserId, elder).eq(HealthReport::getDoctorUserId, author)
                .eq(HealthReport::getStatus, "DRAFT").orderByDesc(HealthReport::getReportId));
        return new PageResult<>(result.getRecords().stream().map(this::draftView).toList(), result.getTotal());
    }

    private ReportDraftResponse draftView(HealthReport row) {
        return new ReportDraftResponse(row.getReportId().toString(), row.getPeriodStart(),
                row.getPeriodEnd().plusDays(1), row.getSuggestion());
    }

    private void applyDraft(HealthReport row, ReportDraftRequest body) {
        if (!body.start().isBefore(body.end())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "结束日期须晚于开始日期");
        }
        // 接口用左闭右开区间，数据库保存实际覆盖的最后一天。
        row.setPeriodStart(body.start());
        row.setPeriodEnd(body.end().minusDays(1));
        row.setSuggestion(body.advice() == null ? "" : body.advice());
    }

    @Override
    @Transactional
    public ReportDraftResponse createDraft(long elder, ReportDraftRequest body) {
        var row = new HealthReport();
        row.setDoctorUserId(requireDoctor(elder));
        row.setElderUserId(elder);
        row.setStatus("DRAFT");
        applyDraft(row, body);
        reports.insert(row);
        return draftView(row);
    }

    private HealthReport lockDraft(long elder, long id) {
        long author = requireDoctor(elder);
        // 编辑和发送锁住同一行。并发请求等待后读取最新状态，避免重复发通知。
        var row = reports.selectOne(Wrappers.<HealthReport>lambdaQuery()
                .eq(HealthReport::getReportId, id).eq(HealthReport::getElderUserId, elder)
                .eq(HealthReport::getDoctorUserId, author).last("FOR UPDATE"));
        if (row == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (!"DRAFT".equals(row.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "报告已经发送");
        }
        return row;
    }

    @Override
    @Transactional
    public ReportDraftResponse editDraft(long elder, long id, ReportDraftRequest body) {
        var row = lockDraft(elder, id);
        applyDraft(row, body);
        reports.updateById(row);
        return draftView(row);
    }

    @Override
    @Transactional
    public ReportSentResponse sendDraft(long elder, long id, long recipient) {
        var row = lockDraft(elder, id);
        if (row.getSuggestion() == null || row.getSuggestion().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "发送前请填写建议");
        }
        return deliver(row, recipient, null, row.getPeriodStart().toString(), row.getPeriodEnd().plusDays(1).toString());
    }

    @Override
    @Transactional
    public ReportSentResponse send(long elder, ReportCreateRequest request) {
        var row = new HealthReport();
        row.setDoctorUserId(requireDoctor(elder));
        row.setElderUserId(elder);
        row.setPeriodStart(MeasurementTime.parse(request.start()).toLocalDate());
        row.setPeriodEnd(MeasurementTime.parse(request.end()).minusNanos(1).toLocalDate());
        row.setSuggestion(request.advice());
        return deliver(row, request.recipientId(), request.metric(), request.start(), request.end());
    }

    private ReportSentResponse deliver(HealthReport row, long recipient, String metric, String start, String end) {
        long elder = row.getElderUserId();
        if (recipient != elder && (directory.activeRole(recipient).orElse(null) != Role.FAMILY
                || !directory.isBoundFamily(recipient, elder))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        var from = MeasurementTime.parse(start);
        var until = MeasurementTime.parse(end);
        if (!from.isBefore(until)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "时间范围无效");
        var metrics = records.summarize(elder, metric, from, until);
        if (metric != null && metrics.isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "指标不存在或已停用");
        var summary=new StringJoiner("；");
        for (var stats : metrics) {
            if (stats.samples() == 0) continue;
            // 使用精确总和计算，避免数据库 AVG 与 Java 二次舍入。
            var average = stats.total().divide(BigDecimal.valueOf(stats.samples()), 2, RoundingMode.HALF_UP);
            long unassessed = stats.unassessed();
            String line = "%s 共%d条，均值%s %s，异常%d次".formatted(
                    metric == null ? stats.code() : metric, stats.samples(), average, stats.unit(), stats.abnormal());
            summary.add(unassessed == 0 ? line : line + "，未评估" + unassessed + "条");
        }
        if (summary.length()==0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "所选时段没有记录");
        row.setSummary(summary.toString());
        row.setReceiverId(recipient);
        row.setStatus("SENT");
        row.setSentAt(LocalDateTime.now());
        if (row.getReportId() == null) reports.insert(row);
        else reports.updateById(row);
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
