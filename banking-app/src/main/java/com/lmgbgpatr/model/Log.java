package com.lmgbgpatr.model;

import java.time.OffsetDateTime;

public record Log(int id, int employeeId, String actionType, int affectedId, OffsetDateTime timestamp, String details) {}