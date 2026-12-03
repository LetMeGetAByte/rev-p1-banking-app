package com.lmgbgpatr.ui.views;

import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.dialog;
import static dev.tamboui.toolkit.Toolkit.text;
import static dev.tamboui.toolkit.Toolkit.textInput;

import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

import com.lmgbgpatr.dto.ServiceResult;
import com.lmgbgpatr.service.NoteService;
import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.NotifyState;
import com.lmgbgpatr.ui.states.ViewState;

import dev.tamboui.style.Color;
import dev.tamboui.text.CharWidth;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.widgets.input.TextInputState;

/**
 * Reusable modal prompt for creating account notes, flagging suspicious activity,
 * recording freeze/unfreeze reasons, and retrying failed MongoDB note writes.
 */
public class NoteView extends Renderable {

    public enum Mode {
        ADD_NOTE,
        FLAG_SUSPICIOUS,
        FREEZE,
        UNFREEZE,
        RETRY_NOTE
    }

    private static final String NOTE_INPUT_ID = "note-text-input";
    private static final String TAGS_INPUT_ID = "note-tags-input";
    private static final String TX_INPUT_ID = "note-tx-input";
    private static final String BOTTOM_TEXT = "[tab] next / [enter] submit / [esc] cancel";

    private static final int MIN_WIDTH = Math.max(56, (int) (CharWidth.of(BOTTOM_TEXT) * 1.25));

    private static final TextInputState noteState = new TextInputState();
    private static final TextInputState tagsState = new TextInputState();
    private static final TextInputState txIdState = new TextInputState();

    private static Mode mode = Mode.ADD_NOTE;
    private static int targetAccountID = -1;
    private static String customTitle = "Add Account Note";
    private static String requiredTag = null;
    private static String retryActionType = "CREATE_NOTE";

    public static void openAddNote(int accountID) {
        reset(Mode.ADD_NOTE, accountID, "Add Account Note", "", "general", "", null, "CREATE_NOTE");
        ctx.pushView(ViewState.Note);
    }

    public static void openFlagSuspicious(int accountID, Integer txID) {
        String txText = (txID != null && txID > 0) ? String.valueOf(txID) : "";
        reset(Mode.FLAG_SUSPICIOUS, accountID, "Flag Suspicious Activity", "", "suspicious-activity", txText, "suspicious-activity", "CREATE_NOTE");
        ctx.pushView(ViewState.Note);
    }

    public static void openFreezeAccount(int accountID) {
        reset(Mode.FREEZE, accountID, "Freeze Account", "", "account-frozen", "", "account-frozen", "FREEZE_ACCOUNT");
        ctx.pushView(ViewState.Note);
    }

    public static void openUnfreezeAccount(int accountID) {
        boolean flagged = ctx.cache().isAccountFlagged(accountID);
        String defaultTags = flagged ? "account-unfrozen, resolved" : "account-unfrozen";
        reset(Mode.UNFREEZE, accountID, "Unfreeze Account", "", defaultTags, "", "account-unfrozen", "UNFREEZE_ACCOUNT");
        ctx.pushView(ViewState.Note);
    }

    public static void openRetryNote(int accountID, String prefillText, String prefillTags, int txID, String title, String actionType) {
        String txText = txID > 0 ? String.valueOf(txID) : "";
        reset(Mode.RETRY_NOTE, accountID, title != null ? title : "Retry Saving Note", prefillText, prefillTags, txText, null, actionType);
        ctx.pushView(ViewState.Note);
    }

    private static void reset(
        Mode newMode,
        int accountID,
        String title,
        String prefillText,
        String prefillTags,
        String prefillTx,
        String enforcedTag,
        String actionType
    ) {
        mode = newMode;
        targetAccountID = accountID;
        customTitle = title;
        requiredTag = enforcedTag;
        retryActionType = actionType != null ? actionType : "CREATE_NOTE";
        noteState.setText(prefillText != null ? prefillText : "");
        tagsState.setText(prefillTags != null ? prefillTags : "");
        txIdState.setText(prefillTx != null ? prefillTx : "");
    }

    private static void clearAndClose() {
        noteState.clear();
        tagsState.clear();
        txIdState.clear();
        ctx.popView();
    }

