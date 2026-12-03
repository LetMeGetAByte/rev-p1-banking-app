package com.lmgbgpatr.service;

import java.math.BigDecimal;
import java.math.MathContext;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.lmgbgpatr.dao.AccountDAO;
import com.lmgbgpatr.dto.AccountStanding;
import com.lmgbgpatr.dto.AccountType;
import com.lmgbgpatr.dto.ServiceResult;
import com.lmgbgpatr.model.Account;

public class AccountService {

    public static final Logger logger = LoggerFactory.getLogger(AccountService.class);
    private static final AccountService INSTANCE = new AccountService();

    private final AccountDAO dao;
    private final SessionContext state;

    private AccountService() {
        this(new AccountDAO(), SessionContext.instance());
    }

    // package-private for tests
    AccountService(AccountDAO dao, SessionContext state) {
        this.dao = dao;
        this.state = state;
    }

    public static AccountService instance() {
        return INSTANCE;
    }

    public static boolean isValidAccNo(long no) {
        logger.info("Validating account no.: {}", no);
        long base = no / 10;
        int total = 0;
	    boolean is_second = true;

        int digit;
        while (base > 0) {
            digit = (int) (base % 10);
            if (is_second) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }

            total += digit;
            is_second = !is_second;
            base /= 10;
        }

        long luhn = (10 - (total % 10)) % 10;
        logger.info("Calculated luhn: {}", luhn);

        return (no % 10) == luhn;
    }

    public ServiceResult openAccount(AccountType type) {
        logger.info("Opening account of type: {}", type);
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
        logger.info("Closing account with id: {}", id);
        Account account = dao.getByID(id);

        if (account.custID() != state.id()) {
            return new ServiceResult("Account", "Unauthorized closure attempted.", false);
        }

        if (account.balance().compareTo(new BigDecimal(0.009)) > 0) {
            return new ServiceResult(
                "Account",
                "Cannot close funded account. Please withdraw your funds first.",
                false
            );
        }

        // 0 is the magic number for the db's internal employee account
        boolean status = dao.updateAccount(account.withCustID(0));

        if (status) {
            Account closedAcc = new Account(account.id(), account.custID(), account.accNo(), account.type(), AccountStanding.CLOSED, account.balance());
            dao.updateAccount(closedAcc);
            return new ServiceResult("Account", "Account was successfully closed.", true);
        } else {
            return new ServiceResult(
                "Account",
                "An error occurred while closing your account. Please try again later.",
                false
            );
        }
    }

    public ServiceResult freezeAccount(int id) {
        return setStanding(id, AccountStanding.FROZEN);
    }

    public ServiceResult unfreezeAccount(int id) {
        return setStanding(id, AccountStanding.GOOD);
    }

    private ServiceResult setStanding(int id, AccountStanding target) {
        logger.info("Setting standing for account {} to {}", id, target);
        if (!state.isEmployee()) {
            return new ServiceResult("Account", "Unauthorized action attempted.", false);
        }

        Account account = dao.getByID(id);
        if (account == null) {
            return new ServiceResult("Account", "Could not find the associated account.", false);
        }

        if (account.standing() == AccountStanding.CLOSED) {
            return new ServiceResult("Account", "Cannot change standing of a closed account.", false);
        }

        if (account.standing() == target) {
            String msg = target == AccountStanding.FROZEN
                    ? "Account is already frozen."
                    : "Account is already active.";
            return new ServiceResult("Account", msg, false);
        }

        boolean status = dao.updateAccount(account.withStanding(target));
        if (status) {
            String msg = target == AccountStanding.FROZEN
                    ? "Account has been frozen."
                    : "Account has been unfrozen.";
            return new ServiceResult("Account", msg, true);
        }

        return new ServiceResult(
            "Account",
            "An error occurred while updating the account standing. Please try again later.",
            false
        );
    }
}
