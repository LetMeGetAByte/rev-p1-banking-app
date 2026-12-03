package com.lmgbgpatr.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.lmgbgpatr.dto.TransactionType;

public record Transaction(
    int id,
    long orgNO,
    long destNO,
    BigDecimal amount,
    BigDecimal oBal,
    BigDecimal dBal,
    TransactionType type,
    Integer empID,
    OffsetDateTime timestamp
) {

    public Transaction withOrgNO(long orgNO) {
        return new Transaction(this.id, orgNO, this.destNO, this.amount, this.oBal, this.dBal, this.type, this.empID, this.timestamp);
    }

    public Transaction withDestNO(long destNO) {
        return new Transaction(this.id, this.orgNO, destNO, this.amount, this.oBal, this.dBal, this.type, this.empID, this.timestamp);
    }
}