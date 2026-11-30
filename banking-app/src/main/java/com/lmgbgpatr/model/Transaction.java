package com.lmgbgpatr.model;

import java.time.OffsetDateTime;

import com.lmgbgpatr.dto.TransactionType;

public record Transaction(int id, int orgID, int destID, double amount, TransactionType type, OffsetDateTime timestamp) {}