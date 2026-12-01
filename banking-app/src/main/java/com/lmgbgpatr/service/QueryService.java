package com.lmgbgpatr.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.lmgbgpatr.dao.AccountDAO;
import com.lmgbgpatr.dao.LogDAO;
import com.lmgbgpatr.dao.NoteDAO;
import com.lmgbgpatr.dao.TransactionDAO;
import com.lmgbgpatr.dao.UserDAO;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.Transaction;
import com.lmgbgpatr.model.User;

public class QueryService {

    private static final UserDAO userDao = new UserDAO();
    private static final AccountDAO accountDao = new AccountDAO();
    private static final TransactionDAO transactionDao = new TransactionDAO();
    private static final LogDAO logDao = new LogDAO();
    private static final NoteDAO noteDao = new NoteDAO();

    private static final SessionContext state = SessionContext.instance();
    private static final QueryService INSTANCE = new QueryService();

    private QueryService() {}

    public static QueryService instance() {
        return INSTANCE;
    }

    private static boolean filterTx(Set<Integer> whitelist, Transaction tx) {
        return whitelist.contains(tx.orgID()) || whitelist.contains(tx.destID());
    }

    public List<User> getUsers() {
        if (state.isEmployee()) {
            return userDao.getAll();
        }
        return List.of(userDao.getByID(state.id()));
    }

    public List<Account> getAccounts() {
        if (state.isEmployee()) {
            return accountDao.getAll();
        }
        int custId = state.id();
        return accountDao.getByCustID(custId);
    }

    public List<Transaction> getTransactions() {
        if (state.isEmployee()) {
            return transactionDao.getAll();
        }
        return getTransactions(getAccounts());
    }

    // Replace with transactionDao.getByAccountIDs(accountIds) or a SQL JOIN
    public List<Transaction> getTransactions(List<Account> accounts) {
        if (state.isEmployee()) {
            return transactionDao.getAll();
        }
        Set<Integer> accountIds = accounts.stream()
                .map(Account::id)
                .collect(Collectors.toSet());

        return transactionDao.getAll().stream()
                .filter(tx -> filterTx(accountIds, tx))
                .toList();
    }

    @Override
    public QueryService clone() throws UnsupportedOperationException {
        throw new UnsupportedOperationException();
    }
}
