package com.lmgbgpatr.service;

import java.time.OffsetDateTime;
import java.util.List;

import com.lmgbgpatr.dao.AccountDAO;
import com.lmgbgpatr.dao.NoteDAO;
import com.lmgbgpatr.dao.TagDAO;
import com.lmgbgpatr.dto.ServiceResult;
import com.lmgbgpatr.model.Note;
import com.lmgbgpatr.model.Tag;

public class NoteService {
    private final AccountDAO accountDao;
    private final NoteDAO noteDao;
    private final TagDAO tagDao;

    NoteService(AccountDAO accountDao, NoteDAO noteDao, TagDAO tagDao) {
        this.accountDao = accountDao;
        this.noteDao = noteDao;
        this.tagDao = tagDao;
    }

    private static final class Holder {
        static final NoteService INSTANCE = new NoteService(new AccountDAO(), new NoteDAO(), new TagDAO());
    }

    public static NoteService instance() {
        return Holder.INSTANCE;
    }

    public ServiceResult addNote(int accountID, int employeeID, String text, String[] tags, OffsetDateTime timestamp, int transactionID) {
        Note myNote = new Note(1, accountID, employeeID, text, tags, timestamp, transactionID);
        boolean txStatus = noteDao.insert(myNote);
        for (String s : tags) {
            Tag myTag = new Tag(0,s);
            tagDao.insert(myTag);
        }

        if (txStatus) {
            return new ServiceResult("Account Notes", "Account note created.", true);
        } else {
            return new ServiceResult("Account Notes", "Account Note failed to be created.", false);
        }
    }

    public List<Tag> findLikeTag(String tag) {
        List<Tag> txStatus = tagDao.getByPart(tag);
        return txStatus;
        
    }
}
