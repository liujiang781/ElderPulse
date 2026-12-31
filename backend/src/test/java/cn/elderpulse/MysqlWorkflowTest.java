package cn.elderpulse;

import com.fasterxml.jackson.databind.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import cn.elderpulse.modules.chat.model.entity.Notification;
import cn.elderpulse.modules.chat.mapper.NotificationMapper;
import cn.elderpulse.modules.health.model.entity.AlertRecord;
import cn.elderpulse.modules.health.mapper.AlertRecordMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import cn.elderpulse.modules.chat.service.Inbox;
import static org.mockito.Mockito.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// 只允许在导入 schema.sql 和 seed.sql 的专用测试库运行。每个用例结束后回滚业务写入。
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("mysql")
@EnabledIfEnvironmentVariable(named="ELDERPULSE_TEST_MYSQL", matches="true")
@Transactional
class MysqlWorkflowTest {
    @TempDir static Path uploads;

    @DynamicPropertySource
    static void uploadRoot(DynamicPropertyRegistry props) {
        props.add("elderpulse.upload-dir", uploads::toString);
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired AlertRecordMapper alerts;
    @Autowired NotificationMapper notifications;
    @Autowired JdbcTemplate jdbc;
    @MockitoSpyBean Inbox inbox;

    @Test void writeContextChecksCurrentPermissionsBeforeMetricErrors() throws Exception {
        String path = "/api/elders/3/records";
        String body = """
                {"metric":"SYS_BP","unit":"mmHg","value":125,"measuredAt":"2025-04-01T08:00:00+08:00"}
                """;
        for (String user : new String[]{"admin", "doc_li", "elder_zhao"}) {
            mvc.perform(post(path).header("Authorization", login(user))
                    .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        }
        var family = login("family_chen");
        var invalid = body.replace("SYS_BP", "UNKNOWN");
        mvc.perform(post(path).header("Authorization", family).contentType(MediaType.APPLICATION_JSON)
                .content(invalid)).andExpect(status().isBadRequest());
        mvc.perform(delete("/api/elders/3/relations/F-1").header("Authorization", login("admin")))
                .andExpect(status().isOk());
        mvc.perform(post(path).header("Authorization", family).contentType(MediaType.APPLICATION_JSON)
                .content(invalid)).andExpect(status().isForbidden());
        mvc.perform(post(path).header("Authorization", login("elder_wang")).contentType(MediaType.APPLICATION_JSON)
                .content(body)).andExpect(status().isOk()).andExpect(jsonPath("$.data.source").value("ELDER"));
    }

    @Test void onlyResponsibleDoctorCanVoidAndReenter() throws Exception {
        String doctor = login("doc_zhang"), path = "/api/elders/3/records/4/void";
        String reason = "{\"reason\":\"测量值误填\"}";
        for (String other : new String[]{"doc_li", "admin", "family_chen", "elder_wang"}) {
            mvc.perform(patch(path).header("Authorization", login(other))
                    .contentType(MediaType.APPLICATION_JSON).content(reason)).andExpect(status().isForbidden());
        }
        mvc.perform(patch(path).header("Authorization", doctor).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\" \"}")).andExpect(status().isBadRequest());
        mvc.perform(patch(path).header("Authorization", doctor).contentType(MediaType.APPLICATION_JSON)
                .content(reason)).andExpect(status().isOk());
        mvc.perform(patch(path).header("Authorization", doctor).contentType(MediaType.APPLICATION_JSON)
                .content(reason)).andExpect(status().isConflict());
        assertEquals(1, jdbc.queryForObject("select count(*) from health_record where record_id=4 "
                + "and voided_at is not null and voided_by=1 and void_reason='测量值误填'", Integer.class));
        mvc.perform(get("/api/elders/3/stats?metric=SYS_BP&start=2026-12-20&end=2026-12-26")
                .header("Authorization", doctor)).andExpect(jsonPath("$.data.count").value(5))
                .andExpect(jsonPath("$.data.average").value(124)).andExpect(jsonPath("$.data.abnormalCount").value(1));
        mvc.perform(get("/api/elders/3/alerts").header("Authorization", doctor))
                .andExpect(jsonPath("$.data.items[?(@.recordId=='4')]").isEmpty());
        mvc.perform(get("/api/notifications").header("Authorization", doctor))
                .andExpect(jsonPath("$.data.items[?(@.notificationId=='1')]").isEmpty());
        mvc.perform(post("/api/elders/3/records").header("Authorization", doctor)
                .contentType(MediaType.APPLICATION_JSON).content("""
                {"metric":"SYS_BP","unit":"mmHg","value":121,"measuredAt":"2026-12-23T08:00:00+08:00"}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.data.match").value("NEW"));
    }

    @Test void readNotificationsOnlyAffectsCurrentAccount() throws Exception {
        String family = login("family_chen");
        for (int i=0; i<2; i++) {
            mvc.perform(patch("/api/notifications/read").header("Authorization", family)
                    .contentType(MediaType.APPLICATION_JSON).content("{\"ids\":[\"1\",\"2\"]}"))
                    .andExpect(status().isOk());
        }
        mvc.perform(get("/api/notifications").header("Authorization", family))
                .andExpect(jsonPath("$.data.items[?(@.notificationId=='2')]").isEmpty());
        assertEquals(0, jdbc.queryForObject("select is_read from notification where notification_id=1", Integer.class));
        assertEquals(1, jdbc.queryForObject("select is_read from notification where notification_id=2", Integer.class));
    }

    @Test void inclusiveWindowAndConfirmedConflict() throws Exception {
        var doctor = login("doc_zhang");
        var family = login("family_chen");
        String path = "/api/elders/3/records";
        String body = """
                {"metric":"SYS_BP","unit":"mmHg","value":141,"measuredAt":"2025-02-05T12:00:00+08:00"}
                """;
        mvc.perform(post(path).header("Authorization", doctor).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.match").value("NEW"));
        for (String time : new String[]{"11:59:00", "12:01:00"}) {
            mvc.perform(post(path).header("Authorization", family).contentType(MediaType.APPLICATION_JSON)
                    .content(body.replace("12:00:00", time))).andExpect(status().isConflict());
        }
        mvc.perform(post(path).header("Authorization", family).contentType(MediaType.APPLICATION_JSON)
                .content(body.replace("141", "142").replace("}", ",\"confirmDuplicate\":true}")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.match").value("CONFLICT"));
        mvc.perform(post(path).header("Authorization", doctor).contentType(MediaType.APPLICATION_JSON)
                .content(body.replace("12:00:00", "12:01:01"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.match").value("NEW"));
    }

    // 不使用测试外层事务，让真实服务事务在 HTTP 返回前完成回滚。
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void notificationFailureRollsBackAllThreeWrites() throws Exception {
        var doctor = login("doc_zhang");
        var counts = "select (select count(*) from health_record) records_total, "
                + "(select count(*) from alert_record) alerts_total, (select count(*) from notification) notes_total";
        var before = jdbc.queryForMap(counts);
        doAnswer(call -> {
            call.callRealMethod();
            throw new IllegalStateException("模拟通知写入后的异常");
        }).when(inbox).notify(anyLong(), anyString(), eq("ALERT"), anyLong());
        mvc.perform(post("/api/elders/3/records").header("Authorization", doctor)
                .contentType(MediaType.APPLICATION_JSON).content("""
                  {"metric":"SYS_BP","unit":"mmHg","value":141,"measuredAt":"2025-02-06T12:00:00+08:00"}
                  """)).andExpect(status().isInternalServerError());
        verify(inbox).notify(anyLong(), anyString(), eq("ALERT"), anyLong());
        assertEquals(before, jdbc.queryForMap(counts));
    }

    private static final String CONTACTS = "/api/elders/{elder}/contacts";

    private void expectContacts(String auth, String... ids) throws Exception {
        var expected = json.createArrayNode();
        for (String id : ids) {
            var contact = expected.addObject().put("userId", id);
            switch (id) {
                case "1" -> contact.put("role", "DOCTOR").put("displayName", "张伟");
                case "2" -> contact.put("role", "DOCTOR").put("displayName", "李娜");
                case "3" -> contact.put("role", "ELDER").put("displayName", "王建国");
                case "5" -> contact.put("role", "FAMILY").put("displayName", "陈晓");
                default -> throw new IllegalArgumentException(id);
            }
        }
        var response = mvc.perform(get(CONTACTS, 3).header("Authorization", auth))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andReturn().getResponse();
        assertEquals(expected, json.readTree(response.getContentAsByteArray()).path("data"));
    }

    @Test void contactsExposeOnlyCurrentPeersAndPublicFields() throws Exception {
        expectContacts(login("doc_zhang"), "3", "5");
        expectContacts(login("elder_wang"), "1");
        expectContacts(login("family_chen"), "1");
    }

    @Test void contactsRejectAnonymousAndLoggedOutSessions() throws Exception {
        mvc.perform(get(CONTACTS, 3)).andExpect(status().isUnauthorized());
        String token = login("elder_wang");
        mvc.perform(post("/api/auth/logout").header("Authorization", token)).andExpect(status().isOk());
        mvc.perform(get(CONTACTS, 3).header("Authorization", token)).andExpect(status().isUnauthorized());
    }

    @Test void contactsRejectAdminAndUnrelatedUsers() throws Exception {
        for (String user : new String[]{"admin", "doc_li", "elder_zhao"}) {
            mvc.perform(get(CONTACTS, 3).header("Authorization", login(user)))
                    .andExpect(status().isForbidden()).andExpect(jsonPath("$.data").doesNotExist());
        }
        mvc.perform(get(CONTACTS, 4).header("Authorization", login("family_chen")))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test void contactsFollowFamilyBindingWithoutRelogin() throws Exception {
        String admin = login("admin"), family = login("family_chen"), doctor = login("doc_zhang");
        expectContacts(family, "1");
        mvc.perform(delete("/api/elders/3/relations/F-1").header("Authorization", admin))
                .andExpect(status().isOk());
        mvc.perform(get(CONTACTS, 3).header("Authorization", family)).andExpect(status().isForbidden());
        expectContacts(doctor, "3");
        mvc.perform(post("/api/elders/3/relations").header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"FAMILY\",\"userId\":\"5\"}"))
                .andExpect(status().isOk());
        expectContacts(family, "1");
        expectContacts(doctor, "3", "5");
    }

    @Test void contactsFollowDoctorTransferWithoutRelogin() throws Exception {
        String previous = login("doc_zhang"), next = login("doc_li");
        String elder = login("elder_wang"), family = login("family_chen");
        expectContacts(previous, "3", "5");
        mvc.perform(post("/api/elders/3/relations").header("Authorization", login("admin"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"DOCTOR\",\"userId\":\"2\"}"))
                .andExpect(status().isOk());
        mvc.perform(get(CONTACTS, 3).header("Authorization", previous)).andExpect(status().isForbidden());
        expectContacts(next, "3", "5");
        expectContacts(elder, "2");
        expectContacts(family, "2");
    }

    @Test void contactsExcludeDisabledPeersAndRejectDisabledCaller() throws Exception {
        String family = login("family_chen"), doctor = login("doc_zhang"), elder = login("elder_wang");
        jdbc.update("update sys_user set status=0 where user_id=5");
        expectContacts(doctor, "3");
        mvc.perform(get(CONTACTS, 3).header("Authorization", family)).andExpect(status().isForbidden());
        jdbc.update("update sys_user set status=0 where user_id=1");
        expectContacts(elder);
    }

    String login(String name) throws Exception {
        var response=mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("username",name,"password","ElderPulse@2026"))))
                .andExpect(status().isOk()).andReturn().getResponse();
        return "Bearer "+json.readTree(response.getContentAsByteArray()).at("/data/accessToken").asText();
    }

    @Test void elderAndBoundFamilyCanReadArchiveAndTrendsButCannotEditArchive() throws Exception {
        String elder = login("elder_wang"), family = login("family_chen");
        String stats = "/stats?metric=SYS_BP&start=2026-12-20&end=2026-12-26";
        for (String auth : new String[]{elder, family}) {
            mvc.perform(get("/api/elders/3/archive").header("Authorization", auth)).andExpect(status().isOk());
            mvc.perform(get("/api/elders/3" + stats).header("Authorization", auth))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.data.count").value(6))
                    .andExpect(jsonPath("$.data.average").value(126.83))
                    .andExpect(jsonPath("$.data.abnormalCount").value(2));
            mvc.perform(get("/api/elders/4" + stats).header("Authorization", auth))
                    .andExpect(status().isForbidden());
            mvc.perform(put("/api/elders/3/archive").header("Authorization", auth)
                    .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
        }

        // 解绑不要求家属重新登录。同一令牌应立即失去权限，老人本人的访问不受影响。
        mvc.perform(delete("/api/elders/3/relations/F-1").header("Authorization", login("admin")))
                .andExpect(status().isOk());
        for (String path : new String[]{"/api/elders/3/archive", "/api/elders/3" + stats}) {
            mvc.perform(get(path).header("Authorization", family)).andExpect(status().isForbidden());
            mvc.perform(get(path).header("Authorization", elder)).andExpect(status().isOk());
        }
    }

    @Test void loginAndRoles() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"disabled_demo\",\"password\":\"ElderPulse@2026\"}"))
                .andExpect(status().isUnauthorized());
        var admin=login("admin");
        mvc.perform(get("/api/elders").header("Authorization",admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].elderId").value("3"))
                .andExpect(jsonPath("$.data[0].displayName").isNotEmpty());
        mvc.perform(get("/api/elders/3/relations").header("Authorization",admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").isNotEmpty());
        mvc.perform(get("/api/users?role=ELDER").header("Authorization",admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.items[0].passwordHash").doesNotExist());
        mvc.perform(get("/api/elders/3/archive").header("Authorization",admin)).andExpect(status().isForbidden());
        mvc.perform(get("/api/elders/3/archive").header("Authorization",login("doc_li"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/elders/3/archive").header("Authorization",login("elder_wang"))).andExpect(status().isOk());
        var family=login("family_chen");
        mvc.perform(get("/api/elders/4/archive").header("Authorization",family)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/elders/3/relations/F-1").header("Authorization",admin)).andExpect(status().isOk());
        mvc.perform(get("/api/elders/3/archive").header("Authorization",family)).andExpect(status().isForbidden());
        mvc.perform(post("/api/elders/3/relations").header("Authorization",admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"FAMILY\",\"userId\":\"5\"}")).andExpect(status().isOk());
        mvc.perform(get("/api/elders/3/archive").header("Authorization",family)).andExpect(status().isOk());
        mvc.perform(post("/api/auth/logout").header("Authorization",family)).andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").header("Authorization",family)).andExpect(status().isUnauthorized());
    }

    @Test void unassessedMeasurementsStayNullAndStillContributeToAverage() throws Exception {
        var auth = login("doc_zhang");
        String base = "/api/elders/3";
        mvc.perform(post(base + "/records").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content("""
                {"metric":"DIA_BP","unit":"mmHg","value":78,"measuredAt":"2025-01-01T12:00:00+08:00"}
                """)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.assessment").value("UNASSESSED"));
        var stats = mvc.perform(get(base + "/stats?metric=DIA_BP&start=2025-01-01&end=2026-12-26")
                .header("Authorization", auth)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.count").value(2))
                .andExpect(jsonPath("$.data.average").value(80))
                .andExpect(jsonPath("$.data.abnormalCount").value(0)).andReturn().getResponse();
        for (var point : json.readTree(stats.getContentAsByteArray()).at("/data/points")) {
            assertTrue(point.path("abnormal").isNull());
        }
        mvc.perform(post(base + "/reports").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content("""
                {"start":"2026-12-20","end":"2026-12-26","advice":"示例建议","recipientId":"3"}
                """)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary").value(org.hamcrest.Matchers.containsString("未评估1条")));
    }

    @Test void conversationsAndAttachmentsAreScopedToOneElder() throws Exception {
        String admin = login("admin"), doctor = login("doc_zhang"), family = login("family_chen");
        String send = "/api/conversations/1/messages", history = "/api/conversations/5/messages";
        mvc.perform(get(history + "?elderId=4").header("Authorization", doctor))
                .andExpect(status().isForbidden());
        // 在同一个事务中让医生和家属同时关联两位老人，结束后回滚。
        for (String body : new String[]{"{\"type\":\"FAMILY\",\"userId\":\"5\"}",
                                        "{\"type\":\"DOCTOR\",\"userId\":\"1\"}"}) {
            mvc.perform(post("/api/elders/4/relations").header("Authorization", admin)
                    .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
        }
        mvc.perform(get(history).header("Authorization", doctor)).andExpect(status().isBadRequest());
        mvc.perform(post(send).header("Authorization", family).contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"TEXT\",\"text\":\"请选择老人\"}")).andExpect(status().isBadRequest());

        byte[] image = {(byte) 0xff, (byte) 0xd8, (byte) 0xff, 0};
        var upload = mvc.perform(multipart("/api/attachments").file("file", image)
                .param("conversationId", "1").param("elderId", "3").header("Authorization", family))
                .andExpect(status().isOk()).andReturn().getResponse();
        String id = json.readTree(upload.getContentAsByteArray()).at("/data/attachmentId").asText();
        String message = "{\"type\":\"IMAGE\",\"attachmentId\":\"" + id + "\"}";
        mvc.perform(post(send + "?elderId=4").header("Authorization", family).contentType(MediaType.APPLICATION_JSON)
                .content(message)).andExpect(status().isNotFound());
        mvc.perform(post(send + "?elderId=3").header("Authorization", family).contentType(MediaType.APPLICATION_JSON)
                .content(message)).andExpect(status().isOk());
        mvc.perform(get(history + "?elderId=3").header("Authorization", doctor))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items[0].attachmentId").value(id));
        mvc.perform(get(history + "?elderId=4").header("Authorization", doctor))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(0));
        mvc.perform(post(send + "?elderId=4").header("Authorization", family)
                .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"TEXT\",\"text\":\"另一位老人\"}"))
                .andExpect(status().isOk());
        mvc.perform(get(history + "?elderId=3").header("Authorization", doctor))
                .andExpect(jsonPath("$.data.items[0].attachmentId").value(id));
        mvc.perform(get(history + "?elderId=4").header("Authorization", doctor))
                .andExpect(jsonPath("$.data.items[0].text").value("另一位老人"));
        mvc.perform(multipart("/api/attachments").file("file", image)
                .param("conversationId", "1").header("Authorization", family)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/attachments/" + id + "?conversationId=5").header("Authorization", doctor))
                .andExpect(status().isBadRequest());
        String download = "/api/attachments/" + id + "?conversationId=5&elderId=";
        mvc.perform(get(download + "3").header("Authorization", doctor))
                .andExpect(status().isOk()).andExpect(content().bytes(image));
        mvc.perform(get(download + "4").header("Authorization", doctor)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/elders/3/relations/F-1").header("Authorization", admin))
                .andExpect(status().isOk());
        mvc.perform(get(download + "3").header("Authorization", doctor)).andExpect(status().isForbidden());
        mvc.perform(get(history + "?elderId=3").header("Authorization", doctor)).andExpect(status().isForbidden());
    }

    @Test void draftsRemainPrivateUntilSentOnce() throws Exception {
        String doctor = login("doc_zhang"), family = login("family_chen");
        String reports = "/api/elders/3/reports", drafts = reports + "/drafts";
        String recipient = "{\"recipientId\":\"5\"}";
        String dates = "{\"start\":\"2026-12-20\",\"end\":\"2026-12-26\"}";
        var saved = mvc.perform(post(drafts).header("Authorization", doctor)
                .contentType(MediaType.APPLICATION_JSON).content(dates))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.end").value("2026-12-26"))
                .andReturn().getResponse();
        String id = json.readTree(saved.getContentAsByteArray()).at("/data/reportId").asText();
        String draft = drafts + "/" + id;
        var notices = Wrappers.<Notification>lambdaQuery().eq(Notification::getBizType, "REPORT")
                .eq(Notification::getBizId, Long.valueOf(id));
        assertEquals(0L, notifications.selectCount(notices));
        for (String auth : new String[]{family, login("elder_wang"), login("doc_li")}) {
            mvc.perform(get(drafts).header("Authorization", auth)).andExpect(status().isForbidden());
        }
        mvc.perform(get(reports).header("Authorization", doctor)).andExpect(jsonPath("$.data.total").value(1));
        mvc.perform(post(draft + "/send").header("Authorization", doctor)
                .contentType(MediaType.APPLICATION_JSON).content(recipient)).andExpect(status().isBadRequest());
        String advice = """
                {"start":"2026-12-20","end":"2026-12-26","advice":"草稿内容"}
                """;
        mvc.perform(put(draft).header("Authorization", doctor)
                .contentType(MediaType.APPLICATION_JSON).content(advice.replace("2026", "2020")))
                .andExpect(status().isOk());
        mvc.perform(post(draft + "/send").header("Authorization", doctor)
                .contentType(MediaType.APPLICATION_JSON).content(recipient)).andExpect(status().isBadRequest());
        mvc.perform(get(drafts).header("Authorization", doctor)).andExpect(jsonPath("$.data.total").value(1));
        mvc.perform(put(draft).header("Authorization", doctor).contentType(MediaType.APPLICATION_JSON)
                .content(advice)).andExpect(status().isOk());
        mvc.perform(post(draft + "/send").header("Authorization", doctor)
                .contentType(MediaType.APPLICATION_JSON).content("{\"recipientId\":\"4\"}")).andExpect(status().isForbidden());
        assertEquals(0L, notifications.selectCount(notices));
        mvc.perform(post(draft + "/send").header("Authorization", doctor)
                .contentType(MediaType.APPLICATION_JSON).content(recipient)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reportId").value(id));
        mvc.perform(post(draft + "/send").header("Authorization", doctor)
                .contentType(MediaType.APPLICATION_JSON).content(recipient)).andExpect(status().isConflict());
        assertEquals(1L, notifications.selectCount(notices));
        mvc.perform(get(drafts).header("Authorization", doctor)).andExpect(jsonPath("$.data.total").value(0));
        mvc.perform(get(reports).header("Authorization", family))
                .andExpect(jsonPath("$.data.items[0].advice").value("草稿内容"));
    }

    @Test void doctorTransferKeepsDraftPrivateButSharesSentReports() throws Exception {
        String previous = login("doc_zhang"), next = login("doc_li");
        String reports = "/api/elders/3/reports", drafts = reports + "/drafts";
        String body = "{\"start\":\"2026-12-20\",\"end\":\"2026-12-26\",\"advice\":\"私有草稿\"}";
        var saved = mvc.perform(post(drafts).header("Authorization", previous)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk()).andReturn().getResponse();
        String id = json.readTree(saved.getContentAsByteArray()).at("/data/reportId").asText();
        mvc.perform(post("/api/elders/3/relations").header("Authorization", login("admin"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"DOCTOR\",\"userId\":\"2\"}"))
                .andExpect(status().isOk());
        mvc.perform(put(drafts + "/" + id).header("Authorization", previous)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        mvc.perform(get(drafts).header("Authorization", next)).andExpect(jsonPath("$.data.total").value(0));
        mvc.perform(get(reports).header("Authorization", next)).andExpect(jsonPath("$.data.total").value(1));
        mvc.perform(put(drafts + "/" + id).header("Authorization", next)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isNotFound());
        mvc.perform(get("/api/conversations/5/messages?elderId=3").header("Authorization", previous))
                .andExpect(status().isForbidden());
    }

    @Test void aggregateSummaryUsesOnlySelectedMetricAndExcludesEnd() throws Exception {
        String doctor = login("doc_zhang");
        String report = """
                {"start":"2026-12-20","end":"2026-12-26","advice":"汇总","recipientId":"3","metric":"SYS_BP"}
                """;
        String path = "/api/elders/3/reports";
        mvc.perform(post(path).header("Authorization",doctor).contentType(MediaType.APPLICATION_JSON)
                .content(report)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary").value("SYS_BP 共6条，均值126.83 mmHg，异常2次"));
        mvc.perform(post(path).header("Authorization",doctor).contentType(MediaType.APPLICATION_JSON)
                .content(report.replace("SYS_BP", "INVALID"))).andExpect(status().isBadRequest());
        mvc.perform(post(path).header("Authorization",doctor).contentType(MediaType.APPLICATION_JSON)
                .content(report.replace("12-26", "12-25"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary").value(org.hamcrest.Matchers.startsWith("SYS_BP 共5条")));
    }

    @Test void reportsAndMessages() throws Exception {
        String doctor=login("doc_zhang"),family=login("family_chen"),elder=login("elder_wang");
        String path="/api/elders/3/reports";
        String report="""
            {"start":"2026-12-20","end":"2026-12-26","advice":"示例建议","recipientId":"5"}
            """;
        mvc.perform(post(path).header("Authorization",doctor).contentType(MediaType.APPLICATION_JSON)
                .content(report.replace("\"5\"","\"4\""))).andExpect(status().isForbidden());
        mvc.perform(post(path).header("Authorization",doctor).contentType(MediaType.APPLICATION_JSON)
                .content(report)).andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("SENT"));
        mvc.perform(get(path).header("Authorization",family)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].advice").value("示例建议"));
        mvc.perform(get(path).header("Authorization",elder)).andExpect(jsonPath("$.data.total").value(0));
        var sent=mvc.perform(post("/api/conversations/1/messages?elderId=3").header("Authorization",family)
                .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"TEXT\",\"text\":\"收到\"}"))
                .andExpect(status().isOk()).andReturn().getResponse();
        String messageId=json.readTree(sent.getContentAsByteArray()).at("/data/messageId").asText();
        assertTrue(Long.parseLong(messageId)>0);
        mvc.perform(get("/api/conversations/5/messages?elderId=3").header("Authorization",doctor))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items[0].text").value("收到"));
        mvc.perform(get("/api/conversations/2/messages?elderId=3").header("Authorization",family))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/notifications").header("Authorization",doctor))
                .andExpect(jsonPath("$.data.items[0].bizId").value(messageId))
                .andExpect(jsonPath("$.data.items[0].bizType").value("MESSAGE"))
                .andExpect(jsonPath("$.data.items[0].detail").value("陈晓（王建国的会话）：收到"));
        mvc.perform(delete("/api/elders/3/relations/F-1").header("Authorization", login("admin")))
                .andExpect(status().isOk());
        mvc.perform(get("/api/notifications").header("Authorization", doctor))
                .andExpect(jsonPath("$.data.items[0].detail").value("关联内容已不可用"));
    }

    @Test void noticesAndDoctorTransfer() throws Exception {
        String admin=login("admin"),doctor=login("doc_zhang"),elder=login("elder_wang");
        String notice="{\"title\":\"标题\",\"content\":\"公告内容\"}";
        mvc.perform(post("/api/notices").header("Authorization",elder).contentType(MediaType.APPLICATION_JSON)
                .content(notice)).andExpect(status().isForbidden());
        mvc.perform(post("/api/notices").header("Authorization",admin).contentType(MediaType.APPLICATION_JSON)
                .content(notice)).andExpect(status().isOk());
        mvc.perform(get("/api/notices").header("Authorization",elder)).andExpect(jsonPath("$.data.total").value(2));
        mvc.perform(post("/api/elders/3/relations").header("Authorization",admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"DOCTOR\",\"userId\":\"2\"}")).andExpect(status().isOk());
        mvc.perform(get("/api/elders/3/archive").header("Authorization",doctor)).andExpect(status().isForbidden());
        mvc.perform(get("/api/elders/3/archive").header("Authorization",login("doc_li"))).andExpect(status().isOk());
    }

    @Test void profileAndThresholdUpdates() throws Exception {
        String doctor=login("doc_zhang");
        for (String type : new String[]{"A","B"}) {
            mvc.perform(put("/api/elders/3/archive").header("Authorization",doctor)
                    .contentType(MediaType.APPLICATION_JSON).content("{\"bloodType\":\""+type+"\"}"))
                    .andExpect(status().isOk());
            mvc.perform(get("/api/elders/3/archive").header("Authorization",doctor))
                    .andExpect(jsonPath("$.data.bloodType").value(type));
        }
        for (int upper : new int[]{70,80}) {
            mvc.perform(put("/api/elders/3/thresholds/HR").header("Authorization",doctor)
                    .contentType(MediaType.APPLICATION_JSON).content("{\"lower\":50,\"upper\":"+upper+"}"))
                    .andExpect(status().isOk());
        }
        mvc.perform(post("/api/elders/3/records").header("Authorization",doctor)
                .contentType(MediaType.APPLICATION_JSON).content("""
                {"metric":"HR","value":75,"unit":"bpm","measuredAt":"2025-02-01T12:00:00+08:00"}
                """)).andExpect(jsonPath("$.data.assessment").value("NORMAL"));
    }

    @Test void pagedHistoryStaysWithinElderScope() throws Exception {
        String doctor=login("doc_zhang");
        String url="/api/elders/3/records?size=1&page=";
        var first=mvc.perform(get(url+1).header("Authorization",doctor)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1)).andReturn().getResponse();
        var second=mvc.perform(get(url+2).header("Authorization",doctor)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1)).andReturn().getResponse();
        var a=json.readTree(first.getContentAsByteArray()).path("data");
        var b=json.readTree(second.getContentAsByteArray()).path("data");
        assertEquals(10,a.path("total").asInt());
        assertEquals(a.path("total"),b.path("total"));
        assertNotEquals(a.at("/items/0/recordId"),b.at("/items/0/recordId"));
    }

    @Test void measurementsAndAlerts() throws Exception {
        var doctor=login("doc_zhang");
        mvc.perform(get("/api/elders/3/stats?metric=SYS_BP&start=2026-12-20&end=2026-12-26")
                .header("Authorization",doctor)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.average").value(126.83))
                .andExpect(jsonPath("$.data.abnormalCount").value(2));
        var family=login("family_chen");
        String body="""
                {"metric":"SYS_BP","unit":"mmHg","value":141,"measuredAt":"2025-01-01T12:00:00+08:00","source":"DOCTOR"}
                """;
        String path="/api/elders/3/records";
        var response=mvc.perform(post(path).header("Authorization",family).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.source").value("FAMILY"))
                .andExpect(jsonPath("$.data.abnormal").value(true)).andReturn().getResponse();
        long id=json.readTree(response.getContentAsByteArray()).at("/data/recordId").asLong();
        var alert=alerts.selectOne(Wrappers.<AlertRecord>lambdaQuery().eq(AlertRecord::getRecordId,id));
        assertNotNull(alert);
        assertEquals(1L,notifications.selectCount(Wrappers.<Notification>lambdaQuery()
                .eq(Notification::getBizId,alert.getAlertId()).eq(Notification::getUserId,1L)
                .eq(Notification::getBizType,"ALERT")).longValue());
        String handle="/api/elders/3/alerts/"+alert.getAlertId()+"/handle";
        mvc.perform(patch(handle).header("Authorization",doctor)).andExpect(status().isOk());
        mvc.perform(patch(handle).header("Authorization",doctor)).andExpect(status().isConflict());
        mvc.perform(get("/api/elders/3/alerts").header("Authorization",doctor)).andExpect(status().isOk());
        mvc.perform(post(path).header("Authorization",family).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }
}
