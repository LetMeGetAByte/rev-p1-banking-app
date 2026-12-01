package com.lmgbgpatr.model;

import java.math.BigDecimal;

import com.lmgbgpatr.dto.AccountStanding;
import com.lmgbgpatr.dto.AccountType;

public record Account(int id, int custID, long accNo, AccountType type, AccountStanding standing, BigDecimal balance) {

    public Account withCustID(int custID) {
        return new Account(this.id, custID, this.accNo, this.type, this.standing, this.balance);
    }

    public Account withStanding(AccountStanding standing) {
        return new Account(this.id, this.custID, this.accNo, this.type, standing, this.balance);
    }

    public Account withBalance(BigDecimal balance) {
        return new Account(this.id, this.custID, this.accNo, this.type, this.standing, balance);
    }
}
