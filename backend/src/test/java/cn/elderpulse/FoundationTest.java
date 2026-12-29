package cn.elderpulse;

import cn.dev33.satoken.stp.StpUtil;
import cn.elderpulse.common.PageQuery;
import cn.elderpulse.common.PageResult;
import cn.elderpulse.modules.chat.websocket.NotificationSocket;
import cn.elderpulse.security.AccessDirectory;
import cn.elderpulse.security.Role;
import jakarta.validation.Validator;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.*;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.socket.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"demo", "dev"})
class FoundationTest {
    @TempDir static Path dir;
    @DynamicPropertySource
    static void uploadRoot(DynamicPropertyRegistry props) {
        props.add("elderpulse.upload-dir", dir::toString);
    }
    @Autowired MockMvc mvc;
    @Autowired PasswordEncoder encoder;
    @Autowired Validator validator;
    @Autowired NotificationSocket socket;
    @MockitoBean AccessDirectory directory;

    @Test void paginationAndPassword() {
        var query = new PageQuery();
        var page = query.toPage();
        assertEquals(20, page.getSize());
        assertEquals(0, PageResult.from(page).total());
        query.setSize(101);
        assertFalse(validator.validate(query).isEmpty());
        String hash = encoder.encode("example");
        assertTrue(encoder.matches("example", hash));
        assertFalse(encoder.matches("different", hash));
    }

    @Test void docsAndValidation() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.session.scheme").value("bearer"));
        mvc.perform(post("/api/demo/preview").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
        mvc.perform(post("/api/demo/preview").contentType(MediaType.APPLICATION_JSON).content("""
                {"current":{"elderId":1,"metric":"HEART_RATE","value":72,
                "measuredAt":"2025-01-01T09:00:00+08:00","source":"ELDER"},"recent":[]}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.data.alert").value("UNASSESSED"));
    }

    @Test void preflightAllowsOnlyConfiguredOriginsWithoutLogin() throws Exception {
        for (String origin : new String[]{"http://localhost:5173","http://unknown.invalid"}) {
            mvc.perform(options("/api/attachments").header("Origin",origin)
                    .header("Access-Control-Request-Method","POST")
                    .header("Access-Control-Request-Headers","authorization,content-type"))
                    .andExpect(origin.equals("http://localhost:5173") ? status().isOk() : status().isForbidden());
        }
    }

    @Test void attachmentAccessCheckedOnEveryRequest() throws Exception {
        String path = "/api/attachments";
        byte[] bytes = { (byte)0xff, (byte)0xd8, (byte)0xff, 1 };
        var file = new MockMultipartFile("file","../../a.jpg","image/jpeg",bytes);
        mvc.perform(multipart(path).file(file).param("conversationId","3").param("elderId","8"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
        // 只在测试进程内创建会话，生产代码不提供绕过登录的测试接口。
        String token = StpUtil.createLoginSession(11L);
        String auth = "Bearer " + token;
        when(directory.activeRole(11)).thenReturn(Optional.of(Role.FAMILY));
        when(directory.activeRole(3)).thenReturn(Optional.of(Role.DOCTOR));
        when(directory.isBoundFamily(11,8)).thenReturn(true);
        when(directory.isAssignedDoctor(3,8)).thenReturn(true);
        mvc.perform(multipart(path).file("file", new byte[]{1,2}).param("conversationId","3").param("elderId","8")
                .header("Authorization",auth)).andExpect(status().isUnsupportedMediaType());
        String response = mvc.perform(multipart(path).file(file).param("conversationId","3").param("elderId","8")
                .header("Authorization",auth)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String id = com.jayway.jsonpath.JsonPath.read(response, "$.data.attachmentId");
        mvc.perform(get(path+"/"+id).param("conversationId","3").param("elderId","8").header("Authorization",auth))
                .andExpect(status().isOk()).andExpect(content().bytes(bytes));
        when(directory.isBoundFamily(11,8)).thenReturn(false);
        mvc.perform(get(path+"/"+id).param("conversationId","3").param("elderId","8").header("Authorization",auth))
                .andExpect(status().isForbidden());
    }

    @Test void traceIsGeneratedForErrorsAndClearedBetweenRequests() throws Exception {
        var first = mvc.perform(get("/api/auth/me").header("X-Trace-Id", "untrusted"))
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getHeader("X-Trace-Id");
        assertNotNull(java.util.UUID.fromString(first));
        var second = mvc.perform(get("/api/demo/records")).andExpect(status().isOk())
                .andReturn().getResponse().getHeader("X-Trace-Id");
        assertNotNull(second);
        assertNotEquals(first, second);
        assertNull(org.slf4j.MDC.get("traceId"));
    }

    @Test void multipleTabsAndRevocation() throws Exception {
        var one = mock(WebSocketSession.class);
        var two = mock(WebSocketSession.class);
        String token = StpUtil.createLoginSession(42L);
        for (var session : java.util.List.of(one, two)) {
            socket.afterConnectionEstablished(session);
            socket.handleMessage(session, new TextMessage(token));
        }
        socket.push(42, NotificationSocket.Event.ALERT);
        verify(one).sendMessage(new TextMessage("ALERT"));
        verify(two).sendMessage(new TextMessage("ALERT"));
        socket.afterConnectionClosed(one, CloseStatus.NORMAL);
        socket.push(42, NotificationSocket.Event.MESSAGE);
        verify(one, never()).sendMessage(new TextMessage("MESSAGE"));
        verify(two).sendMessage(new TextMessage("MESSAGE"));
        StpUtil.logoutByTokenValue(token);
        socket.push(42, NotificationSocket.Event.REPORT);
        verify(two).close(CloseStatus.POLICY_VIOLATION);
        verify(two, never()).sendMessage(new TextMessage("REPORT"));
    }

    @Test void notificationOnlyReachesMatchingSession() throws Exception {
        var client = mock(WebSocketSession.class);
        String token = StpUtil.createLoginSession(22L);
        socket.afterConnectionEstablished(client);
        socket.handleMessage(client,new TextMessage(token));
        verify(client).sendMessage(new TextMessage("READY"));
        socket.push(23,NotificationSocket.Event.REPORT);
        verify(client,never()).sendMessage(new TextMessage("REPORT"));
        socket.push(22,NotificationSocket.Event.REPORT);
        verify(client).sendMessage(new TextMessage("REPORT"));
        socket.afterConnectionClosed(client,CloseStatus.NORMAL);
    }
}
