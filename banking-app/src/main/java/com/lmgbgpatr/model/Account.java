package com.lmgbgpatr.model;

import java.math.BigDecimal;

import com.lmgbgpatr.dto.AccountStanding;
import com.lmgbgpatr.dto.AccountType;

public record Account(int id, int custID, long accNo, AccountType type, AccountStanding standing, BigDecimal balance) {}