    private static String[] collectNormalizedTags() {
        Set<String> merged = new LinkedHashSet<>();
        if (requiredTag != null && !requiredTag.isBlank()) {
            merged.add(NoteService.normalizeTag(requiredTag));
        }
        for (String tag : NoteService.parseTagInput(tagsState.text())) {
            merged.add(tag);
        }
        return merged.toArray(String[]::new);
    }

    private static String buildTagHint() {
        Set<String> all = new LinkedHashSet<>();
        all.addAll(ctx.cache().getExistingTags());
        all.addAll(NoteService.SUGGESTED_TAGS);

        String raw = tagsState.text();
        String currentToken = "";
        if (raw != null && !raw.isBlank()) {
            int lastComma = raw.lastIndexOf(',');
            currentToken = NoteService.normalizeTag(lastComma >= 0 ? raw.substring(lastComma + 1) : raw);
        }

        final String prefix = currentToken;
        String matches = all.stream()
            .filter(t -> prefix.isEmpty() || t.contains(prefix))
            .limit(6)
            .collect(Collectors.joining(", "));

        if (matches.isEmpty()) {
            return "Tags (lowercase-hyphenated, comma-separated)";
        }
        return "Suggested/in-use: " + matches;
    }

    private static void submit() {
        if (!ctx.authService().isEmployee()) {
            ctx.postNotify(new NotifyState("Unauthorized", "Employee access required.", true));
            clearAndClose();
            return;
        }

        String textVal = noteState.text() != null ? noteState.text().trim() : "";
        if (textVal.isEmpty()) {
            String msg = switch (mode) {
                case FREEZE -> "A note explaining why the account is being frozen is required.";
                case UNFREEZE -> "A note explaining the review outcome is required to unfreeze.";
                default -> "Note text cannot be blank.";
            };
            ctx.postNotify(new NotifyState("Note", msg, true));
            return;
        }

        String[] tags = collectNormalizedTags();
        if (tags.length == 0) {
            ctx.postNotify(new NotifyState("Tags", "At least one valid tag is required.", true));
            return;
        }

        int txID = -1;
        String txRaw = txIdState.text() != null ? txIdState.text().trim() : "";
        if (!txRaw.isEmpty()) {
            try {
                txID = Integer.parseInt(txRaw);
                if (txID < 0) {
                    ctx.postNotify(new NotifyState("Transaction ID", "Transaction ID must be positive.", true));
                    return;
                }
            } catch (NumberFormatException e) {
                ctx.postNotify(new NotifyState("Transaction ID", "Transaction ID must be a valid integer.", true));
                return;
            }
        }

        int employeeID = ctx.authService().getUserID();
        OffsetDateTime now = OffsetDateTime.now();

        // PostgreSQL-first for freeze / unfreeze (US-24, US-25, US-46)
        if (mode == Mode.FREEZE || mode == Mode.UNFREEZE) {
            ServiceResult pgResult = mode == Mode.FREEZE
                ? ctx.accountService().freezeAccount(targetAccountID)
                : ctx.accountService().unfreezeAccount(targetAccountID);

            if (!pgResult.status()) {
                ctx.postNotify(new NotifyState(pgResult.subject(), pgResult.desc(), true));
                return;
            }

            ctx.cache().markAccountsStale();

            ServiceResult noteResult = ctx.noteService().addNote(targetAccountID, employeeID, textVal, tags, now, -1);
            String action = mode == Mode.FREEZE ? "FREEZE_ACCOUNT" : "UNFREEZE_ACCOUNT";
            ServiceResult logResult = ctx.logService().addLog(employeeID, action, targetAccountID, now, textVal);
            ctx.cache().markNotesStale();
            ctx.cache().markLogsStale();

            if (!noteResult.status()) {
                mode = Mode.RETRY_NOTE;
                customTitle = "Retry Saving Standing Note";
                retryActionType = action;
                ctx.postNotify(new NotifyState(
                    "Partial Failure",
                    pgResult.desc() + " However, saving the note failed. Please retry saving the note.",
                    true
                ));
                return;
            }

            String desc = logResult.status()
                ? pgResult.desc() + " Note recorded."
                : pgResult.desc() + " Note recorded (activity log write failed).";
            clearAndClose();
            ctx.postNotify(new NotifyState(pgResult.subject(), desc, false));
            return;
        }

        // Standard note, suspicious-activity flag, or retry-note
        ServiceResult noteResult = ctx.noteService().addNote(targetAccountID, employeeID, textVal, tags, now, txID);
        if (!noteResult.status()) {
            ctx.postNotify(new NotifyState(noteResult.subject(), noteResult.desc(), true));
            return;
        }

        ServiceResult logResult = ctx.logService().addLog(
            employeeID,
            retryActionType,
            targetAccountID,
            now,
            "Tags: [" + String.join(", ", tags) + "] - " + textVal
        );
        ctx.cache().markNotesStale();
        ctx.cache().markLogsStale();

        String desc = logResult.status()
            ? noteResult.desc()
            : noteResult.desc() + " (Warning: activity log write failed.)";
        clearAndClose();
        ctx.postNotify(new NotifyState(noteResult.subject(), desc, false));
    }

