package com.lmgbgpatr.service;

import java.time.OffsetDateTime;


import com.lmgbgpatr.dao.AccountDAO;
import com.lmgbgpatr.dao.LogDAO;
import com.lmgbgpatr.dto.ServiceResult;
import com.lmgbgpatr.model.Log;

public class LogService {

    private final AccountDAO accountDao;
    private final LogDAO logDao;

    LogService(AccountDAO accountDao, LogDAO logDao) {
        this.accountDao = accountDao;
        this.logDao = logDao;
    }

    private static final class Holder {
        static final LogService INSTANCE = new LogService(new AccountDAO(), new LogDAO());
    }

    public static LogService instance() {
        return Holder.INSTANCE;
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
