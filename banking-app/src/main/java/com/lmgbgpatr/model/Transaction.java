package com.lmgbgpatr.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.lmgbgpatr.dto.TransactionType;

public record Transaction(int id, int orgID, int destID, BigDecimal amount, TransactionType type, OffsetDateTime timestamp) {}