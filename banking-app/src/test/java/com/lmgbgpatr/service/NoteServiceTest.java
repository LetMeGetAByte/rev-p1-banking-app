package com.lmgbgpatr.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.OffsetDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.lmgbgpatr.dao.NoteDAO;
import com.lmgbgpatr.dao.TagDAO;
import com.lmgbgpatr.dto.ServiceResult;
import com.lmgbgpatr.model.Note;
import com.lmgbgpatr.model.Tag;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class NoteServiceTest {

    @Mock NoteDAO noteDao;
    @Mock TagDAO tagDao;

    NoteService service;

    @BeforeEach
    void setUp() {
        service = ServiceTestHelper.createWithMocks(NoteService.class, java.util.Map.of(
            "noteDao", noteDao,
            "tagDao", tagDao
        ));
    }

    @Nested
    @DisplayName("tag normalization")
    class TagNormalization {

        @Test
        void trimsLowercasesAndHyphenatesTag() {
            assertEquals("customer-request", NoteService.normalizeTag("  Customer Request  "));
            assertEquals("suspicious-activity", NoteService.normalizeTag("Suspicious_Activity!"));
            assertEquals("wire-transfer", NoteService.normalizeTag("--Wire---Transfer--"));
        }

        @Test
        void blankOrNullTagNormalizesToEmpty() {
            assertEquals("", NoteService.normalizeTag(null));
            assertEquals("", NoteService.normalizeTag("   "));
            assertEquals("", NoteService.normalizeTag("!!!"));
        }

        @Test
        void deduplicatesAndDropsBlankTagsPreservingOrder() {
            String[] tags = NoteService.normalizeTags(
                " Customer Request ",
                "customer_request",
                "   ",
                "Wire Transfer",
                "WIRE-TRANSFER"
            );

            assertArrayEquals(new String[]{"customer-request", "wire-transfer"}, tags);
        }

        @Test
        void parseTagInputSplitsCsvAndNormalizes() {
            String[] tags = NoteService.parseTagInput(" Fraud Review , , wire_transfer, fraud-review ");

            assertArrayEquals(new String[]{"fraud-review", "wire-transfer"}, tags);
        }
    }

    @Nested
    @DisplayName("addNote")
    class AddNote {

        @Test
        void rejectsBlankNoteTextWithoutTouchingDaos() {
            ServiceResult result = service.addNote(10, 2, "   ", new String[]{"general"}, OffsetDateTime.now(), -1);

            assertFalse(result.status());
            verifyNoInteractions(noteDao, tagDao);
        }

        @Test
        void rejectsEmptyOrBlankTagsWithoutTouchingDaos() {
            ServiceResult result = service.addNote(10, 2, "Valid note", new String[]{"   ", "!!!"}, OffsetDateTime.now(), -1);

            assertFalse(result.status());
            verifyNoInteractions(noteDao, tagDao);
        }

        @Test
        void normalizesTagsAndInsertsNoteAndDistinctTags() {
            when(noteDao.insert(any(Note.class))).thenReturn(true);
            when(tagDao.insert(any(Tag.class))).thenReturn(true);
            OffsetDateTime ts = OffsetDateTime.now();

            ServiceResult result = service.addNote(
                10, 2, "  Reviewed transfer  ",
                new String[]{" Wire Transfer ", "customer_request", "wire-transfer"},
                ts, 42
            );

            assertTrue(result.status());

            ArgumentCaptor<Note> noteCaptor = ArgumentCaptor.forClass(Note.class);
            verify(noteDao).insert(noteCaptor.capture());
            Note saved = noteCaptor.getValue();
            assertEquals(10, saved.accountID());
            assertEquals(2, saved.employeeID());
            assertEquals("Reviewed transfer", saved.text());
            assertArrayEquals(new String[]{"wire-transfer", "customer-request"}, saved.tags());
            assertEquals(ts, saved.timestamp());
            assertEquals(42, saved.transactionID());

            verify(tagDao, times(2)).insert(any(Tag.class));
        }

        @Test
        void noteDaoFailureReturnsFailureAndSkipsTagInserts() {
            when(noteDao.insert(any(Note.class))).thenReturn(false);

            ServiceResult result = service.addNote(10, 2, "Test", new String[]{"general"}, OffsetDateTime.now(), -1);

            assertFalse(result.status());
            verify(tagDao, never()).insert(any());
        }
    }

    @Nested
    @DisplayName("tag lookup")
    class TagLookup {

        @Test
        void findLikeTagReturnsEmptyListWhenDaoReturnsNull() {
            when(tagDao.getByPart("wire")).thenReturn(null);

            assertTrue(service.findLikeTag("wire").isEmpty());
        }

        @Test
        void getAllTagsReturnsTagsFromDao() {
            List<Tag> tags = List.of(new Tag(1, "general"), new Tag(2, "fraud-review"));
            when(tagDao.getAll()).thenReturn(tags);

            assertEquals(tags, service.getAllTags());
        }
    }
}
