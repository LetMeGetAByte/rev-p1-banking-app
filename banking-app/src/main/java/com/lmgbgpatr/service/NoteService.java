package com.lmgbgpatr.service;

import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.lmgbgpatr.dao.AccountDAO;
import com.lmgbgpatr.dao.NoteDAO;
import com.lmgbgpatr.dao.TagDAO;
import com.lmgbgpatr.dto.ServiceResult;
import com.lmgbgpatr.model.Note;
import com.lmgbgpatr.model.Tag;

public class NoteService {

    public static final List<String> SUGGESTED_TAGS = List.of(
        "general",
        "suspicious-activity",
        "customer-request",
        "wire-transfer",
        "identity-verified",
        "fraud-review",
        "account-frozen",
        "account-unfrozen",
        "large-deposit",
        "large-withdrawal",
        "customer-contact",
        "address-change",
        "complaint",
        "follow-up-required",
        "resolved"
    );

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

    public static String normalizeTag(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim()
            .toLowerCase(Locale.ROOT)
            .replaceAll("[\\s_]+", "-")
            .replaceAll("[^a-z0-9-]", "")
            .replaceAll("-{2,}", "-")
            .replaceAll("^-+|-+$", "");
    }

    public static String[] normalizeTags(String... rawTags) {
        if (rawTags == null) {
            return new String[0];
        }
        Set<String> normalized = new LinkedHashSet<>();
        for (String raw : rawTags) {
            String clean = normalizeTag(raw);
            if (!clean.isEmpty()) {
                normalized.add(clean);
            }
        }
        return normalized.toArray(String[]::new);
    }

    public static String[] parseTagInput(String csv) {
        if (csv == null || csv.isBlank()) {
            return new String[0];
        }
        return normalizeTags(csv.split(","));
    }

    public ServiceResult addNote(int accountID, int employeeID, String text, String[] tags, OffsetDateTime timestamp, int transactionID) {
        if (text == null || text.isBlank()) {
            return new ServiceResult("Account Notes", "Note text cannot be blank.", false);
        }

        String[] normalizedTags = normalizeTags(tags);
        if (normalizedTags.length == 0) {
            return new ServiceResult("Account Notes", "At least one valid tag is required.", false);
        }

        OffsetDateTime ts = timestamp != null ? timestamp : OffsetDateTime.now();
        Note myNote = new Note(1, accountID, employeeID, text.trim(), normalizedTags, ts, transactionID);
        boolean txStatus = noteDao.insert(myNote);
        if (txStatus) {
            for (String s : normalizedTags) {
                Tag myTag = new Tag(0, s);
                tagDao.insert(myTag);
            }
            return new ServiceResult("Account Notes", "Account note created.", true);
        } else {
            return new ServiceResult("Account Notes", "Account Note failed to be created.", false);
        }
    }

    public List<Tag> findLikeTag(String tag) {
        List<Tag> result = tagDao.getByPart(tag);
        return result != null ? result : List.of();
    }

    public List<Tag> getAllTags() {
        List<Tag> result = tagDao.getAll();
        return result != null ? result : List.of();
    }
}
