package com.lmgbgpatr.ui.states;

import java.util.Arrays;
import java.util.List;

import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.Transaction;
import com.lmgbgpatr.model.User;
import com.lmgbgpatr.service.QueryService;

public class QueryCache {

    private static final QueryService queryService = QueryService.instance();
    private static final QueryCache INSTANCE = new QueryCache();

    private boolean usersStale = true;
    private boolean accountsStale = true;
    private boolean txsStale = true;
    private long version = 0;

    private List<User> users = List.of();
    private List<Account> accounts = List.of();
    private List<Transaction> txs = List.of();

    private QueryCache() {}

    public static QueryCache instance() {
        return INSTANCE;
    }

    public List<User> getUsers() {
        if (usersStale) {
            users = queryService.getUsers();
            usersStale = false;
        }
        return users;
    }

    public List<Account> getAccounts() {
        if (accountsStale) {
            accounts = queryService.getAccounts();
            accountsStale = false;
        }
        return accounts;
    }

    public List<Transaction> getTransactions() {
        return getTransactions(getAccounts().toArray(Account[]::new));
    }

    public List<Transaction> getTransactions(Account... accounts) {
        if (txsStale) {
            txs = queryService.getTransactions(Arrays.asList(accounts));
            txsStale = false;
        }
        return txs;
    }

    public boolean isStale() {
        return usersStale || accountsStale || txsStale;
    }

    public long version() {
        return version;
    }

    public void markStale() {
        usersStale = true;
        accountsStale = true;
        txsStale = true;
        version++;
    }

    public void markTransactionsStale() {
        accountsStale = true;
        txsStale = true;
        version++;
    }

    public void markAccountsStale() {
        accountsStale = true;
        version++;
    }

    public void markUsersStale() {
        usersStale = true;
        version++;
    }

    @Override
    public QueryCache clone() throws UnsupportedOperationException {
        throw new UnsupportedOperationException();
    }
}