    private static EventResult handleKey(KeyEvent event) {
        if (!ctx.peekView().equals(ViewState.Note)) return EventResult.UNHANDLED;

        if (event.isConfirm()) {
            submit();
        } else if (event.isCancel()) {
            clearAndClose();
        } else {
            return EventResult.UNHANDLED;
        }
        return EventResult.HANDLED;
    }

    public static Element render() {
        if (!ctx.authService().isEmployee()) {
            ctx.popView();
            return EmptyView.render();
        }

        ctx.registerID(ViewState.Note, NOTE_INPUT_ID);

        String notePlaceholder = switch (mode) {
            case FREEZE -> "Reason for freezing account (required)";
            case UNFREEZE -> "Review outcome for unfreezing (required)";
            case FLAG_SUSPICIOUS -> "Describe suspicious activity (required)";
            default -> "Note text (required)";
        };

        String tagHint = buildTagHint();
        boolean showTxField = (mode == Mode.ADD_NOTE || mode == Mode.FLAG_SUSPICIOUS || mode == Mode.RETRY_NOTE);

        int width = Math.max(MIN_WIDTH, CharWidth.of(tagHint) + 8);

        Element content = showTxField
            ? column(
                text("Account ID: " + targetAccountID).dim(),
                textInput(noteState)
                    .title("Note")
                    .placeholder(notePlaceholder)
                    .rounded()
                    .focusedBorderColor(Color.CYAN)
                    .id(NOTE_INPUT_ID)
                    .onKeyEvent(NoteView::handleKey),
                textInput(tagsState)
                    .title("Tags (comma-separated)")
                    .placeholder("e.g. suspicious-activity, fraud-review")
                    .rounded()
                    .focusedBorderColor(Color.CYAN)
                    .id(TAGS_INPUT_ID)
                    .onKeyEvent(NoteView::handleKey),
                textInput(txIdState)
                    .title("Related Transaction ID (optional)")
                    .placeholder("e.g. 42")
                    .rounded()
                    .focusedBorderColor(Color.CYAN)
                    .id(TX_INPUT_ID)
                    .onKeyEvent(NoteView::handleKey),
                text(tagHint).fg(Color.YELLOW),
                text(BOTTOM_TEXT).centered().dim()
            ).spacing(1)
            : column(
                text("Account ID: " + targetAccountID).dim(),
                textInput(noteState)
                    .title("Note")
                    .placeholder(notePlaceholder)
                    .rounded()
                    .focusedBorderColor(Color.CYAN)
                    .id(NOTE_INPUT_ID)
                    .onKeyEvent(NoteView::handleKey),
                textInput(tagsState)
                    .title("Tags (comma-separated)")
                    .placeholder("e.g. account-frozen, fraud-review")
                    .rounded()
                    .focusedBorderColor(Color.CYAN)
                    .id(TAGS_INPUT_ID)
                    .onKeyEvent(NoteView::handleKey),
                text(tagHint).fg(Color.YELLOW),
                text(BOTTOM_TEXT).centered().dim()
            ).spacing(1);

        return dialog(customTitle, content)
            .width(width)
            .rounded()
            .onKeyEvent(NoteView::handleKey);
    }
}
