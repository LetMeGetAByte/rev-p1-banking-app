package com.lmgbgpatr.service;

import java.time.OffsetDateTime;


import com.lmgbgpatr.dao.LogDAO;
import com.lmgbgpatr.dto.ServiceResult;
import com.lmgbgpatr.model.Log;

public class LogService {

    private static final LogService INSTANCE = new LogService();

    private final LogDAO logDao = new LogDAO();

    private LogService() {}

    public static LogService instance() {
        return INSTANCE;
    }

    public ServiceResult addLog(int employeeId, String actionType, int affectedId, OffsetDateTime timestamp, String details) {
        Log myLog = new Log(1, employeeId, actionType, affectedId, timestamp, details);
        boolean txStatus = logDao.insert(myLog);

        if (txStatus) {
            return new ServiceResult("Activity Log", "Activity log created.", true);
        } else {
            return new ServiceResult("Activity Log", "Activity log failed to be created.", false);
        }
    }
}
