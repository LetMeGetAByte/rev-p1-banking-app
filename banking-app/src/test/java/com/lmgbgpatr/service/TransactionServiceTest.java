package com.lmgbgpatr.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Arrays;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.lmgbgpatr.dao.AccountDAO;
import com.lmgbgpatr.dao.TransactionDAO;
import com.lmgbgpatr.dto.AccountStanding;
import com.lmgbgpatr.dto.AccountType;
import com.lmgbgpatr.dto.ServiceResult;
import com.lmgbgpatr.dto.TransactionType;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.Transaction;

/**
 * Pure unit tests: both DAOs are mocked, so no database is needed.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TransactionServiceTest {

    private static final int ORIGIN_ID = 1;
    private static final int DEST_ID = 2;
    private static final int BANK_ID = 0;
    private static final long ORIGIN_ACC_NO = 79927398713L;
    private static final long DEST_ACC_NO = 4539578763621486L;
    private static final long BANK_ACC_NO = 1000000000L;

    private static final AccountType TYPE = AccountType.values()[0];

    @Mock AccountDAO accountDao;
    @Mock TransactionDAO transactionDao;
    @Mock SessionContext session;

    TransactionService service;

    @BeforeEach
    void setUp() {
        when(session.isEmployee()).thenReturn(false);
        service = ServiceTestHelper.createWithMocks(TransactionService.class, java.util.Map.of(
            "accountDao", accountDao,
            "transactionDao", transactionDao,
            "state", session
        ));
    }

    // ---------------------------------------------------------------- helpers

    private static AccountStanding openStanding() {
        return Arrays.stream(AccountStanding.values())
                .filter(s -> s != AccountStanding.CLOSED && s != AccountStanding.FROZEN)
                .findFirst()
                .orElseThrow();
    }

    private static Account account(int id, long accNo, AccountStanding standing, String balance) {
        return new Account(id, 42, accNo, TYPE, standing, new BigDecimal(balance));
    }

    private static Account origin(String balance) {
        return account(ORIGIN_ID, ORIGIN_ACC_NO, openStanding(), balance);
    }

    private static Account dest(String balance) {
        return account(DEST_ID, DEST_ACC_NO, openStanding(), balance);
    }

    private static Account bank(String balance) {
        return account(BANK_ID, BANK_ACC_NO, openStanding(), balance);
    }

    /** Stubs the DAO so getByID returns the given accounts and writes succeed. */
    private void stubHappyPath(Account o, Account d) {
        when(accountDao.getByID(o.id())).thenReturn(o);
        when(accountDao.getByID(d.id())).thenReturn(d);
        when(accountDao.updateAccounts(any(Account.class), any(Account.class))).thenReturn(true);
        when(transactionDao.insert(any(Transaction.class))).thenReturn(true);
    }

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                "expected " + expected + " but was " + actual);
    }

    private static void assertFailure(ServiceResult result, String expectedDesc) {
        assertFalse(result.status());
        assertEquals("Transaction", result.subject());
        assertEquals(expectedDesc, result.desc());
    }

    private void verifyNothingWritten() {
        verify(accountDao, never()).updateAccounts(any(), any());
        verify(transactionDao, never()).insert(any());
    }

    // ------------------------------------------------------- amount validation

    @Nested
    @DisplayName("amount validation")
    class AmountValidation {

        @Test
        void zeroAmountIsRejectedBeforeAnyDaoAccess() {
            ServiceResult result = service.transfer(origin("100"), dest("0"), BigDecimal.ZERO);

            assertFailure(result, "Cannot transfer less than $0.01.");
            verifyNoInteractions(accountDao, transactionDao);
        }

        @Test
        void negativeAmountIsRejected() {
            ServiceResult result = service.transfer(origin("100"), dest("0"), new BigDecimal("-5.00"));

            assertFailure(result, "Cannot transfer less than $0.01.");
            verifyNoInteractions(accountDao, transactionDao);
        }

        @Test
        void subCentAmountIsRejected() {
            ServiceResult result = service.transfer(origin("100"), dest("0"), new BigDecimal("0.005"));

            assertFailure(result, "Cannot transfer less than $0.01.");
            verifyNoInteractions(accountDao, transactionDao);
        }

        @Test
        void oneCentIsTheSmallestAcceptedAmount() {
            Account o = origin("100.00");
            Account d = dest("0.00");
            stubHappyPath(o, d);

            assertTrue(service.transfer(o, d, new BigDecimal("0.01")).status());
        }

        @Test
        void amountJustBelowOneCentIsRejected() {
            Account o = origin("100.00");
            Account d = dest("0.00");
            stubHappyPath(o, d);

            assertFalse(service.transfer(o, d, new BigDecimal("0.009")).status());
        }

        @Test
        void amountOverFiveHundredThousandIsRejected() {
            ServiceResult result = service.transfer(origin("9999999"), dest("0"), new BigDecimal("500000.01"));

            assertFailure(result, "Cannot transfer more than $500k at once.");
            verifyNoInteractions(accountDao, transactionDao);
        }

        @Test
        void exactlyFiveHundredThousandIsAccepted() {
            Account o = origin("1000000.00");
            Account d = dest("0.00");
            stubHappyPath(o, d);

            assertTrue(service.transfer(o, d, new BigDecimal("500000")).status());
        }
    }

    // ------------------------------------------------------- account rules

    @Nested
    @DisplayName("account rules")
    class AccountRules {

        @Test
        void sameAccountTransferIsRejected() {
            Account o = origin("100.00");
            when(accountDao.getByID(ORIGIN_ID)).thenReturn(o);

            ServiceResult result = service.transfer(o, o, new BigDecimal("10.00"));

            assertFailure(result, "Cannot transfer funds into the same account.");
            verifyNothingWritten();
        }

        @Test
        void amountGreaterThanBalanceIsRejected() {
            Account o = origin("50.00");
            Account d = dest("0.00");
            stubHappyPath(o, d);

            ServiceResult result = service.transfer(o, d, new BigDecimal("50.01"));

            assertFailure(result, "Cannot transfer more funds than an account has");
            verifyNothingWritten();
        }

        @Test
        void transferringEntireBalanceIsAllowed() {
            Account o = origin("50.00");
            Account d = dest("0.00");
            stubHappyPath(o, d);

            assertTrue(service.transfer(o, d, new BigDecimal("50.00")).status());
        }

        @Test
        void balanceIsCheckedAgainstFreshDaoCopyNotCallersCopy() {
            // caller's copy claims 1000, but the database says 10
            Account stale = origin("1000.00");
            Account fresh = origin("10.00");
            Account d = dest("0.00");
            stubHappyPath(fresh, d);

            ServiceResult result = service.transfer(stale, d, new BigDecimal("500.00"));

            assertFailure(result, "Cannot transfer more funds than an account has");
        }

        @Test
        void frozenOriginIsRejected() {
            Account frozen = account(ORIGIN_ID, ORIGIN_ACC_NO, AccountStanding.FROZEN, "100.00");
            Account d = dest("0.00");
            stubHappyPath(frozen, d);

            ServiceResult result = service.transfer(frozen, d, new BigDecimal("10.00"));

            assertFailure(result, "Cannot transfer funds from a frozen account");
            verifyNothingWritten();
        }

        @Test
        void frozenDestinationIsRejected() {
            Account o = origin("100.00");
            Account frozen = account(DEST_ID, DEST_ACC_NO, AccountStanding.FROZEN, "0.00");
            stubHappyPath(o, frozen);

            ServiceResult result = service.transfer(o, frozen, new BigDecimal("10.00"));

            assertFailure(result, "Cannot transfer funds to a frozen account");
            verifyNothingWritten();
        }

        @Test
        void closedOriginIsRejected() {
            Account closed = account(ORIGIN_ID, ORIGIN_ACC_NO, AccountStanding.CLOSED, "100.00");
            Account d = dest("0.00");
            stubHappyPath(closed, d);

            ServiceResult result = service.transfer(closed, d, new BigDecimal("10.00"));

            assertFailure(result, "Cannot transfer funds from a closed account");
            verifyNothingWritten();
        }

        @Test
        void closedDestinationIsRejected() {
            Account o = origin("100.00");
            Account closed = account(DEST_ID, DEST_ACC_NO, AccountStanding.CLOSED, "0.00");
            stubHappyPath(o, closed);

            ServiceResult result = service.transfer(o, closed, new BigDecimal("10.00"));

            assertFailure(result, "Cannot transfer funds to a closed account");
            verifyNothingWritten();
        }

        @Test
        void insufficientFundsMessageWinsOverFrozenMessage() {
            // documents the current check order: balance is tested before standing
            Account frozen = account(ORIGIN_ID, ORIGIN_ACC_NO, AccountStanding.FROZEN, "5.00");
            Account d = dest("0.00");
            stubHappyPath(frozen, d);

            ServiceResult result = service.transfer(frozen, d, new BigDecimal("10.00"));

            assertEquals("Cannot transfer more funds than an account has", result.desc());
        }

        @Test
        void standingIsCheckedAgainstFreshDaoCopy() {
            Account staleOpen = origin("100.00");
            Account freshFrozen = account(ORIGIN_ID, ORIGIN_ACC_NO, AccountStanding.FROZEN, "100.00");
            Account d = dest("0.00");
            stubHappyPath(freshFrozen, d);

            ServiceResult result = service.transfer(staleOpen, d, new BigDecimal("10.00"));

            assertFalse(result.status());
            verifyNothingWritten();
        }

        @Test
        void unknownAccountReturnsFailureResult() {
            when(accountDao.getByID(ORIGIN_ID)).thenReturn(null);
            when(accountDao.getByID(DEST_ID)).thenReturn(dest("0.00"));

            ServiceResult result = service.transfer(origin("100.00"), dest("0.00"), new BigDecimal("10.00"));

            assertFalse(result.status());
        }
    }

    // ------------------------------------------------------- successful transfer

    @Nested
    @DisplayName("successful transfer")
    class SuccessfulTransfer {

        @Test
        void returnsSuccessResult() {
            Account o = origin("100.00");
            Account d = dest("50.00");
            stubHappyPath(o, d);

            ServiceResult result = service.transfer(o, d, new BigDecimal("30.00"));

            assertTrue(result.status());
            assertEquals("Transaction", result.subject());
            assertEquals("Transaction completed.", result.desc());
        }

        @Test
        void debitsOriginAndCreditsDestinationByTheAmount() {
            Account o = origin("100.00");
            Account d = dest("50.00");
            stubHappyPath(o, d);

            service.transfer(o, d, new BigDecimal("30.00"));

            ArgumentCaptor<Account> originCaptor = ArgumentCaptor.forClass(Account.class);
            ArgumentCaptor<Account> destCaptor = ArgumentCaptor.forClass(Account.class);
            verify(accountDao).updateAccounts(originCaptor.capture(), destCaptor.capture());

            assertEquals(ORIGIN_ID, originCaptor.getValue().id());
            assertEquals(DEST_ID, destCaptor.getValue().id());
            assertMoney("70.00", originCaptor.getValue().balance());
            assertMoney("80.00", destCaptor.getValue().balance());
        }

        @Test
        void totalMoneyInSystemIsConserved() {
            Account o = origin("123.45");
            Account d = dest("67.89");
            stubHappyPath(o, d);

            service.transfer(o, d, new BigDecimal("23.45"));

            ArgumentCaptor<Account> a = ArgumentCaptor.forClass(Account.class);
            ArgumentCaptor<Account> b = ArgumentCaptor.forClass(Account.class);
            verify(accountDao).updateAccounts(a.capture(), b.capture());

            BigDecimal before = o.balance().add(d.balance());
            BigDecimal after = a.getValue().balance().add(b.getValue().balance());
            assertEquals(0, before.compareTo(after));
        }

        @Test
        void recordsTransactionWithPostTransferBalances() {
            Account o = origin("100.00");
            Account d = dest("50.00");
            stubHappyPath(o, d);

            service.transfer(o, d, new BigDecimal("30.00"));

            ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactionDao).insert(captor.capture());
            Transaction tx = captor.getValue();

            assertEquals(ORIGIN_ACC_NO, tx.orgNO());
            assertEquals(DEST_ACC_NO, tx.destNO());
            assertMoney("30.00", tx.amount());
            assertMoney("70.00", tx.oBal());
            assertMoney("80.00", tx.dBal());
        }

        @Test
        void threeArgOverloadUsesTransferType() {
            Account o = origin("100.00");
            Account d = dest("0.00");
            stubHappyPath(o, d);

            service.transfer(o, d, new BigDecimal("10.00"));

            ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactionDao).insert(captor.capture());
            assertEquals(TransactionType.TRANSFER, captor.getValue().type());
        }

        @Test
        void balancesAreUpdatedBeforeTransactionIsLogged() {
            Account o = origin("100.00");
            Account d = dest("0.00");
            stubHappyPath(o, d);

            service.transfer(o, d, new BigDecimal("10.00"));

            InOrder order = inOrder(accountDao, transactionDao);
            order.verify(accountDao).updateAccounts(any(), any());
            order.verify(transactionDao).insert(any());
        }
        @Test
        void transactionIsInsertedWithPlaceholderIdAndTimestamp() {
            Account o = origin("100.00");
            Account d = dest("0.00");
            stubHappyPath(o, d);

            OffsetDateTime before = OffsetDateTime.now();
            service.transfer(o, d, new BigDecimal("10.00"));
            OffsetDateTime after = OffsetDateTime.now();

            ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactionDao).insert(captor.capture());
            Transaction tx = captor.getValue();

            assertEquals(-1, tx.id()); // real id is assigned by the database
            assertNotNull(tx.timestamp());
            assertFalse(tx.timestamp().isBefore(before));
            assertFalse(tx.timestamp().isAfter(after));
        }

        @Test
        void depositAndWithdrawLogBankAccountOnTheCorrectSide() {
            Account customer = origin("100.00");
            stubHappyPath(customer, bank("1000000.00"));

            service.withdraw(customer, new BigDecimal("10.00"));

            ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactionDao).insert(captor.capture());
            assertEquals(ORIGIN_ACC_NO, captor.getValue().orgNO());   // customer is the origin
            assertEquals(BANK_ACC_NO, captor.getValue().destNO());    // bank is the destination
        }

        @Test
        void customerTransferRecordsNullEmpId() {
            Account o = origin("100.00");
            Account d = dest("0.00");
            stubHappyPath(o, d);
            when(session.isEmployee()).thenReturn(false);

            service.transfer(o, d, new BigDecimal("10.00"));

            ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactionDao).insert(captor.capture());
            assertNull(captor.getValue().empID());
        }

        @Test
        void employeeTransferRecordsInitiatingEmployeeId() {
            Account o = origin("100.00");
            Account d = dest("0.00");
            stubHappyPath(o, d);
            when(session.isEmployee()).thenReturn(true);
            when(session.id()).thenReturn(7);

            service.transfer(o, d, new BigDecimal("10.00"));

            ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactionDao).insert(captor.capture());
            assertEquals(7, captor.getValue().empID());
        }
    }

    // ------------------------------------------------------- persistence failures

    @Nested
    @DisplayName("persistence failures")
    class PersistenceFailures {

        @Test
        void failedAccountUpdateReturnsFailureAndSkipsTransactionLog() {
            Account o = origin("100.00");
            Account d = dest("0.00");
            stubHappyPath(o, d);
            when(accountDao.updateAccounts(any(Account.class), any(Account.class))).thenReturn(false);

            ServiceResult result = service.transfer(o, d, new BigDecimal("10.00"));

            assertFailure(result,
                "An error occurred while completing your transaction. Please try again later.");
            verify(transactionDao, never()).insert(any());
        }

        @Test
        void failedTransactionLogAfterSuccessfulUpdateReportsFundsMoved() {
            // analogue of "secondary write fails after the primary one succeeded"
            Account o = origin("100.00");
            Account d = dest("0.00");
            stubHappyPath(o, d);
            when(transactionDao.insert(any(Transaction.class))).thenReturn(false);

            ServiceResult result = service.transfer(o, d, new BigDecimal("10.00"));

            assertFailure(result,
                "An error occurred while completing your transaction, however your funds "
                + "have been transferred successfully.");
            // the balance update is NOT rolled back
            verify(accountDao, times(1)).updateAccounts(any(), any());
        }

        @Test
        void accountDaoExceptionPropagatesAndNothingIsLogged() {
            Account o = origin("100.00");
            Account d = dest("0.00");
            stubHappyPath(o, d);
            when(accountDao.updateAccounts(any(Account.class), any(Account.class)))
                    .thenThrow(new RuntimeException("db down"));

            assertThrows(RuntimeException.class,
                    () -> service.transfer(o, d, new BigDecimal("10.00")));
            verify(transactionDao, never()).insert(any());
        }

        @Test
        void transactionDaoExceptionPropagatesToCaller() {
            Account o = origin("100.00");
            Account d = dest("0.00");
            stubHappyPath(o, d);
            when(transactionDao.insert(any(Transaction.class)))
                    .thenThrow(new RuntimeException("db down"));

            assertThrows(RuntimeException.class,
                    () -> service.transfer(o, d, new BigDecimal("10.00")));
        }
    }

    // ------------------------------------------------------- deposit

    @Nested
    @DisplayName("deposit")
    class Deposit {

        @Test
        void creditsCustomerAndLogsDepositTransaction() {
            Account customer = dest("50.00");
            stubHappyPath(bank("1000000.00"), customer);

            ServiceResult result = service.deposit(customer, new BigDecimal("25.00"));

            assertTrue(result.status());

            ArgumentCaptor<Account> a = ArgumentCaptor.forClass(Account.class);
            ArgumentCaptor<Account> b = ArgumentCaptor.forClass(Account.class);
            verify(accountDao).updateAccounts(a.capture(), b.capture());
            assertEquals(BANK_ID, a.getValue().id());
            assertEquals(DEST_ID, b.getValue().id());
            assertMoney("75.00", b.getValue().balance());

            ArgumentCaptor<Transaction> tx = ArgumentCaptor.forClass(Transaction.class);
            verify(transactionDao).insert(tx.capture());
            assertEquals(TransactionType.DEPOSIT, tx.getValue().type());
        }

        @Test
        void depositIntoFrozenAccountIsRejected() {
            Account frozen = account(DEST_ID, DEST_ACC_NO, AccountStanding.FROZEN, "50.00");
            stubHappyPath(bank("1000000.00"), frozen);

            ServiceResult result = service.deposit(frozen, new BigDecimal("25.00"));

            assertFailure(result, "Cannot transfer funds to a frozen account");
            verifyNothingWritten();
        }

        @Test
        void depositOverFiveHundredThousandIsRejected() {
            Account customer = dest("0.00");
            stubHappyPath(bank("99999999.00"), customer);

            ServiceResult result = service.deposit(customer, new BigDecimal("500000.01"));

            assertFailure(result, "Cannot transfer more than $500k at once.");
        }
    }

    // ------------------------------------------------------- withdraw

    @Nested
    @DisplayName("withdraw")
    class Withdraw {

        @Test
        void debitsCustomerAndLogsWithdrawalTransaction() {
            Account customer = origin("100.00");
            stubHappyPath(customer, bank("1000000.00"));

            ServiceResult result = service.withdraw(customer, new BigDecimal("40.00"));

            assertTrue(result.status());

            ArgumentCaptor<Account> a = ArgumentCaptor.forClass(Account.class);
            ArgumentCaptor<Account> b = ArgumentCaptor.forClass(Account.class);
            verify(accountDao).updateAccounts(a.capture(), b.capture());
            assertEquals(ORIGIN_ID, a.getValue().id());
            assertMoney("60.00", a.getValue().balance());

            ArgumentCaptor<Transaction> tx = ArgumentCaptor.forClass(Transaction.class);
            verify(transactionDao).insert(tx.capture());
            assertEquals(TransactionType.WITHDRAWAL, tx.getValue().type());
        }

        @Test
        void cannotWithdrawMoreThanBalance() {
            Account customer = origin("20.00");
            stubHappyPath(customer, bank("1000000.00"));

            ServiceResult result = service.withdraw(customer, new BigDecimal("20.01"));

            assertFailure(result, "Cannot transfer more funds than an account has");
            verifyNothingWritten();
        }

        @Test
        void withdrawFromClosedAccountIsRejected() {
            Account closed = account(ORIGIN_ID, ORIGIN_ACC_NO, AccountStanding.CLOSED, "20.00");
            stubHappyPath(closed, bank("1000000.00"));

            ServiceResult result = service.withdraw(closed, new BigDecimal("5.00"));

            assertFailure(result, "Cannot transfer funds from a closed account");
            verifyNothingWritten();
        }
    }
}