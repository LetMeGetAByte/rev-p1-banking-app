package com.lmgbgpatr.ui.views;

import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.dialog;
import static dev.tamboui.toolkit.Toolkit.text;
import static dev.tamboui.toolkit.Toolkit.textInput;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

import com.lmgbgpatr.dto.ServiceResult;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.service.AccountService;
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

public class TransferView extends Renderable {

    private static final String DESTID_INPUT_ID = "destid-input";
    private static final String AMOUNT_INPUT_ID = "amount-input";
    private static final String NOTE_INPUT_ID = "wire-note-input";
    private static final String TAGS_INPUT_ID = "wire-tags-input";
    private static final String BOTTOM_TEXT = "[enter] send / [esc] cancel";
    
    private static final Integer BOTTOM_TEXT_WIDTH = (int) (CharWidth.of(BOTTOM_TEXT) * 1.25);

    private static TextInputState destIDState = new TextInputState();
    private static TextInputState amountState = new TextInputState();
    private static TextInputState wireNoteState = new TextInputState();
    private static TextInputState wireTagsState = new TextInputState("wire-transfer");

    private static void clearInputs() {
        destIDState.clear();
        amountState.clear();
        wireNoteState.clear();
        wireTagsState.setText("wire-transfer");
    }

    private static String[] collectWireTags() {
        Set<String> tags = new LinkedHashSet<>();
        tags.add("wire-transfer");
        for (String t : NoteService.parseTagInput(wireTagsState.text())) {
            tags.add(t);
        }
        return tags.toArray(String[]::new);
    }

    private static String buildTagHint() {
        Set<String> all = new LinkedHashSet<>();
        all.addAll(ctx.cache().getExistingTags());
        all.addAll(NoteService.SUGGESTED_TAGS);
        return "Tags: " + all.stream().limit(6).collect(Collectors.joining(", "));
    }

    private static void transfer() {
        boolean isEmployee = ctx.authService().isEmployee();
        int accountID = ctx.state().get("selectedAccount", Integer.class);
        Account org = ctx.cache().getAccounts().stream().filter(acc -> acc.id() == accountID).findFirst().orElse(null);

        if (org == null) {
            ctx.postNotify(new NotifyState("Account", "Could not find the originating account.", true));
            return;
        }

        String wireNote = wireNoteState.text() != null ? wireNoteState.text().trim() : "";
        if (isEmployee && wireNote.isEmpty()) {
            ctx.postNotify(new NotifyState("Wire Transfer", "A note explaining why and at whose request the wire transfer is made is required.", true));
            return;
        }

        try {
            long destAccNo = Long.parseLong(destIDState.text().trim());
            Account dest = ctx.cache().getAccounts().stream().filter(acc -> acc.accNo() == destAccNo).findFirst().orElse(null);
            if (dest == null) {
                ctx.postNotify(new NotifyState("Account No.", "Could not find the associated account.", true));
                return;
            }

            BigDecimal amount = new BigDecimal(amountState.text().trim());
            ServiceResult result = ctx.txService().transfer(org, dest, amount);
            if (!result.status()) {
                ctx.postNotify(new NotifyState(result.subject(), result.desc(), true));
                return;
            }

            ctx.cache().markTransactionsStale();

            if (!isEmployee) {
                clearInputs();
                ctx.postNotify(new NotifyState(result.subject(), result.desc(), false));
                return;
            }

            // Employee wire transfer: PostgreSQL transfer succeeded; now save MongoDB note & activity log (US-23, US-40, US-46)
            String[] tags = collectWireTags();
            int employeeID = ctx.authService().getUserID();
            OffsetDateTime now = OffsetDateTime.now();

            ServiceResult noteResult = ctx.noteService().addNote(org.id(), employeeID, wireNote, tags, now, -1);
            ServiceResult logResult = ctx.logService().addLog(
                employeeID,
                "WIRE_TRANSFER",
                org.id(),
                now,
                String.format("Wire transfer of $%s to %d: %s", amount.toPlainString(), dest.accNo(), wireNote)
            );
            ctx.cache().markNotesStale();
            ctx.cache().markLogsStale();

            if (!noteResult.status()) {
                String savedNote = wireNote;
                String savedTags = String.join(", ", tags);
                clearInputs();
                ctx.popView();
                NoteView.openRetryNote(org.id(), savedNote, savedTags, -1, "Retry Wire Transfer Note", "WIRE_TRANSFER");
                ctx.postNotify(new NotifyState(
                    "Partial Failure",
                    "Wire transfer completed in PostgreSQL, but saving the required note failed. Please retry saving the note.",
                    true
                ));
                return;
            }

            clearInputs();
            String msg = logResult.status()
                ? "Wire transfer completed and note recorded."
                : "Wire transfer completed and note recorded (activity log write failed).";
            ctx.postNotify(new NotifyState("Wire Transfer", msg, false));
        } catch (NumberFormatException e) {
            ctx.postNotify(new NotifyState("Account No./Amount", "Must be a valid number.", true));
        }
    }

