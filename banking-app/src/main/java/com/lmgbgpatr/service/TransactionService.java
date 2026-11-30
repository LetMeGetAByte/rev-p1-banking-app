package com.lmgbgpatr.service;

import com.lmgbgpatr.dao.TransactionDAO;
import com.lmgbgpatr.dto.TransactionType;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import javax.sql.DataSource;

import com.lmgbgpatr.dao.AccountDAO;
import com.lmgbgpatr.dao.TransactionDAO;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.Transaction;

public class TransactionService {
    private static final TransactionDAO transactionDao = new TransactionDAO();
    private static final AccountDAO accountDao = new AccountDAO();
    
    //deposit, withdraw, transfer
    //deposit: take in account and amount
    //desposit: hardcode the "origin account" that transfers money into the account we want to deposit
    //transfer: takes in 2 accounts, first the giving account, 2nd the taking account, and the amount, then updates both of them, and inserts a new transaction with all the data
    public void transfer(int originId, int destId, double amount) {
        Account originAcc = accountDao.getByID(originId);
        Account destAcc = accountDao.getByID(destId);
        BigDecimal decAmount = new BigDecimal(amount);
        accountDao.updateBalanceByID(originId, (originAcc.balance().subtract(decAmount)).doubleValue());
        accountDao.updateBalanceByID(destId, (originAcc.balance().add(decAmount)).doubleValue());

        Transaction myTransaction = new Transaction(0, originId, destId, amount, TransactionType.TRANSFER, OffsetDateTime.now());
        transactionDao.insert(myTransaction);

    }
    
    public void deposit(int accountId, double amount) {
        transfer(0, accountId, amount);
    }

    public void withdraw(int accountId, double amount) {
        transfer(accountId, 0, amount);
    }

}
