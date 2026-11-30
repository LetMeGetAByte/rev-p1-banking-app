package com.lmgbgpatr.service;

import com.lmgbgpatr.dao.TransactionDAO;
import com.lmgbgpatr.dto.TransactionType;
import com.lmgbgpatr.dto.UserLevel;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.User;
import com.lmgbgpatr.model.Transaction;
import com.lmgbgpatr.model.Log;
import com.lmgbgpatr.model.Note;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.HashSet;

import javax.sql.DataSource;
import java.util.List;
import java.util.ArrayList;

import com.lmgbgpatr.dao.AccountDAO;
import com.lmgbgpatr.dao.TransactionDAO;
import com.lmgbgpatr.dao.UserDAO;
import com.lmgbgpatr.dao.LogDAO;
import com.lmgbgpatr.dao.NoteDAO;

public class QueryService {
    private static final TransactionDAO transactionDao = new TransactionDAO();
    private static final AccountDAO accountDao = new AccountDAO();
    private static final UserDAO userDao = new UserDAO();
    private static final LogDAO logDao = new LogDAO();
    private static final NoteDAO noteDao = new NoteDAO();

    private static final SessionContext state = SessionContext.instance();
    private static HashSet<Integer> relevantAccounts = new HashSet<Integer>();
    private static HashSet<Integer> relevantUsers = new HashSet<Integer>();



    private boolean isEmployee() {
        return state.level().equals(UserLevel.EMPLOYEE);
    } 

    public User getUser() {
        int id = state.id();
        return userDao.getByID(id);
    }

    public List<User> getUsers() {
        List<User> users = new ArrayList<User>();
        if (isEmployee()) {
            users = userDao.getAll();
        } else {
            users.add(userDao.getByID(state.id()));
        }
        relevantUsers.addAll(users.stream().map(user -> user.id()).toList());
        return users;
    } 

    private static boolean filterAccounts(Account account) {
        return relevantUsers.contains(account.custID());
    }

    public List<Account> getAccounts() {
        return accountDao.getAll().stream().filter(QueryService::filterAccounts).toList();

    }

    public List<Transaction> getTransactions() {
        List<Account> myAccs = new ArrayList<Account>();
        
        int id = state.id();
        return transactionDao.getAll().stream().filter();
    }

}
