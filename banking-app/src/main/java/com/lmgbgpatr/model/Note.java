package com.lmgbgpatr.model;

import java.time.OffsetDateTime;

public record Note(int id, int accountID, int employeeID, String text, String[] tags, OffsetDateTime timestamp, int transactionID) {}