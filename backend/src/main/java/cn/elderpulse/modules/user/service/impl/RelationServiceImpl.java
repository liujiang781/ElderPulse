package cn.elderpulse.modules.user.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.elderpulse.modules.user.model.request.RelationBindRequest;
import cn.elderpulse.modules.user.model.entity.DoctorElder;
import cn.elderpulse.modules.user.model.entity.FamilyBinding;
import cn.elderpulse.modules.user.enums.RelationType;
import cn.elderpulse.modules.user.mapper.DoctorElderMapper;
import cn.elderpulse.modules.user.mapper.FamilyBindingMapper;
import cn.elderpulse.modules.user.mapper.UserMapper;
import cn.elderpulse.modules.user.service.RelationService;
import cn.elderpulse.modules.user.model.response.BindingResponse;
import cn.elderpulse.modules.user.model.response.ElderResponse;
import cn.elderpulse.modules.user.model.response.RelationStatusResponse;
import cn.elderpulse.modules.user.model.response.RelationResponse;
import cn.elderpulse.security.*;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Profile("mysql")
@RequiredArgsConstructor
public class RelationServiceImpl implements RelationService {
    private final UserMapper users;
    private final DoctorElderMapper doctors;
    private final FamilyBindingMapper families;
    private final AccessGuard guard;
    private final AccessDirectory directory;

    @Override
    public List<ElderResponse> elders() {
        long id = StpUtil.getLoginIdAsLong();
        return users.elders(id);
    }

    @Override
    public List<RelationResponse> relations(long elder) {
        guard.requireRole(Role.ADMIN);
        return users.relations(elder);
    }

    @Transactional
    @Override
    public BindingResponse bind(long elder, RelationBindRequest input) {
        guard.requireRole(Role.ADMIN);
        // 同一老人同时只能有一位负责医生。按老人锁定，改派与重新启用旧关系在同一事务完成。
        if (users.lockElder(elder) == null || directory.activeRole(input.userId()).orElse(null) != Role.valueOf(input.type().name())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "账号角色或状态不匹配");
        }
        boolean doctor = input.type()==RelationType.DOCTOR;
        long id;
        if (doctor) {
            doctors.update(null, Wrappers.<DoctorElder>lambdaUpdate()
                    .eq(DoctorElder::getElderUserId, elder).eq(DoctorElder::getStatus, 1)
                    .set(DoctorElder::getStatus, 0));
            var row = doctors.selectOne(Wrappers.<DoctorElder>lambdaQuery()
                    .eq(DoctorElder::getElderUserId, elder).eq(DoctorElder::getDoctorUserId, input.userId()));
            if (row == null) {
                row = new DoctorElder();
                row.setDoctorUserId(input.userId());
                row.setElderUserId(elder);
                doctors.insert(row);
            } else {
                row.setStatus(1);
                doctors.updateById(row);
            }
            id = row.getAssignmentId();
        } else {
            var row = families.selectOne(Wrappers.<FamilyBinding>lambdaQuery()
                    .eq(FamilyBinding::getElderUserId, elder).eq(FamilyBinding::getFamilyUserId, input.userId()));
            if (row == null) {
                row = new FamilyBinding();
                row.setFamilyUserId(input.userId());
                row.setElderUserId(elder);
                families.insert(row);
            } else {
                row.setStatus(1);
                families.updateById(row);
            }
            id = row.getBindingId();
        }
        return new BindingResponse((doctor?"D-":"F-")+id, true);
    }

    @Transactional
    @Override
    public RelationStatusResponse unbind(long elder, String relation) {
        guard.requireRole(Role.ADMIN);
        if (!relation.matches("[DF]-[1-9][0-9]{0,17}")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        long id = Long.parseLong(relation.substring(2));
        if (users.lockElder(elder) == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        int changed = relation.startsWith("D-")
                ? doctors.update(null, Wrappers.<DoctorElder>lambdaUpdate()
                    .eq(DoctorElder::getAssignmentId, id).eq(DoctorElder::getElderUserId, elder)
                    .eq(DoctorElder::getStatus, 1).set(DoctorElder::getStatus, 0))
                : families.update(null, Wrappers.<FamilyBinding>lambdaUpdate()
                    .eq(FamilyBinding::getBindingId, id).eq(FamilyBinding::getElderUserId, elder)
                    .eq(FamilyBinding::getStatus, 1).set(FamilyBinding::getStatus, 0));
        if (changed==0) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return new RelationStatusResponse(false);
    }
}
