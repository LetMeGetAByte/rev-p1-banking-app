package com.lmgbgpatr.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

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
import com.lmgbgpatr.dao.TransactionDAO;
import com.lmgbgpatr.dao.UserDAO;
import com.lmgbgpatr.dao.NoteDAO;
import com.lmgbgpatr.dao.LogDAO;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.Transaction;
import com.lmgbgpatr.model.User;

/**
 * Pure unit tests: every DAO and the session are mocked, so no PostgreSQL
 * (or MongoDB) is needed.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class QueryServiceTest {

    private static final int CUSTOMER_ID = 42;

    @Mock UserDAO userDao;
    @Mock AccountDAO accountDao;
    @Mock TransactionDAO transactionDao;
    @Mock LogDAO logDao;
    @Mock NoteDAO noteDao;
    @Mock SessionContext session;

    QueryService service;

    @BeforeEach
    void setUp() {
        service = ServiceTestHelper.createWithMocks(QueryService.class, java.util.Map.of(
            "userDao", userDao,
            "accountDao", accountDao,
            "transactionDao", transactionDao,
            "state", session,
            "logDao", logDao,
            "noteDao", noteDao
        ));
    }

    private void asEmployee() {
        when(session.isEmployee()).thenReturn(true);
    }

    private void asCustomer() {
        when(session.isEmployee()).thenReturn(false);
        when(session.id()).thenReturn(CUSTOMER_ID);
    }

    private static Account account(long accNo) {
        Account a = mock(Account.class);
        when(a.accNo()).thenReturn(accNo);
        return a;
    }

    private static Transaction tx(long org, long dest) {
        Transaction t = mock(Transaction.class);
        when(t.orgNO()).thenReturn(org);
        when(t.destNO()).thenReturn(dest);
        return t;
    }

    // ------------------------------------------------------------------ users

    @Nested
    @DisplayName("getUsers")
    class GetUsers {

        @Test
        void employeeSeesAllUsers() {
            asEmployee();
            List<User> all = List.of(mock(User.class), mock(User.class));
            when(userDao.getAll()).thenReturn(all);

            assertEquals(all, service.getUsers());
            verify(userDao, never()).getByID(anyInt());
        }

        @Test
        void customerSeesOnlyOwnRecord() {
            asCustomer();
            User me = mock(User.class);
            when(userDao.getByID(CUSTOMER_ID)).thenReturn(me);

            assertEquals(List.of(me), service.getUsers());
            verify(userDao, never()).getAll();
        }

        @Test
        void customerCannotReachOtherUsersViaGetAll() {
            asCustomer();
            when(userDao.getByID(CUSTOMER_ID)).thenReturn(mock(User.class));

            service.getUsers();

            verify(userDao).getByID(CUSTOMER_ID);
            verifyNoMoreInteractions(userDao);
        }
    }

    // --------------------------------------------------------------- accounts

    @Nested
    @DisplayName("getAccounts")
    class GetAccounts {

        @Test
        void employeeSeesAllAccounts() {
            asEmployee();
            List<Account> all = List.of(account(1L), account(2L));
            when(accountDao.getAll()).thenReturn(all);

            assertEquals(all, service.getAccounts());
            verify(accountDao, never()).getByCustID(anyInt());
        }

        @Test
        void customerSeesOnlyOwnAccounts() {
            asCustomer();
            List<Account> mine = List.of(account(10L));
            when(accountDao.getByCustID(CUSTOMER_ID)).thenReturn(mine);

            assertEquals(mine, service.getAccounts());
            verify(accountDao, never()).getAll();
        }

        @Test
        void customerWithNoAccountsGetsEmptyList() {
            asCustomer();
            when(accountDao.getByCustID(CUSTOMER_ID)).thenReturn(List.of());

            assertTrue(service.getAccounts().isEmpty());
        }
    }

    // ----------------------------------------------------------- transactions

    @Nested
    @DisplayName("getTransactions")
    class GetTransactions {

        @Test
        void employeeSeesAllTransactionsUncensored() {
            asEmployee();
            Transaction t = tx(111122223333L, 444455556666L);
            when(transactionDao.getAll()).thenReturn(List.of(t));

            List<Transaction> result = service.getTransactions();

            assertEquals(List.of(t), result);
            verify(t, never()).withDestNO(anyLong());
            verify(t, never()).withOrgNO(anyLong());
        }

        @Test
        void employeeOverloadIgnoresSuppliedAccountsAndReturnsAll() {
            asEmployee();
            when(transactionDao.getAll()).thenReturn(List.of());

            service.getTransactions(List.of(account(1L)));

            verify(transactionDao).getAll();
            verify(transactionDao, never()).getByAccountNOs(any());
        }

        @Test
        void customerOutgoingTransferMasksDestination() {
            asCustomer();
            Account mine = account(1111_2222_3333L);
            when(accountDao.getByCustID(CUSTOMER_ID)).thenReturn(List.of(mine));

            Transaction outgoing = tx(1111_2222_3333L, 9999_8888_7777L);
            Transaction masked = mock(Transaction.class);
            when(outgoing.withDestNO(7777L)).thenReturn(masked);
            when(transactionDao.getByAccountNOs(any())).thenReturn(List.of(outgoing));

            List<Transaction> result = service.getTransactions();

            assertEquals(List.of(masked), result);
            verify(outgoing, never()).withOrgNO(anyLong());
        }

        @Test
        void customerIncomingTransferMasksOrigin() {
            asCustomer();
            Account mine = account(1111_2222_3333L);
            when(accountDao.getByCustID(CUSTOMER_ID)).thenReturn(List.of(mine));

            Transaction incoming = tx(9999_8888_7777L, 1111_2222_3333L);
            Transaction masked = mock(Transaction.class);
            when(incoming.withOrgNO(7777L)).thenReturn(masked);
            when(transactionDao.getByAccountNOs(any())).thenReturn(List.of(incoming));

            assertEquals(List.of(masked), service.getTransactions());
            verify(incoming, never()).withDestNO(anyLong());
        }

        @Test
        void customerQueriesDaoOnlyWithOwnAccountNumbers() {
        asCustomer();
        Account first = account(10L);
        Account second = account(20L);
        when(accountDao.getByCustID(CUSTOMER_ID)).thenReturn(List.of(first, second));
        when(transactionDao.getByAccountNOs(any(Long[].class))).thenReturn(List.of());

        service.getTransactions();

        ArgumentCaptor<Long> captor = ArgumentCaptor.forClass(Long.class);
        verify(transactionDao).getByAccountNOs(captor.capture(), captor.capture());
        assertEquals(java.util.Set.of(10L, 20L), java.util.Set.copyOf(captor.getAllValues()));
        verify(transactionDao, never()).getAll();
        }

        @Test
        void customerWithNoAccountsGetsEmptyListAndNoDaoQuery() {
            asCustomer();

            assertTrue(service.getTransactions(List.of()).isEmpty());
            verify(transactionDao, never()).getByAccountNOs(any());
            verify(transactionDao, never()).getAll();
        }

        @Test
        void customerWithNoTransactionsGetsEmptyList() {
            asCustomer();
            when(transactionDao.getByAccountNOs(any())).thenReturn(List.of());

            assertTrue(service.getTransactions(List.of(account(10L))).isEmpty());
        }

        @Test
        void customerInternalTransferBetweenOwnAccountsIsDeduplicatedAndUnmasked() {
            asCustomer();
            Account accA = account(1111_2222_3333L);
            Account accB = account(4444_5555_6666L);
            when(accountDao.getByCustID(CUSTOMER_ID)).thenReturn(List.of(accA, accB));

            Transaction internal = new Transaction(
                7, 1111_2222_3333L, 4444_5555_6666L,
                new java.math.BigDecimal("25.00"),
                new java.math.BigDecimal("75.00"),
                new java.math.BigDecimal("125.00"),
                com.lmgbgpatr.dto.TransactionType.TRANSFER,
                null,
                java.time.OffsetDateTime.now()
            );
            // DAO returns the same row twice when querying both owned account numbers
            when(transactionDao.getByAccountNOs(any(Long[].class))).thenReturn(List.of(internal, internal));

            List<Transaction> result = service.getTransactions();

            assertEquals(1, result.size());
            assertEquals(1111_2222_3333L, result.getFirst().orgNO());
            assertEquals(4444_5555_6666L, result.getFirst().destNO());
        }

        @Test
        void daoFailurePropagatesToCaller() {
            asCustomer();
            when(transactionDao.getByAccountNOs(any()))
                    .thenThrow(new RuntimeException("db down"));

            assertThrows(RuntimeException.class,
                    () -> service.getTransactions(List.of(account(10L))));
        }
    }

    // --------------------------------------------------------- notes & logs

    @Nested
    @DisplayName("getNotes and getLogs")
    class GetNotesAndLogs {

        @Test
        void customerCannotReadNotesOrLogs() {
            asCustomer();

            assertTrue(service.getNotes().isEmpty());
            assertTrue(service.getLogs().isEmpty());
            verifyNoInteractions(noteDao, logDao);
        }

        @Test
        void employeeReceivesNotesAndLogsFromDaos() {
            asEmployee();
            var note = mock(com.lmgbgpatr.model.Note.class);
            var log = mock(com.lmgbgpatr.model.Log.class);
            when(noteDao.getAll()).thenReturn(List.of(note));
            when(logDao.getAll()).thenReturn(List.of(log));

            assertEquals(List.of(note), service.getNotes());
            assertEquals(List.of(log), service.getLogs());
        }

        @Test
        void nullDaoResponsesBecomeEmptyLists() {
            asEmployee();
            when(noteDao.getAll()).thenReturn(null);
            when(logDao.getAll()).thenReturn(null);

            assertTrue(service.getNotes().isEmpty());
            assertTrue(service.getLogs().isEmpty());
        }
    }
}