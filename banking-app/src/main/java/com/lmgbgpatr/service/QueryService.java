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

    private static boolean filterAccount(Set<Integer> whitelist, Account account) {
        return whitelist.contains(account.custID());
    }

    private static boolean filterTx(Set<Integer> whitelist, Transaction tx) {
        return whitelist.contains(tx.orgID()) || whitelist.contains(tx.destID());
    }

    public List<User> getUsers() {
        List<User> users = new ArrayList<>();

        if (state.isEmployee()) {
            users = userDao.getAll();
        } else {
            users.add(userDao.getByID(state.id()));
        }

        return users;
    }

    public List<Account> getAccounts() {
        Set<Integer> users = getUsers().stream().map(user -> user.id()).collect(Collectors.toSet());
        List<Account> accounts = accountDao.getAll().stream().filter(acc -> filterAccount(users, acc)).toList();

        return accounts;
    }

    public List<Transaction> getTransactions() {
        Set<Integer> accounts = getAccounts().stream().map(account -> account.custID()).collect(Collectors.toSet());
        return transactionDao.getAll().stream().filter(tx -> filterTx(accounts, tx)).toList();
    }

    @Override
    public QueryService clone() throws UnsupportedOperationException {
        throw new UnsupportedOperationException();
    }
}
