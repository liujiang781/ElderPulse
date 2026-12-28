package cn.elderpulse;

import com.fasterxml.jackson.databind.*;
import org.junit.jupiter.api.Test;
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
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired AlertRecordMapper alerts;
    @Autowired NotificationMapper notifications;

    String login(String name) throws Exception {
        var response=mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("username",name,"password","ElderPulse@2026"))))
                .andExpect(status().isOk()).andReturn().getResponse();
        return "Bearer "+json.readTree(response.getContentAsByteArray()).at("/data/accessToken").asText();
    }

    @Test void loginAndRoles() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"disabled_demo\",\"password\":\"ElderPulse@2026\"}"))
                .andExpect(status().isUnauthorized());
        var admin=login("admin");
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
        var sent=mvc.perform(post("/api/conversations/1/messages").header("Authorization",family)
                .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"TEXT\",\"text\":\"收到\"}"))
                .andExpect(status().isOk()).andReturn().getResponse();
        String messageId=json.readTree(sent.getContentAsByteArray()).at("/data/messageId").asText();
        assertTrue(Long.parseLong(messageId)>0);
        mvc.perform(get("/api/conversations/5/messages").header("Authorization",doctor))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items[0].text").value("收到"));
        mvc.perform(get("/api/conversations/2/messages").header("Authorization",family))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/notifications").header("Authorization",doctor))
                .andExpect(jsonPath("$.data.items[0].bizId").value(messageId))
                .andExpect(jsonPath("$.data.items[0].bizType").value("MESSAGE"));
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
