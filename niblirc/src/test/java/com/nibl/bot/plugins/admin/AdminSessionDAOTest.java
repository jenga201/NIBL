package com.nibl.bot.plugins.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.nibl.bot.testing.TestBot;

/** Admin accounts against the in-memory H2 database, with invented users. */
class AdminSessionDAOTest {

    /** MD5 of "password", as written by older versions. */
    private static final String LEGACY_HASH = "5f4dcc3b5aa765d61d8327deb882cf99";

    private TestBot bot;
    private AdminSessionDAO dao;

    @BeforeEach
    void setUp() throws SQLException {
        bot = new TestBot();
        dao = (AdminSessionDAO) bot.getDAOFactory().getDAO("AdminSessionDAO");
        try (Connection connection = bot.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO bot_admins (user_name, password, access) VALUES ('olduser', ?, 9)")) {
            statement.setString(1, LEGACY_HASH);
            statement.executeUpdate();
        }
    }

    private String storedHash(String userName) throws SQLException {
        try (Connection connection = bot.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT password FROM bot_admins WHERE user_name = ?")) {
            statement.setString(1, userName);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    @Test
    void newAdminGetsASaltedHashAndCanLogIn() throws SQLException {
        assertEquals("Added alice with access level 10", dao.addAdmin("Alice s3cret 10"));
        dao.addAdmin("bob s3cret 3");

        assertTrue(storedHash("alice").startsWith("pbkdf2-sha256$"));
        assertNotEquals(storedHash("alice"), storedHash("bob"), "equal passwords must not give equal hashes");
        assertTrue(dao.authorizeUser("ALICE", "s3cret"));
        assertFalse(dao.authorizeUser("alice", "wrong"));
        assertFalse(dao.authorizeUser("nobody", "s3cret"));
        assertFalse(dao.mustChangePassword("alice"));
        assertEquals(10, dao.getAccessLevel("alice"));
        assertTrue(bot.getBotUsers().containsKey("alice"));
    }

    @Test
    void addingAnExistingAdminReplacesPasswordAndLevel() {
        dao.addAdmin("alice first 3");
        dao.addAdmin("alice second 8");
        assertFalse(dao.authorizeUser("alice", "first"));
        assertTrue(dao.authorizeUser("alice", "second"));
        assertEquals(8, dao.getAccessLevel("alice"));
    }

    @Test
    void invalidAddUserIsRefused() throws SQLException {
        for (String info : new String[]{"", "alice", "alice pw", "alice pw 11", "alice pw x", "alice pw 3 4"}) {
            assertTrue(dao.addAdmin(info).startsWith("Usage"), info);
        }
        assertEquals(null, storedHash("alice"));
    }

    @Test
    void oldMd5AccountCanLogInButMustChooseANewPassword() throws SQLException {
        assertTrue(dao.authorizeUser("OldUser", "password"));
        assertFalse(dao.authorizeUser("olduser", LEGACY_HASH));
        assertTrue(dao.mustChangePassword("olduser"));

        dao.changePass("password", "olduser");
        assertTrue(dao.mustChangePassword("olduser"), "the old password must not be accepted again");

        assertEquals("Updated OldUser with new password", dao.changePass("a new one", "OldUser"));
        assertFalse(dao.mustChangePassword("olduser"));
        assertFalse(dao.authorizeUser("olduser", "password"));
        assertTrue(dao.authorizeUser("olduser", "a new one"));
        assertTrue(storedHash("olduser").startsWith("pbkdf2-sha256$"));
    }

    @Test
    void sqlInInputIsTreatedAsText() throws SQLException {
        String injection = "x') OR 1=1 -- ";
        assertFalse(dao.authorizeUser("olduser", injection));
        assertFalse(dao.authorizeUser("' OR '1'='1", "password"));
        assertEquals(-1, dao.getAccessLevel("' OR '1'='1"));

        dao.changePass("p'); DELETE FROM bot_admins; -- ", "olduser");
        assertTrue(dao.authorizeUser("olduser", "p'); DELETE FROM bot_admins; -- "));

        dao.delAdmin("x' OR '1'='1");
        assertTrue(storedHash("olduser") != null);
    }

    @Test
    void delAdminRemovesUsersButNotTheOwners() throws SQLException {
        dao.addAdmin("jenga pw 10");
        assertEquals("Deleted olduser", dao.delAdmin("OldUser"));
        assertEquals("Unknown user: jenga", dao.delAdmin("jenga"));
        assertEquals(null, storedHash("olduser"));
        assertTrue(storedHash("jenga") != null);
    }

    @Test
    void logLevelIsStored() {
        assertEquals("Updated log level to 2", dao.setAdminLogLevel("2", "OldUser"));
        assertEquals(2, bot.getBotUsers().get("olduser").getLogLevel());
    }

    @Test
    void passwordsAreHiddenInTheLog() {
        assertEquals("password <hidden>", AdminSession.maskPasswords("password my new pass"));
        assertEquals("AddUser bob <hidden> 3", AdminSession.maskPasswords("AddUser bob s3cret 3"));
        assertEquals("deluser bob", AdminSession.maskPasswords("deluser bob"));
    }
}
