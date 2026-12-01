package com.lmgbgpatr.service;

import com.lmgbgpatr.dao.AccountDAO;
import com.lmgbgpatr.dto.AccountType;
import com.lmgbgpatr.dto.ServiceResult;
import com.lmgbgpatr.model.Account;

public class AccountService {

    public static final AccountDAO dao = new AccountDAO();
    public static final SessionContext state = SessionContext.instance();
    private static final AccountService INSTANCE = new AccountService();

    private AccountService() {}

    public static AccountService instance() {
        return INSTANCE;
    }

    public ServiceResult openAccount(AccountType type) {
        boolean status =
            dao.insert(
                new Account(
                    -1,
                    state.id(),
                    -1,
                    type,
                    null,
                    null
                )
            );
        
        if (status) {
            return new ServiceResult("Account", "Account successfully created.", true);
        } else {
            return new ServiceResult(
                "Account",
                "An error occurred while creating your account. Please try again later.",
                false
            );
        }
    }

    public ServiceResult closeAccount(int id) {
        Account account = dao.getByID(id);

        if (account.custID() != state.id()) {
            return new ServiceResult("Account", "Unauthorized closure.", false);
        }

        // 0 is the magic number for the db's internal employee account
        boolean status = dao.updateAccount(account.withCustID(0));

        if (status) {
            return new ServiceResult("Account", "Account was successfully closed.", true);
        } else {
            return new ServiceResult(
                "Account",
                "An error occurred while closing your account. Please try again later.",
                false
            );
        }
    }
}
