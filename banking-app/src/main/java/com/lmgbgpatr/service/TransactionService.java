package com.lmgbgpatr.service;

import com.lmgbgpatr.dao.TransactionDAO;

import javax.sql.DataSource;

import com.lmgbgpatr.dao.AccountDAO;
import com.lmgbgpatr.dao.TransactionDAO;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.Transaction;

public class TransactionService {
    private static 
    //deposit, withdraw, transfer
    //deposit: take in account and amount
    //desposit: hardcode the "origin account" that transfers money into the account we want to deposit
    //transfer: takes in 2 accounts, first the giving account, 2nd the taking account, and the amount, then updates both of them, and inserts a new transaction with all the data
    public void transfer(Account givingAccount, Account takingAccount, int amount) {
        DataSource myData = datasource;
        AccountDAO myDAO = AccountDAO(myData);
        updateBalanceByID(givingAccount.id(), amount);
    }

}
