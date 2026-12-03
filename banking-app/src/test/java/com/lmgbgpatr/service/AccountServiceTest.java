package com.lmgbgpatr.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.Arrays;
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

import com.lmgbgpatr.dao.AccountDAO;
import com.lmgbgpatr.dto.AccountStanding;
import com.lmgbgpatr.dto.AccountType;
import com.lmgbgpatr.dto.ServiceResult;
import com.lmgbgpatr.model.Account;

/**
 * Pure unit tests: the DAO and the session are mocked, so no PostgreSQL is
 * needed. Account is built as a real record (closeAccount relies on
 * withCustID(..) behaving for real). Requires Mockito 5+.
 *
 * NOTE: assumes Account exposes id(), custID(), accNo(), type(), standing(),
 * balance(). Adjust names if your record differs.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AccountServiceTest {

    private static final int CUSTOMER_ID = 42;
    private static final int OTHER_CUSTOMER_ID = 99;
    private static final int ACCOUNT_ID = 7;
    private static final long ACC_NO = 79927398713L;

    private static final AccountType TYPE = AccountType.values()[0];

    @Mock AccountDAO dao;
    @Mock SessionContext session;

    AccountService service;

    @BeforeEach
    void setUp() {
        service = new AccountService(dao, session);
        when(session.id()).thenReturn(CUSTOMER_ID);
    }

    private static AccountStanding openStanding() {
        return Arrays.stream(AccountStanding.values())
                .filter(s -> s != AccountStanding.CLOSED)
                .findFirst()
                .orElseThrow();
    }

    private static Account ownedAccount(int custId, String balance) {
        return new Account(ACCOUNT_ID, custId, ACC_NO, TYPE, openStanding(), new BigDecimal(balance));
    }

    // ------------------------------------------------------------ isValidAccNo

    @Nested
    @DisplayName("isValidAccNo")
    class IsValidAccNo {

        @Test
        void acceptsKnownValidLuhnNumber() {
            assertTrue(AccountService.isValidAccNo(79927398713L));
        }

        @Test
        void rejectsWrongCheckDigit() {
            assertFalse(AccountService.isValidAccNo(79927398710L));
            assertFalse(AccountService.isValidAccNo(79927398714L));
        }

        @Test
        void rejectsSingleDigitTransposition() {
            // 79927398713 with the "13" swapped to "31"
            assertFalse(AccountService.isValidAccNo(79927398731L));
        }

        @Test
        void exactlyOneCheckDigitIsValidForAnyPrefix() {
            long prefix = 7992739871L;
            long valid = 0;
            for (int d = 0; d <= 9; d++) {
                if (AccountService.isValidAccNo(prefix * 10 + d)) {
                    valid++;
                }
            }
            assertEquals(1, valid);
        }

        @Test
        void acceptsValidSixteenDigitNumber() {
            assertTrue(AccountService.isValidAccNo(4539578763621486L));
        }

        @Test
        void zeroIsTriviallyValid() {
            assertTrue(AccountService.isValidAccNo(0L));
        }
    }

    // ------------------------------------------------------------- openAccount

    @Nested
    @DisplayName("openAccount")
    class OpenAccount {

        @Test
        void successfulInsertReturnsSuccessResult() {
            when(dao.insert(any(Account.class))).thenReturn(true);

            ServiceResult result = service.openAccount(TYPE);

            assertTrue(result.status());
            assertEquals("Account", result.subject());
            assertEquals("Account successfully created.", result.desc());
        }

        @Test
        void insertsAccountOwnedBySessionUserWithPlaceholders() {
            when(dao.insert(any(Account.class))).thenReturn(true);

            service.openAccount(TYPE);

            ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
            verify(dao).insert(captor.capture());
            Account inserted = captor.getValue();
            assertEquals(CUSTOMER_ID, inserted.custID());
            assertEquals(TYPE, inserted.type());
            assertEquals(-1, inserted.id());
            assertEquals(-1L, inserted.accNo());
            assertNull(inserted.balance());
        }

        @Test
        void failedInsertReturnsFailureResult() {
            when(dao.insert(any(Account.class))).thenReturn(false);

            ServiceResult result = service.openAccount(TYPE);

            assertFalse(result.status());
            assertEquals("Account", result.subject());
            assertEquals(
                "An error occurred while creating your account. Please try again later.",
                result.desc());
        }

        @Test
        void daoExceptionPropagatesToCaller() {
            when(dao.insert(any(Account.class))).thenThrow(new RuntimeException("db down"));

            assertThrows(RuntimeException.class, () -> service.openAccount(TYPE));
        }
    }

    // ------------------------------------------------------------ closeAccount

    @Nested
    @DisplayName("closeAccount")
    class CloseAccount {

        @Test
        void ownerCanCloseZeroBalanceAccount() {
            when(dao.getByID(ACCOUNT_ID)).thenReturn(ownedAccount(CUSTOMER_ID, "0.00"));
            when(dao.updateAccount(any(Account.class))).thenReturn(true);

            ServiceResult result = service.closeAccount(ACCOUNT_ID);

            assertTrue(result.status());
            assertEquals("Account", result.subject());
            assertEquals("Account was successfully closed.", result.desc());
        }

        @Test
        void dustBalanceBelowThresholdCanBeClosed() {
            when(dao.getByID(ACCOUNT_ID)).thenReturn(ownedAccount(CUSTOMER_ID, "0.005"));
            when(dao.updateAccount(any(Account.class))).thenReturn(true);

            assertTrue(service.closeAccount(ACCOUNT_ID).status());
        }

        @Test
        void closeWritesReassignmentThenClosedStanding() {
            when(dao.getByID(ACCOUNT_ID)).thenReturn(ownedAccount(CUSTOMER_ID, "0.00"));
            when(dao.updateAccount(any(Account.class))).thenReturn(true);

            service.closeAccount(ACCOUNT_ID);

            ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
            verify(dao, times(1)).updateAccount(captor.capture());
            List<Account> updates = captor.getAllValues();

            // 0 is the db's internal employee account
            assertEquals(0, updates.get(0).custID());
            assertEquals(AccountStanding.CLOSED, updates.get(0).standing());
            assertEquals(ACCOUNT_ID, updates.get(0).id());
        }

        @Test
        void finalUpdateKeepsAccountReassignedToEmployeeAccount() {
            when(dao.getByID(ACCOUNT_ID)).thenReturn(ownedAccount(CUSTOMER_ID, "0.00"));
            when(dao.updateAccount(any(Account.class))).thenReturn(true);

            service.closeAccount(ACCOUNT_ID);

            ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
            verify(dao, times(1)).updateAccount(captor.capture());
            assertEquals(0, captor.getAllValues().get(0).custID());
        }

        @Test
        void fundedAccountIsRejectedAndNotModified() {
            when(dao.getByID(ACCOUNT_ID)).thenReturn(ownedAccount(CUSTOMER_ID, "100.00"));

            ServiceResult result = service.closeAccount(ACCOUNT_ID);

            assertFalse(result.status());
            assertEquals(
                "Cannot close funded account. Please withdraw your funds first.",
                result.desc());
            verify(dao, never()).updateAccount(any());
        }

        @Test
        void smallestRealMoneyBalanceCountsAsFunded() {
            when(dao.getByID(ACCOUNT_ID)).thenReturn(ownedAccount(CUSTOMER_ID, "0.01"));

            assertFalse(service.closeAccount(ACCOUNT_ID).status());
            verify(dao, never()).updateAccount(any());
        }

        @Test
        void otherCustomersAccountCannotBeClosed() {
            when(dao.getByID(ACCOUNT_ID)).thenReturn(ownedAccount(OTHER_CUSTOMER_ID, "0.00"));

            ServiceResult result = service.closeAccount(ACCOUNT_ID);

            assertFalse(result.status());
            assertEquals("Unauthorized closure attempted.", result.desc());
            verify(dao, never()).updateAccount(any());
        }

        @Test
        void ownershipIsCheckedBeforeBalance() {
            // funded AND not owned: the unauthorized message must win
            when(dao.getByID(ACCOUNT_ID)).thenReturn(ownedAccount(OTHER_CUSTOMER_ID, "500.00"));

            assertEquals("Unauthorized closure attempted.",
                    service.closeAccount(ACCOUNT_ID).desc());
        }

        @Test
        void failedReassignmentReturnsFailureAndSkipsClosedUpdate() {
            when(dao.getByID(ACCOUNT_ID)).thenReturn(ownedAccount(CUSTOMER_ID, "0.00"));
            when(dao.updateAccount(any(Account.class))).thenReturn(false);

            ServiceResult result = service.closeAccount(ACCOUNT_ID);

            assertFalse(result.status());
            assertEquals(
                "An error occurred while closing your account. Please try again later.",
                result.desc());
            verify(dao, times(1)).updateAccount(any());
        }

        @Test
        void daoFailureOnLookupPropagatesToCaller() {
            when(dao.getByID(ACCOUNT_ID)).thenThrow(new RuntimeException("db down"));

            assertThrows(RuntimeException.class, () -> service.closeAccount(ACCOUNT_ID));
        }

        @Test
        void unknownAccountReturnsFailureResult() {
            when(dao.getByID(ACCOUNT_ID)).thenReturn(null);

            ServiceResult result = service.closeAccount(ACCOUNT_ID);

            assertFalse(result.status());
        }
    }

    // --------------------------------------------------- freeze / unfreeze

    @Nested
    @DisplayName("freezeAccount and unfreezeAccount")
    class FreezeAndUnfreeze {

        @Test
        void customerCannotFreezeOrUnfreezeAccount() {
            when(session.isEmployee()).thenReturn(false);

            assertFalse(service.freezeAccount(ACCOUNT_ID).status());
            assertFalse(service.unfreezeAccount(ACCOUNT_ID).status());
            verifyNoInteractions(dao);
        }

        @Test
        void employeeCanFreezeGoodAccount() {
            when(session.isEmployee()).thenReturn(true);
            when(dao.getByID(ACCOUNT_ID)).thenReturn(
                new Account(ACCOUNT_ID, CUSTOMER_ID, ACC_NO, TYPE, AccountStanding.GOOD, new BigDecimal("100.00"))
            );
            when(dao.updateAccount(any(Account.class))).thenReturn(true);

            ServiceResult result = service.freezeAccount(ACCOUNT_ID);

            assertTrue(result.status());
            ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
            verify(dao).updateAccount(captor.capture());
            assertEquals(AccountStanding.FROZEN, captor.getValue().standing());
        }

        @Test
        void employeeCanUnfreezeFrozenAccount() {
            when(session.isEmployee()).thenReturn(true);
            when(dao.getByID(ACCOUNT_ID)).thenReturn(
                new Account(ACCOUNT_ID, CUSTOMER_ID, ACC_NO, TYPE, AccountStanding.FROZEN, new BigDecimal("100.00"))
            );
            when(dao.updateAccount(any(Account.class))).thenReturn(true);

            ServiceResult result = service.unfreezeAccount(ACCOUNT_ID);

            assertTrue(result.status());
            ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
            verify(dao).updateAccount(captor.capture());
            assertEquals(AccountStanding.GOOD, captor.getValue().standing());
        }

        @Test
        void closedAccountCannotBeFrozenOrUnfrozen() {
            when(session.isEmployee()).thenReturn(true);
            when(dao.getByID(ACCOUNT_ID)).thenReturn(
                new Account(ACCOUNT_ID, CUSTOMER_ID, ACC_NO, TYPE, AccountStanding.CLOSED, BigDecimal.ZERO)
            );

            assertFalse(service.freezeAccount(ACCOUNT_ID).status());
            assertFalse(service.unfreezeAccount(ACCOUNT_ID).status());
            verify(dao, never()).updateAccount(any());
        }

        @Test
        void unknownAccountReturnsFailure() {
            when(session.isEmployee()).thenReturn(true);
            when(dao.getByID(ACCOUNT_ID)).thenReturn(null);

            assertFalse(service.freezeAccount(ACCOUNT_ID).status());
            verify(dao, never()).updateAccount(any());
        }
    }
}