    public static Color accNoValidityToColor() {
        try {
            if (AccountService.isValidAccNo(Long.valueOf(destIDState.text().trim()))) {
                return Color.RESET;
            }
        } catch (NumberFormatException e) {}
        return Color.RED;
    }

    public static EventResult handleKey(KeyEvent event) {
        if (!ctx.peekView().equals(ViewState.Transfer)) return EventResult.UNHANDLED;

        if (event.isConfirm()) {
            transfer();
        } else if (event.isCancel()) {
            clearInputs();
            ctx.popView();
        } else {
            return EventResult.UNHANDLED;
        }

        return EventResult.HANDLED;
    }

    public static Element render() {
        ctx.registerID(ViewState.Transfer, DESTID_INPUT_ID);

        if (ctx.authService().isEmployee()) {
            String tagHint = buildTagHint();
            int width = Math.max(Math.max(56, BOTTOM_TEXT_WIDTH), CharWidth.of(tagHint) + 8);

            return dialog(
                "Wire Transfer",

                column(
                    textInput(destIDState)
                        .title("Recipient Account No.")
                        .placeholder("Recp Account No.")
                        .rounded()
                        .focusedBorderColor(Color.CYAN)
                        .id(DESTID_INPUT_ID)
                        .fg(accNoValidityToColor())
                        .onKeyEvent(TransferView::handleKey),
                    textInput(amountState)
                        .title("Amount")
                        .placeholder("0.00")
                        .rounded()
                        .focusedBorderColor(Color.CYAN)
                        .id(AMOUNT_INPUT_ID)
                        .onKeyEvent(TransferView::handleKey),
                    textInput(wireNoteState)
                        .title("Note (required)")
                        .placeholder("Reason & requester")
                        .rounded()
                        .focusedBorderColor(Color.CYAN)
                        .id(NOTE_INPUT_ID)
                        .onKeyEvent(TransferView::handleKey),
                    textInput(wireTagsState)
                        .title("Tags (comma-separated)")
                        .placeholder("wire-transfer, customer-request")
                        .rounded()
                        .focusedBorderColor(Color.CYAN)
                        .id(TAGS_INPUT_ID)
                        .onKeyEvent(TransferView::handleKey),
                    text(tagHint).fg(Color.YELLOW),
                    text(BOTTOM_TEXT).centered()
                )
            )
            .width(width);
        }

        return dialog(
            "Transfer",

            column(
                textInput(destIDState)
                    .placeholder("Recp Account No.")
                    .id(DESTID_INPUT_ID)
                    .fg(accNoValidityToColor())
                    .onKeyEvent(TransferView::handleKey),
                textInput(amountState)
                    .placeholder("Amount")
                    .id(AMOUNT_INPUT_ID)
                    .onKeyEvent(TransferView::handleKey),
                text(BOTTOM_TEXT).centered()
            )
        )
        .width(BOTTOM_TEXT_WIDTH);
    }
}
