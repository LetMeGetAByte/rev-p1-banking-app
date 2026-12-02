package com.lmgbgpatr.service;

import java.time.OffsetDateTime;

import com.lmgbgpatr.dao.AccountDAO;
import com.lmgbgpatr.dao.NoteDAO;
import com.lmgbgpatr.dto.ServiceResult;
import com.lmgbgpatr.model.Note;

public class NoteService {
    private final AccountDAO accountDao;
    private final NoteDAO noteDao;

    NoteService(AccountDAO accountDao, NoteDAO noteDao) {
        this.accountDao = accountDao;
        this.noteDao = noteDao;
    }

    private static final class Holder {
        static final NoteService INSTANCE = new NoteService(new AccountDAO(), new NoteDAO());
    }

    public static NoteService instance() {
        return Holder.INSTANCE;
    }

    public ServiceResult addNote(int accountID, int employeeID, String text, String[] tags, OffsetDateTime timestamp, int transactionID) {
        Note myNote = new Note(1, accountID, employeeID, text, tags, timestamp, transactionID);
        boolean txStatus = noteDao.insert(myNote);

        if (txStatus) {
            return new ServiceResult("Account Notes", "Account note created.", true);
        } else {
            return new ServiceResult("Account Notes", "Account Note failed to be created.", false);
        }
    }
}
