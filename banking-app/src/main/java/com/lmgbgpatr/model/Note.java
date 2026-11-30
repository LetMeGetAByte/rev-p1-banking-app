package com.lmgbgpatr.model;

public record Note(int id, int accountID, int employeeID, String text, String[] tags) {}