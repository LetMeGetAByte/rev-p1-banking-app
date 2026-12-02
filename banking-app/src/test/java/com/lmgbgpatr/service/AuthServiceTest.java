package com.lmgbgpatr.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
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
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.lmgbgpatr.dao.UserDAO;
import com.lmgbgpatr.dto.ServiceResult;
import com.lmgbgpatr.dto.UserData;
import com.lmgbgpatr.dto.UserLevel;
import com.lmgbgpatr.model.User;

/**
 * Pure unit tests: the DAO, the session and the password encoder are mocked, so
 * no PostgreSQL is needed. A few tests use the real delegating encoder (it is
 * pure computation, no I/O) to prove that passwords are really hashed.
 * Requires Mockito 5+ and the constructor-injection refactor of AuthService.
 *
 * NOTE: assumes SessionContext exposes id(), password(), userData(),
 * isAuthorized(), setUserData(UserData), setID(int) and setLevel(UserLevel).
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {

    private static final int USER_ID = 5;
    private static final String USERNAME = "alice";
    private static final String PASSWORD = "s3cret pass!";
    private static final String HASH = "HASHED";
    private static final String ENCODED = "ENCODED";

    /** Everything here must be rejected by verifyText as "special characters". */
    private static final String[] SPECIAL_CHAR_TEXTS = {
            "bob!", "bob-smith", "bob.smith", "bob@home", "bob smith", " bob", "bob "
    };

    @Mock
    UserDAO dao;
    @Mock
    SessionContext session;
    @Mock
    PasswordEncoder encoder;

    AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(dao, session, encoder);
        when(encoder.encode(anyString())).thenReturn(ENCODED);
        when(session.id()).thenReturn(USER_ID);
        when(session.password()).thenReturn(HASH);
    }

    // ---------------------------------------------------------------- helpers

    private static User storedUser(UserLevel level) {
        return new User(USER_ID, USERNAME, HASH, "Alice", "Smith", level);
    }

    private static UserData data(String username, String fname, String lname) {
        return new UserData(username, "ignored", fname, lname);
    }

    private static void assertResult(ServiceResult result, boolean status, String subject, String desc) {
        assertEquals(status, result.status());
        assertEquals(subject, result.subject());
        assertEquals(desc, result.desc());
    }

    private static void assertFailure(ServiceResult result, String subject, String desc) {
        assertResult(result, false, subject, desc);
    }

    /**
     * First lookup finds nothing, the lookup after the insert finds the new user.
     */
    private void stubFreshRegistration() {
        when(dao.getByUsername(USERNAME)).thenReturn(null, storedUser(UserLevel.UNAUTHORIZED));
        when(dao.insert(any(User.class))).thenReturn(true);
    }

    private User captureInsertedUser() {
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(dao).insert(captor.capture());
        return captor.getValue();
    }

    // ---------------------------------------------------------------- register

    @Nested
    @DisplayName("register: validation")
    class RegisterValidation {

        @Test
        void nullUsernameIsRejected() {
            ServiceResult result = service.register(null, PASSWORD, "Alice", "Smith");

            assertFailure(result, "Username", "Cannot be null.");
            verifyNoInteractions(dao, encoder);
        }

        @Test
        void emptyAndBlankUsernamesAreRejected() {
            assertFailure(service.register("", PASSWORD, "Alice", "Smith"),
                    "Username", "Cannot be blank.");
            assertFailure(service.register("   ", PASSWORD, "Alice", "Smith"),
                    "Username", "Cannot be blank.");
            verifyNoInteractions(dao, encoder);
        }

        @Test
        void usernameWithSpecialCharactersOrWhitespaceIsRejected() {
            for (String bad : SPECIAL_CHAR_TEXTS) {
                assertFailure(service.register(bad, PASSWORD, "Alice", "Smith"),
                        "Username", "Cannot contain special characters.");
            }
            verifyNoInteractions(dao, encoder);
        }

        @Test
        void usernameWithLettersDigitsAndUnderscoreIsAccepted() {
            when(dao.getByUsername("bob_99")).thenReturn(null, storedUser(UserLevel.UNAUTHORIZED));
            when(dao.insert(any(User.class))).thenReturn(true);

            assertTrue(service.register("bob_99", PASSWORD, "Bob", "Jones").status());
        }

        @Test
        @Disabled("Documents suspected bug: every whitespace character is also a non-word character, so "
                + "the special-characters check always fires first and the 'Cannot contain whitespaces.' "
                + "branch of verifyText is unreachable")
        void usernameWithSpaceReportsWhitespaceMessage() {
            assertFailure(service.register("bob smith", PASSWORD, "Alice", "Smith"),
                    "Username", "Cannot contain whitespaces.");
        }

        @Test
        void nullPasswordIsRejected() {
            ServiceResult result = service.register(USERNAME, null, "Alice", "Smith");

            assertFailure(result, "Password", "Cannot be null.");
            verifyNoInteractions(dao, encoder);
        }

        @Test
        void blankPasswordIsRejected() {
            assertFailure(service.register(USERNAME, "", "Alice", "Smith"),
                    "Password", "Cannot be blank.");
            assertFailure(service.register(USERNAME, "    ", "Alice", "Smith"),
                    "Password", "Cannot be blank.");
            verifyNoInteractions(dao, encoder);
        }

        @Test
        void passwordMayContainSpacesAndSymbols() {
            stubFreshRegistration();

            assertTrue(service.register(USERNAME, "p@ss w0rd! #1", "Alice", "Smith").status());
        }

        @Test
        void invalidFirstNameIsRejected() {
            assertFailure(service.register(USERNAME, PASSWORD, null, "Smith"),
                    "First name", "Cannot be null.");
            assertFailure(service.register(USERNAME, PASSWORD, " ", "Smith"),
                    "First name", "Cannot be blank.");
            assertFailure(service.register(USERNAME, PASSWORD, "Al ice", "Smith"),
                    "First name", "Cannot contain special characters.");
            verifyNoInteractions(dao, encoder);
        }

        @Test
        void invalidLastNameIsRejected() {
            assertFailure(service.register(USERNAME, PASSWORD, "Alice", null),
                    "Last name", "Cannot be null.");
            assertFailure(service.register(USERNAME, PASSWORD, "Alice", ""),
                    "Last name", "Cannot be blank.");
            assertFailure(service.register(USERNAME, PASSWORD, "Alice", "O'Brien"),
                    "Last name", "Cannot contain special characters.");
            verifyNoInteractions(dao, encoder);
        }

        @Test
        void validationOrderIsUsernamePasswordFirstNameLastName() {
            assertEquals("Username",
                    service.register(null, null, null, null).subject());
            assertEquals("Password",
                    service.register(USERNAME, null, null, null).subject());
            assertEquals("First name",
                    service.register(USERNAME, PASSWORD, null, null).subject());
            assertEquals("Last name",
                    service.register(USERNAME, PASSWORD, "Alice", null).subject());
        }

        @Test
        void nonAsciiLettersAreCurrentlyRejected() {
            // documents current behaviour: \W without UNICODE_CHARACTER_CLASS rejects
            // "José", "Zoë", ...
            assertFailure(service.register(USERNAME, PASSWORD, "José", "Smith"),
                    "First name", "Cannot contain special characters.");
        }
    }

    @Nested
    @DisplayName("register: behaviour")
    class RegisterBehaviour {

        @Test
        void existingUsernameIsRejectedWithoutInsertingOrHashing() {
            when(dao.getByUsername(USERNAME)).thenReturn(storedUser(UserLevel.CUSTOMER));

            ServiceResult result = service.register(USERNAME, PASSWORD, "Alice", "Smith");

            assertFailure(result, "Username", "Already exists.");
            verify(dao, never()).insert(any());
            verify(encoder, never()).encode(any());
        }

        @Test
        void successfulRegistrationReturnsSuccessResult() {
            stubFreshRegistration();

            ServiceResult result = service.register(USERNAME, PASSWORD, "Alice", "Smith");

            assertResult(result, true, "Registration", "Successfully registered. Please login.");
        }

        @Test
        void newUserIsInsertedUnauthorizedWithPlaceholderId() {
            stubFreshRegistration();

            service.register(USERNAME, PASSWORD, "Alice", "Smith");

            User inserted = captureInsertedUser();
            assertEquals(-1, inserted.id());
            assertEquals(USERNAME, inserted.username());
            assertEquals(UserLevel.UNAUTHORIZED, inserted.level());
        }

        @Test
        void newUserCannotSelfRegisterAsCustomerOrEmployee() {
            stubFreshRegistration();

            service.register(USERNAME, PASSWORD, "Alice", "Smith");

            UserLevel level = captureInsertedUser().level();
            assertNotEquals(UserLevel.CUSTOMER, level);
            assertNotEquals(UserLevel.EMPLOYEE, level);
        }

        @Test
        void passwordIsEncodedBeforeBeingStored() {
            stubFreshRegistration();

            service.register(USERNAME, PASSWORD, "Alice", "Smith");

            verify(encoder).encode(PASSWORD);
            User inserted = captureInsertedUser();
            assertEquals(ENCODED, inserted.password());
            assertNotEquals(PASSWORD, inserted.password());
        }

        @Test
        void storedPasswordIsAHashThatMatchesTheRawPassword() {
            PasswordEncoder real = PasswordEncoderFactories.createDelegatingPasswordEncoder();
            AuthService realService = new AuthService(dao, session, real);
            stubFreshRegistration();

            realService.register(USERNAME, PASSWORD, "Alice", "Smith");

            String stored = captureInsertedUser().password();
            assertNotEquals(PASSWORD, stored);
            assertTrue(real.matches(PASSWORD, stored));
            assertFalse(real.matches("wrong password", stored));
        }

        @Test
        void namesAreNormalizedToCapitalizedLowercase() {
            stubFreshRegistration();

            service.register(USERNAME, PASSWORD, "aLICE", "SMITH");

            User inserted = captureInsertedUser();
            assertEquals("Alice", inserted.fname());
            assertEquals("Smith", inserted.lname());
        }

        @Test
        void singleLetterNamesAreNormalized() {
            stubFreshRegistration();

            service.register(USERNAME, PASSWORD, "a", "b");

            User inserted = captureInsertedUser();
            assertEquals("A", inserted.fname());
            assertEquals("B", inserted.lname());
        }

        @Test
        void internalCapitalsAreFlattened() {
            // documents current behaviour: "McDonald" becomes "Mcdonald"
            stubFreshRegistration();

            service.register(USERNAME, PASSWORD, "Ronald", "McDonald");

            assertEquals("Mcdonald", captureInsertedUser().lname());
        }

        @Test
        void usernameIsStoredAsGiven() {
            when(dao.getByUsername("Alice_01")).thenReturn(null, storedUser(UserLevel.UNAUTHORIZED));
            when(dao.insert(any(User.class))).thenReturn(true);

            service.register("Alice_01", PASSWORD, "Alice", "Smith");

            assertEquals("Alice_01", captureInsertedUser().username());
        }

        @Test
        void userIsLookedUpBeforeAndAfterTheInsert() {
            stubFreshRegistration();

            service.register(USERNAME, PASSWORD, "Alice", "Smith");

            InOrder order = inOrder(dao);
            order.verify(dao).getByUsername(USERNAME);
            order.verify(dao).insert(any(User.class));
            order.verify(dao).getByUsername(USERNAME);
        }

        @Test
        void registrationFailsWhenUserCannotBeFoundAfterInsert() {
            when(dao.getByUsername(USERNAME)).thenReturn(null);
            when(dao.insert(any(User.class))).thenReturn(false);

            ServiceResult result = service.register(USERNAME, PASSWORD, "Alice", "Smith");

            assertFailure(result, "Registration", "An unknown error occurred.");
        }

        @Test
        void registrationDoesNotTouchTheSession() {
            stubFreshRegistration();

            service.register(USERNAME, PASSWORD, "Alice", "Smith");

            verify(session, never()).setUserData(any());
            verify(session, never()).setID(anyInt());
            verify(session, never()).setLevel(any());
        }

        @Test
        void daoExceptionOnLookupPropagatesToCaller() {
            when(dao.getByUsername(USERNAME)).thenThrow(new RuntimeException("db down"));

            assertThrows(RuntimeException.class,
                    () -> service.register(USERNAME, PASSWORD, "Alice", "Smith"));
            verify(dao, never()).insert(any());
        }

        @Test
        void daoExceptionOnInsertPropagatesToCaller() {
            when(dao.getByUsername(USERNAME)).thenReturn(null);
            when(dao.insert(any(User.class))).thenThrow(new RuntimeException("db down"));

            assertThrows(RuntimeException.class,
                    () -> service.register(USERNAME, PASSWORD, "Alice", "Smith"));
        }
    }

    // ------------------------------------------------------------------- login

    @Nested
    @DisplayName("login")
    class Login {

        private void stubValidCredentials(UserLevel level) {
            when(dao.getByUsername(USERNAME)).thenReturn(storedUser(level));
            when(encoder.matches(PASSWORD, HASH)).thenReturn(true);
        }

        @Test
        void nullUsernameIsRejectedBeforeAnyLookup() {
            assertFailure(service.login(null, PASSWORD), "Username", "Cannot be null.");
            verifyNoInteractions(dao, encoder, session);
        }

        @Test
        void blankUsernameIsRejectedBeforeAnyLookup() {
            assertFailure(service.login("  ", PASSWORD), "Username", "Cannot be blank.");
            verifyNoInteractions(dao, encoder, session);
        }

        @Test
        void usernameWithSpecialCharactersIsRejectedBeforeAnyLookup() {
            for (String bad : SPECIAL_CHAR_TEXTS) {
                assertFailure(service.login(bad, PASSWORD),
                        "Username", "Cannot contain special characters.");
            }
            verifyNoInteractions(dao, encoder, session);
        }

        @Test
        void nullPasswordIsRejectedBeforeAnyLookup() {
            assertFailure(service.login(USERNAME, null), "Password", "Cannot be null.");
            verifyNoInteractions(dao, encoder, session);
        }

        @Test
        void blankPasswordIsRejectedBeforeAnyLookup() {
            assertFailure(service.login(USERNAME, "   "), "Password", "Cannot be blank.");
            verifyNoInteractions(dao, encoder, session);
        }

        @Test
        void usernameIsValidatedBeforePassword() {
            assertEquals("Username", service.login(null, null).subject());
        }

        @Test
        void validCredentialsReturnWelcomeResult() {
            stubValidCredentials(UserLevel.CUSTOMER);

            ServiceResult result = service.login(USERNAME, PASSWORD);

            assertResult(result, true, "Login", "Welcome, alice!");
        }

        @Test
        void passwordIsCheckedAgainstTheStoredHash() {
            stubValidCredentials(UserLevel.CUSTOMER);

            service.login(USERNAME, PASSWORD);

            verify(encoder).matches(PASSWORD, HASH);
        }

        @Test
        void successfulLoginPopulatesTheSession() {
            stubValidCredentials(UserLevel.CUSTOMER);

            service.login(USERNAME, PASSWORD);

            ArgumentCaptor<UserData> captor = ArgumentCaptor.forClass(UserData.class);
            verify(session).setUserData(captor.capture());
            UserData stored = captor.getValue();
            assertEquals(USERNAME, stored.username());
            assertEquals(HASH, stored.password());
            assertEquals("Alice", stored.fname());
            assertEquals("Smith", stored.lname());
            verify(session).setID(USER_ID);
            verify(session).setLevel(UserLevel.CUSTOMER);
        }

        @Test
        void sessionReceivesTheUsersActualRoleForEveryLevel() {
            for (UserLevel level : UserLevel.values()) {
                stubValidCredentials(level);

                service.login(USERNAME, PASSWORD);

                verify(session).setLevel(level);
            }
        }

        @Test
        void unknownUserIsRejectedWithGenericMessage() {
            when(dao.getByUsername(USERNAME)).thenReturn(null);

            ServiceResult result = service.login(USERNAME, PASSWORD);

            assertFailure(result, "Login", "Incorrect username or password.");
            verify(encoder, never()).matches(any(), any());
            verify(session, never()).setUserData(any());
            verify(session, never()).setID(anyInt());
            verify(session, never()).setLevel(any());
        }

        @Test
        void wrongPasswordIsRejectedWithGenericMessage() {
            when(dao.getByUsername(USERNAME)).thenReturn(storedUser(UserLevel.CUSTOMER));
            when(encoder.matches("wrong", HASH)).thenReturn(false);

            ServiceResult result = service.login(USERNAME, "wrong");

            assertFailure(result, "Login", "Incorrect username or password.");
            verify(session, never()).setUserData(any());
            verify(session, never()).setID(anyInt());
            verify(session, never()).setLevel(any());
        }

        @Test
        void unknownUserAndWrongPasswordAreIndistinguishable() {
            when(dao.getByUsername("ghost")).thenReturn(null);
            when(dao.getByUsername(USERNAME)).thenReturn(storedUser(UserLevel.CUSTOMER));
            when(encoder.matches("wrong", HASH)).thenReturn(false);

            ServiceResult unknownUser = service.login("ghost", "wrong");
            ServiceResult wrongPassword = service.login(USERNAME, "wrong");

            assertEquals(unknownUser.subject(), wrongPassword.subject());
            assertEquals(unknownUser.desc(), wrongPassword.desc());
            assertEquals(unknownUser.status(), wrongPassword.status());
        }

        @Test
        void loginWorksWithRealEncoderHashes() {
            PasswordEncoder real = PasswordEncoderFactories.createDelegatingPasswordEncoder();
            AuthService realService = new AuthService(dao, session, real);
            String realHash = real.encode(PASSWORD);
            when(dao.getByUsername(USERNAME))
                    .thenReturn(new User(USER_ID, USERNAME, realHash, "Alice", "Smith", UserLevel.CUSTOMER));

            assertTrue(realService.login(USERNAME, PASSWORD).status());
            assertFalse(realService.login(USERNAME, "wrong password").status());
        }

        @Test
        void daoExceptionOnLookupPropagatesToCaller() {
            when(dao.getByUsername(USERNAME)).thenThrow(new RuntimeException("db down"));

            assertThrows(RuntimeException.class, () -> service.login(USERNAME, PASSWORD));
            verify(session, never()).setUserData(any());
        }
    }

    // ------------------------------------------------------------ setUserData

    @Nested
    @DisplayName("setUserData")
    class SetUserData {

        @Test
        void invalidUsernameIsRejectedAndNothingIsSaved() {
            assertFailure(service.setUserData(data(null, "Alice", "Smith")),
                    "Username", "Cannot be null.");
            assertFailure(service.setUserData(data("  ", "Alice", "Smith")),
                    "Username", "Cannot be blank.");
            assertFailure(service.setUserData(data("bad name!", "Alice", "Smith")),
                    "Username", "Cannot contain special characters.");

            verifyNoInteractions(dao);
            verify(session, never()).setUserData(any());
        }

        @Test
        void invalidFirstNameIsRejectedAndNothingIsSaved() {
            assertFailure(service.setUserData(data(USERNAME, null, "Smith")),
                    "First name", "Cannot be null.");
            assertFailure(service.setUserData(data(USERNAME, "", "Smith")),
                    "First name", "Cannot be blank.");
            assertFailure(service.setUserData(data(USERNAME, "Al-ice", "Smith")),
                    "First name", "Cannot contain special characters.");

            verifyNoInteractions(dao);
            verify(session, never()).setUserData(any());
        }

        @Test
        void invalidLastNameIsRejectedAndNothingIsSaved() {
            assertFailure(service.setUserData(data(USERNAME, "Alice", null)),
                    "Last name", "Cannot be null.");
            assertFailure(service.setUserData(data(USERNAME, "Alice", " ")),
                    "Last name", "Cannot be blank.");
            assertFailure(service.setUserData(data(USERNAME, "Alice", "Smith Jr")),
                    "Last name", "Cannot contain special characters.");

            verifyNoInteractions(dao);
            verify(session, never()).setUserData(any());
        }

        @Test
        void validationOrderIsUsernameFirstNameLastName() {
            assertEquals("Username", service.setUserData(data(null, null, null)).subject());
            assertEquals("First name", service.setUserData(data(USERNAME, null, null)).subject());
            assertEquals("Last name", service.setUserData(data(USERNAME, "Alice", null)).subject());
        }

        @Test
        void successfulUpdateReturnsSuccessResult() {
            when(dao.updateDataByID(eq(USER_ID), any(UserData.class))).thenReturn(true);

            ServiceResult result = service.setUserData(data("alice2", "Alice", "Smith"));

            assertResult(result, true, "Profile", "Information saved.");
        }

        @Test
        void updateTargetsTheLoggedInUsersId() {
            when(dao.updateDataByID(eq(USER_ID), any(UserData.class))).thenReturn(true);
            UserData submitted = data("alice2", "Alice", "Smith");

            service.setUserData(submitted);

            verify(dao).updateDataByID(USER_ID, submitted);
        }

        @Test
        void sessionIsUpdatedWithNormalizedNames() {
            when(dao.updateDataByID(eq(USER_ID), any(UserData.class))).thenReturn(true);

            service.setUserData(data("alice2", "aLICE", "SMITH"));

            ArgumentCaptor<UserData> captor = ArgumentCaptor.forClass(UserData.class);
            verify(session).setUserData(captor.capture());
            assertEquals("alice2", captor.getValue().username());
            assertEquals("Alice", captor.getValue().fname());
            assertEquals("Smith", captor.getValue().lname());
        }

        @Test
        void passwordInSubmittedDataIsIgnoredAndSessionPasswordIsKept() {
            when(dao.updateDataByID(eq(USER_ID), any(UserData.class))).thenReturn(true);
            UserData submitted = new UserData("alice2", "attacker-chosen", "Alice", "Smith");

            service.setUserData(submitted);

            ArgumentCaptor<UserData> captor = ArgumentCaptor.forClass(UserData.class);
            verify(session).setUserData(captor.capture());
            assertEquals(HASH, captor.getValue().password());
        }

        @Test
        void failedDaoUpdateReturnsFailureAndLeavesSessionUntouched() {
            when(dao.updateDataByID(eq(USER_ID), any(UserData.class))).thenReturn(false);

            ServiceResult result = service.setUserData(data("alice2", "Alice", "Smith"));

            assertFailure(result, "Profile",
                    "An unknown error occured while trying to save your information. Please try again later.");
            verify(session, never()).setUserData(any());
        }

        @Test
        void daoExceptionPropagatesAndSessionIsUntouched() {
            when(dao.updateDataByID(eq(USER_ID), any(UserData.class)))
                    .thenThrow(new RuntimeException("db down"));

            assertThrows(RuntimeException.class,
                    () -> service.setUserData(data("alice2", "Alice", "Smith")));
            verify(session, never()).setUserData(any());
        }

        @Test
        @Disabled("Documents suspected bug: the DAO receives the raw submitted names (e.g. 'aLICE') while "
                + "the session and register() use the normalized form ('Alice'), so the database and the "
                + "session disagree after a profile edit")
        void databaseReceivesNormalizedNames() {
            when(dao.updateDataByID(eq(USER_ID), any(UserData.class))).thenReturn(true);

            service.setUserData(data("alice2", "aLICE", "SMITH"));

            ArgumentCaptor<UserData> captor = ArgumentCaptor.forClass(UserData.class);
            verify(dao).updateDataByID(eq(USER_ID), captor.capture());
            assertEquals("Alice", captor.getValue().fname());
            assertEquals("Smith", captor.getValue().lname());
        }

        @Test
        @Disabled("Documents suspected bug: setUserData(null) throws NullPointerException "
                + "instead of returning a failure result")
        void nullDataReturnsFailureResult() {
            ServiceResult result = service.setUserData(null);

            assertFalse(result.status());
        }

        @Test
        @Disabled("Documents suspected gap: setUserData never checks that anyone is logged in, so it "
                + "writes to whatever id the session holds. Assumes isAuthorized() is false when no one "
                + "(or only a pending UNAUTHORIZED user) is logged in")
        void profileCannotBeUpdatedWithoutAnAuthorizedSession() {
            when(session.isAuthorized()).thenReturn(false);

            ServiceResult result = service.setUserData(data("alice2", "Alice", "Smith"));

            assertFalse(result.status());
            verifyNoInteractions(dao);
        }
    }

    // ------------------------------------------------------------- delegation

    @Nested
    @DisplayName("session delegation")
    class SessionDelegation {

        @Test
        void isAuthorizedReflectsTheSession() {
            when(session.isAuthorized()).thenReturn(true);
            assertTrue(service.isAuthorized());

            when(session.isAuthorized()).thenReturn(false);
            assertFalse(service.isAuthorized());
        }

        @Test
        void getUserDataReturnsTheSessionsData() {
            UserData current = new UserData(USERNAME, HASH, "Alice", "Smith");
            when(session.userData()).thenReturn(current);

            assertSame(current, service.getUserData());
        }
    }
}