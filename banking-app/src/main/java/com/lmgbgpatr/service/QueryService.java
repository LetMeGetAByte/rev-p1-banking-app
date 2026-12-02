package com.lmgbgpatr.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.lmgbgpatr.dao.AccountDAO;
import com.lmgbgpatr.dao.LogDAO;
import com.lmgbgpatr.dao.NoteDAO;
import com.lmgbgpatr.dao.TransactionDAO;
import com.lmgbgpatr.dao.UserDAO;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.Transaction;
import com.lmgbgpatr.model.User;

public class QueryService {

    private static final Logger logger = LoggerFactory.getLogger(QueryService.class);

    private static final UserDAO userDao = new UserDAO();
    private static final AccountDAO accountDao = new AccountDAO();
    private static final TransactionDAO transactionDao = new TransactionDAO();
    private static final LogDAO logDao = new LogDAO();
    private static final NoteDAO noteDao = new NoteDAO();

    private static final SessionContext state = SessionContext.instance();
    private static final QueryService INSTANCE = new QueryService();

    private QueryService() {}

    private static Transaction censorTransaction(Transaction tx, long accNO) {
        logger.info("Censoring tx {} for accNo: {}", tx, accNO);
        if (tx.orgNO() == accNO) {
            return tx.withDestNO(tx.destNO() % 10000);
        }
        return tx.withOrgNO(tx.orgNO() % 10000);
    }

    public static QueryService instance() {
        return INSTANCE;
    }

    public List<User> getUsers() {
        logger.info("Getting users: isEmployee <-- {}", state.isEmployee());
        if (state.isEmployee()) {
            return userDao.getAll();
        }
        return List.of(userDao.getByID(state.id()));
    }
    
    public List<Account> getAccounts() {
        logger.info("Getting accounts: isEmployee <-- {}", state.isEmployee());
        if (state.isEmployee()) {
            return accountDao.getAll();
        }
        int custId = state.id();
        return accountDao.getByCustID(custId);
    }
    
    public List<Transaction> getTransactions() {
        logger.info("Using global account filter");
        if (state.isEmployee()) {
            return transactionDao.getAll();
        }
        return getTransactions(getAccounts());
    }
    
    public List<Transaction> getTransactions(List<Account> accounts) {
        logger.info("Account filter set: {}", accounts);
        logger.info("Getting transactions: isEmployee <-- {}", state.isEmployee());
        if (state.isEmployee()) {
            return transactionDao.getAll();
        }

        return transactionDao.getByAccountNOs(
            accounts.stream()
                    .map(Account::accNo)
                    .toArray(Long[]::new)
        ).stream().map(tx -> censorTransaction(tx, accounts.getFirst().accNo())).toList();
    }
}
