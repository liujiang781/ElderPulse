package cn.elderpulse.security;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccessGuardTest {
    @Test void roleAloneNeverGrantsHealthAccess() {
        var data = mock(AccessDirectory.class);
        var guard = new AccessGuard(Optional.of(data));
        for (Role role : Role.values()) {
            when(data.activeRole(1)).thenReturn(Optional.of(role));
            assertThrows(ResponseStatusException.class, () -> guard.checkElder(1, 2));
        }
        when(data.activeRole(1)).thenReturn(Optional.of(Role.DOCTOR));
        when(data.isAssignedDoctor(1,2)).thenReturn(true, false);
        assertEquals(Role.DOCTOR, guard.checkElder(1,2));
        assertThrows(ResponseStatusException.class, () -> guard.checkElder(1,2));
        assertThrows(ResponseStatusException.class, () -> new AccessGuard(Optional.empty()).checkElder(1,2));
    }
}
