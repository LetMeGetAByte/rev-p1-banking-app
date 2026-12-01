package com.lmgbgpatr.service;

import com.lmgbgpatr.dao.AccountDAO;
import com.lmgbgpatr.dto.AccountType;
import com.lmgbgpatr.model.Account;

public class AccountService {

    public static final AccountDAO dao = new AccountDAO();
    public static final SessionContext state = SessionContext.instance();
    private static final AccountService INSTANCE = new AccountService();

    private AccountService() {}

    public static AccountService instance() {
        return INSTANCE;
    }

    public boolean openAccount(int id, AccountType type) {
        return dao.insert(
            new Account(
                -1,
                state.id(),
                type,
                false,
                null
            )
        );
    }

    public boolean closeAccount(int id) {
        Account account = dao.getByID(id);

        // ideally gNCAI should have error handling for -1
        account = new Account(
            dao.getNextClosedAccountID(),
            -1,
            account.type(),
            account.isFrozen(),
            account.balance()
        );

        return dao.updateAccountByID(id, account);
    }
}
