package com.lmgbgpatr.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.OffsetDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.lmgbgpatr.dao.LogDAO;
import com.lmgbgpatr.dto.ServiceResult;
import com.lmgbgpatr.model.Log;

@ExtendWith(MockitoExtension.class)
class LogServiceTest {

    @Mock LogDAO logDao;

    LogService service;

    @BeforeEach
    void setUp() {
        service = ServiceTestHelper.createWithMocks(LogService.class, java.util.Map.of(
            "logDao", logDao
        ));
    }

    @Test
    @DisplayName("addLog returns success and persists log fields")
    void addLogSuccess() {
        when(logDao.insert(any(Log.class))).thenReturn(true);
        OffsetDateTime ts = OffsetDateTime.now();

        ServiceResult result = service.addLog(2, "FREEZE_ACCOUNT", 10, ts, "Suspicious transfers");

        assertTrue(result.status());
        ArgumentCaptor<Log> captor = ArgumentCaptor.forClass(Log.class);
        verify(logDao).insert(captor.capture());
        Log saved = captor.getValue();
        assertEquals(2, saved.employeeId());
        assertEquals("FREEZE_ACCOUNT", saved.actionType());
        assertEquals(10, saved.affectedId());
        assertEquals(ts, saved.timestamp());
        assertEquals("Suspicious transfers", saved.details());
    }

    @Test
    @DisplayName("addLog returns failure when DAO insert fails")
    void addLogFailure() {
        when(logDao.insert(any(Log.class))).thenReturn(false);

        ServiceResult result = service.addLog(2, "WIRE_TRANSFER", 10, OffsetDateTime.now(), "Wire");

        assertFalse(result.status());
    }
}
