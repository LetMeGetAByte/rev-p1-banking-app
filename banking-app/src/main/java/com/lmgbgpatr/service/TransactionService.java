package com.lmgbgpatr.service;

import java.math.BigDecimal;
import java.security.Provider.Service;
import java.time.OffsetDateTime;

import javax.sql.DataSource;

import com.lmgbgpatr.dao.AccountDAO;
import com.lmgbgpatr.dao.TransactionDAO;
import com.lmgbgpatr.dto.ServiceResult;
import com.lmgbgpatr.dto.TransactionType;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.Transaction;

public class TransactionService {

    private static final AccountDAO accountDao = new AccountDAO();
    private static final TransactionDAO transactionDao = new TransactionDAO();
    private static final TransactionService INSTANCE = new TransactionService();

    private TransactionService() {}

    public static final TransactionService instance() {
        return INSTANCE;
    }
    
    public ServiceResult transfer(int originId, int destId, BigDecimal amount, TransactionType type) {
        if (amount.compareTo(new BigDecimal(0.009)) <= 0) {
            return new ServiceResult("Transaction", "Cannot transfer less than $0.01.", false);
        }

        Account originAcc = accountDao.getByID(originId);
        Account destAcc = accountDao.getByID(destId);

        if (amount.compareTo(originAcc.balance()) > 0) {
            return new ServiceResult("Transaction", "Cannot transfer more funds than an account has", false);
        }

        originAcc = originAcc.withBalance(originAcc.balance().subtract(amount));
        destAcc = destAcc.withBalance(destAcc.balance().add(amount));

        boolean updateStatus = accountDao.updateAccounts(originAcc, destAcc);

        if (!updateStatus) {
            return new ServiceResult(
                "Transaction",
                "An error occurred while completing your transaction. Please try again later.",
                false
            );
        }

        boolean txStatus = transactionDao.insert(
            new Transaction(-1, originAcc.accNo(), destAcc.accNo(), amount, type, OffsetDateTime.now())
        );

        if (txStatus) {
            return new ServiceResult("Transaction", "Transaction completed.", true);
        }

        return new ServiceResult(
                "Transaction",
                "An error occurred while completing your transaction, however your funds have been transferred successfully.",
                false
            );
    }

    public ServiceResult transfer(int originId, int destId, BigDecimal amount) {
        return transfer(originId, destId, amount, TransactionType.TRANSFER);
    }
    
    public ServiceResult deposit(int accountId, BigDecimal amount) {
        return transfer(0, accountId, amount, TransactionType.DEPOSIT);
    }

    public ServiceResult withdraw(int accountId, BigDecimal amount) {
        return transfer(accountId, 0, amount, TransactionType.WITHDRAWAL);
    }
}
