package com.lmgbgpatr.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.lmgbgpatr.dto.TransactionType;

public record Transaction(int id, long orgNO, long destNO, BigDecimal amount, TransactionType type, OffsetDateTime timestamp) {}