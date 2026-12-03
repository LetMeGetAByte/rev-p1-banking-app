package com.lmgbgpatr.ui.states;

import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.Log;
import com.lmgbgpatr.model.Note;
import com.lmgbgpatr.model.Transaction;
import com.lmgbgpatr.model.User;
import com.lmgbgpatr.service.NoteService;
import com.lmgbgpatr.service.QueryService;

public class QueryCache {

    private static final QueryService queryService = QueryService.instance();
    private static final QueryCache INSTANCE = new QueryCache();

    private boolean usersStale = true;
    private boolean accountsStale = true;
    private boolean txsStale = true;
    private boolean notesStale = true;
    private boolean logsStale = true;
    private long version = 0;

    private List<User> users = List.of();
    private List<Account> accounts = List.of();
    private List<Transaction> txs = List.of();
    private List<Note> notes = List.of();
    private List<Log> logs = List.of();

    private QueryCache() {}

    public static QueryCache instance() {
        return INSTANCE;
    }

    public List<User> getUsers() {
        if (usersStale) {
            users = queryService.getUsers();
            usersStale = false;
        }
        return users;
    }

    public List<Account> getAccounts() {
        if (accountsStale) {
            accounts = queryService.getAccounts();
            accountsStale = false;
        }
        return accounts;
    }

    public List<Transaction> getTransactions() {
        return getTransactions(getAccounts().toArray(Account[]::new));
    }

    public List<Transaction> getTransactions(Account... accounts) {
        if (txsStale) {
            txs = queryService.getTransactions(Arrays.asList(accounts));
            txsStale = false;
        }
        return txs;
    }

    public List<Note> getNotes() {
        if (notesStale) {
            notes = queryService.getNotes();
            notesStale = false;
        }
        return notes;
    }

    public List<Log> getLogs() {
        if (logsStale) {
            logs = queryService.getLogs();
            logsStale = false;
        }
        return logs;
    }

    /**
     * Returns account IDs with an open suspicious-activity flag
     * (has a {@code suspicious-activity} note with no newer {@code resolved} note).
     */
    public Set<Integer> getFlaggedAccountIDs() {
        Map<Integer, OffsetDateTime> latestSuspicious = new HashMap<>();
        Map<Integer, OffsetDateTime> latestResolved = new HashMap<>();

        for (Note note : getNotes()) {
            if (note == null || note.tags() == null) {
                continue;
            }
            OffsetDateTime ts = note.timestamp() != null ? note.timestamp() : OffsetDateTime.MIN;
            for (String rawTag : note.tags()) {
                String tag = NoteService.normalizeTag(rawTag);
                if ("suspicious-activity".equals(tag)) {
                    latestSuspicious.merge(note.accountID(), ts, (a, b) -> a.isAfter(b) ? a : b);
                } else if ("resolved".equals(tag)) {
                    latestResolved.merge(note.accountID(), ts, (a, b) -> a.isAfter(b) ? a : b);
                }
            }
        }

        Set<Integer> flagged = new HashSet<>();
        for (Map.Entry<Integer, OffsetDateTime> entry : latestSuspicious.entrySet()) {
            OffsetDateTime resolvedTs = latestResolved.get(entry.getKey());
            if (resolvedTs == null || entry.getValue().isAfter(resolvedTs)) {
                flagged.add(entry.getKey());
            }
        }
        return flagged;
    }

    public boolean isAccountFlagged(int accountID) {
        return getFlaggedAccountIDs().contains(accountID);
    }

    public Set<String> getExistingTags() {
        Set<String> tags = new LinkedHashSet<>();
        for (Note note : getNotes()) {
            if (note == null || note.tags() == null) {
                continue;
            }
            for (String rawTag : note.tags()) {
                String normalized = NoteService.normalizeTag(rawTag);
                if (!normalized.isEmpty()) {
                    tags.add(normalized);
                }
            }
        }
        return tags;
    }

    public boolean isStale() {
        return usersStale || accountsStale || txsStale || notesStale || logsStale;
    }

    public long version() {
        return version;
    }

    public void markStale() {
        usersStale = true;
        accountsStale = true;
        txsStale = true;
        notesStale = true;
        logsStale = true;
        version++;
    }

    public void markTransactionsStale() {
        accountsStale = true;
        txsStale = true;
        version++;
    }

    public void markAccountsStale() {
        accountsStale = true;
        version++;
    }

    public void markUsersStale() {
        usersStale = true;
        version++;
    }

    public void markNotesStale() {
        notesStale = true;
        version++;
    }

    public void markLogsStale() {
        logsStale = true;
        version++;
    }

    @Override
    public QueryCache clone() throws UnsupportedOperationException {
        throw new UnsupportedOperationException();
    }
}