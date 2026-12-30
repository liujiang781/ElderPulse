package cn.elderpulse.modules.chat.controller;

import cn.elderpulse.common.ApiResult;
import cn.elderpulse.security.AccessGuard;
import cn.elderpulse.security.Role;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** 仅列出当前老人对应的沟通对象，发送与下载仍由各业务接口重新鉴权。 */
@RestController
@Profile("mysql")
@RequiredArgsConstructor
@SecurityRequirement(name = "session")
public class ContactController {
    private final AccessGuard guard;
    private final JdbcTemplate jdbc;

    public record Contact(String userId, String displayName, String role) {}

    @GetMapping("/api/elders/{elder}/contacts")
    public ApiResult<List<Contact>> contacts(@PathVariable long elder) {
        Role role = guard.requireElderAccess(elder);
        String condition = role == Role.DOCTOR ? """
            ((u.role='ELDER' and u.user_id=e.user_id) or
             (u.role='FAMILY' and exists (select 1 from family_binding f
               where f.elder_user_id=e.user_id and f.family_user_id=u.user_id and f.status=1)))
            """ : """
            u.role='DOCTOR' and exists (select 1 from doctor_elder d
                where d.elder_user_id=e.user_id and d.doctor_user_id=u.user_id and d.status=1)
            """;
        String sql = """
            select u.user_id, u.real_name, u.role from sys_user e cross join sys_user u
            where e.user_id=? and e.role='ELDER' and e.status=1 and u.status=1 and
            """ + condition + " order by u.role='ELDER' desc, u.user_id";
        return ApiResult.ok(jdbc.query(sql, (rs, row) ->
            new Contact(rs.getString(1), rs.getString(2), rs.getString(3)), elder));
    }
}
