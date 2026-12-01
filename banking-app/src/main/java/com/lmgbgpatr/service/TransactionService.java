package com.lmgbgpatr.service;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import javax.sql.DataSource;

import com.lmgbgpatr.dao.AccountDAO;
import com.lmgbgpatr.dao.TransactionDAO;
import com.lmgbgpatr.dto.TransactionType;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.Transaction;

public class TransactionService {

    private static final TransactionDAO transactionDao = new TransactionDAO();
    private static final AccountDAO accountDao = new AccountDAO();
    private static final TransactionService INSTANCE = new TransactionService();

    private TransactionService() {}

    public static final TransactionService instance() {
        return INSTANCE;
    }
    
    public void transfer(int originId, int destId, BigDecimal amount) throws IllegalArgumentException {

        Account originAcc = accountDao.getByID(originId);
        Account destAcc = accountDao.getByID(destId);

        if (amount.compareTo(originAcc.balance()) < 0) {
            throw new IllegalArgumentException("Cannot transfer more funds than an account has");
        }

        accountDao.updateBalanceByID(originId, (originAcc.balance().subtract(amount)).doubleValue());
        accountDao.updateBalanceByID(destId, (originAcc.balance().add(amount)).doubleValue());

        Transaction myTransaction = new Transaction(0, originId, destId, amount, TransactionType.TRANSFER, OffsetDateTime.now());
        transactionDao.insert(myTransaction);
    }
    
    public void deposit(int accountId, BigDecimal amount) {
        transfer(0, accountId, amount);
    }

    public void withdraw(int accountId, BigDecimal amount) {
        transfer(accountId, 0, amount);
    }

    @Override
    public TransactionService clone() throws UnsupportedOperationException {
        throw new UnsupportedOperationException();
    }
}
