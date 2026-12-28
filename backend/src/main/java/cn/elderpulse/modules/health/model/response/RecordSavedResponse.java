package cn.elderpulse.modules.health.model.response;

import cn.elderpulse.modules.health.domain.HealthRules.Alert;
import cn.elderpulse.modules.health.domain.HealthRules.Match;
import cn.elderpulse.security.Role;

public record RecordSavedResponse(String recordId, Role source, Boolean abnormal, Alert assessment, Match match) {}
