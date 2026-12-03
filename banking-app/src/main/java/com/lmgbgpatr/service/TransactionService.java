package com.lmgbgpatr.service;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.lmgbgpatr.dao.AccountDAO;
import com.lmgbgpatr.dao.TransactionDAO;
import com.lmgbgpatr.dto.AccountStanding;
import com.lmgbgpatr.dto.ServiceResult;
import com.lmgbgpatr.dto.TransactionType;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.Transaction;

public class TransactionService {

    private static final int NO_LIMIT_ACC_ID = 0;
    private static final TransactionService INSTANCE = new TransactionService();

    private final AccountDAO accountDao = new AccountDAO();
    private final TransactionDAO transactionDao = new TransactionDAO();
    private final SessionContext state = SessionContext.instance();

    private TransactionService() {}

    public static TransactionService instance() {
        return INSTANCE;
    }
    
    public ServiceResult transfer(Account org, Account dest, BigDecimal amount, TransactionType type) {
        if (org == null || dest == null) {
            return new ServiceResult("Transaction", "Account(s) could not be found.", false);
        }

        if (amount.compareTo(new BigDecimal("0.01")) < 0) {
            return new ServiceResult("Transaction", "Cannot transfer less than $0.01.", false);
        }

        if (amount.compareTo(new BigDecimal(500000).setScale(3)) > 0) {
            return new ServiceResult("Transaction", "Cannot transfer more than $500k at once.", false);
        }

        Account originAcc = accountDao.getByID(org.id());
        Account destAcc = accountDao.getByID(dest.id());

        if (originAcc == null || destAcc == null) {
            return new ServiceResult("Transaction", "Account(s) could not be found.", false);
        }

        if (originAcc.equals(destAcc)) {
            return new ServiceResult("Transaction", "Cannot transfer funds into the same account.", false);
        }

        if (amount.compareTo(originAcc.balance()) > 0) {
            return new ServiceResult("Transaction", "Cannot transfer more funds than an account has", false);
        }

        if (originAcc.standing() == AccountStanding.FROZEN) {
            return new ServiceResult("Transaction", "Cannot transfer funds from a frozen account", false);
        }

        if (destAcc.standing() == AccountStanding.FROZEN) {
            return new ServiceResult("Transaction", "Cannot transfer funds to a frozen account", false);
        }

        if (originAcc.standing() == AccountStanding.CLOSED) {
            return new ServiceResult("Transaction", "Cannot transfer funds from a closed account", false);
        }

        if (destAcc.standing() == AccountStanding.CLOSED) {
            return new ServiceResult("Transaction", "Cannot transfer funds to a closed account", false);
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

        Integer empID = state.isEmployee() ? state.id() : null;
        boolean txStatus = transactionDao.insert(
            new Transaction(-1, originAcc.accNo(), destAcc.accNo(), amount, originAcc.balance(), destAcc.balance(), type, empID, OffsetDateTime.now())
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

    public ServiceResult transfer(Account org, Account dest, BigDecimal amount) {
        return transfer(org, dest, amount, TransactionType.TRANSFER);
    }
    
    public ServiceResult deposit(Account account, BigDecimal amount) {
        return transfer(accountDao.getByID(NO_LIMIT_ACC_ID), account, amount, TransactionType.DEPOSIT);
    }

    public ServiceResult withdraw(Account account, BigDecimal amount) {
        return transfer(account, accountDao.getByID(NO_LIMIT_ACC_ID), amount, TransactionType.WITHDRAWAL);
    }
}
