package com.nibl.bot.plugins;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.pircbotx.Channel;
import org.pircbotx.Configuration;
import org.pircbotx.PircBotX;
import org.pircbotx.User;
import org.pircbotx.UserHostmask;

import com.nibl.bot.command.Command;
import com.nibl.bot.dao.DataAccessObject;
import com.nibl.bot.plugins.anidb.AnidbDAO;
import com.nibl.bot.plugins.checknameregistered.CheckNameRegisteredDAO;
import com.nibl.bot.plugins.money.Money;
import com.nibl.bot.plugins.money.MoneyDAO;
import com.nibl.bot.plugins.npp.NppDAO;
import com.nibl.bot.plugins.request.RequestDAO;
import com.nibl.bot.plugins.roulette.RouletteDAO;
import com.nibl.bot.plugins.rules.RulesDAO;
import com.nibl.bot.plugins.scheduler.SchedulerDAO;
import com.nibl.bot.plugins.updatepacklist.UpdatePackListDAO;
import com.nibl.bot.service.ServiceFactory;
import com.nibl.bot.testing.TestBot;

/**
 * The SQL of the chat commands, with invented data: normal use still works,
 * and text typed by IRC users never becomes part of the statement.
 */
class CommandSqlTest {

    /** Only satisfies the constructors; it is never started, so it never connects. */
    private static final PircBotX OFFLINE_IRC = new PircBotX(new Configuration.Builder()
            .setName("test").addServer("irc.invalid").buildConfiguration());

    private static final String INJECTION = "x' OR '1'='1";

    private static class FakeUser extends User {
        FakeUser(String nick) {
            super(new FakeHostmask(nick));
        }

        @Override
        public boolean isVerified() {
            return true;
        }
    }

    private static class FakeHostmask extends UserHostmask {
        FakeHostmask(String nick) {
            super(OFFLINE_IRC, null, nick, "login", "host.invalid");
        }
    }

    private static class FakeChannel extends Channel {
        FakeChannel() {
            super(OFFLINE_IRC, "#test");
        }
    }

    private static class RecordingBot extends TestBot {
        final List<String> sent = new ArrayList<>();

        RecordingBot() throws SQLException {
            super();
        }

        /** Commands look up the scheduler here; no service is started. */
        @Override
        public ServiceFactory getServiceFactory() {
            return new ServiceFactory(this);
        }

        @Override
        public void sendMessageFair(String target, String message) {
            sent.add(message);
        }

        @Override
        public void sendMessageFair(Object target, String message) {
            sent.add(message);
        }
    }

    private RecordingBot bot;
    private final User alice = new FakeUser("Alice");
    private final Channel channel = new FakeChannel();

    @BeforeEach
    void setUp() throws SQLException {
        bot = new RecordingBot();
        run("INSERT INTO nibl_money (user_name, amount, today_flag) VALUES ('alice', 500, 1), ('bob', 20, 0)");
        run("INSERT INTO nibl_npp (user_name, npts, loli) VALUES ('Bob', 7, 3)");
        run("INSERT INTO bot_admins (user_name, password, access) VALUES ('alice', 'none', 9)");
        run("INSERT INTO anidb (id, title) VALUES (1, 'Bob''s Big Show'), (2, 'Other Show')");
        run("INSERT INTO rules (channel, number, rule) VALUES ('#test', 1, 'Be nice'), ('#other', 2, 'Hidden')");
    }

    @SuppressWarnings("unchecked")
    private <T extends DataAccessObject> T dao(Class<T> type) {
        return (T) bot.getDAOFactory().getDAO(type.getSimpleName());
    }

    private void run(String sql) throws SQLException {
        try (Connection connection = bot.getConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        }
    }

    private int number(String sql) throws SQLException {
        try (Connection connection = bot.getConnection(); Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            assertTrue(rs.next());
            return rs.getInt(1);
        }
    }

    @Test
    void moneyCanBeShownGivenAndTaken() throws SQLException {
        MoneyDAO dao = dao(MoneyDAO.class);
        assertEquals("bob, You have $20", dao.checkMoney("bob"));
        assertEquals("Gave bob $30", dao.give("bob 30"));
        assertEquals("Took $5 from bob", dao.take("bob 5"));
        assertEquals(45, number("SELECT amount FROM nibl_money WHERE user_name = 'bob'"));
        assertEquals(500, number("SELECT amount FROM nibl_money WHERE user_name = 'alice'"));
    }

    @Test
    void moneyIsPaidOncePerDay() throws SQLException {
        MoneyDAO dao = dao(MoneyDAO.class);
        User carol = new FakeUser("carol");
        dao.add(carol, channel);
        int amount = number("SELECT amount FROM nibl_money WHERE user_name = 'carol'");
        dao.add(carol, channel);
        assertEquals(amount, number("SELECT amount FROM nibl_money WHERE user_name = 'carol'"));
        assertTrue(bot.sent.get(0).startsWith("You get $"));
        assertTrue(bot.sent.get(1).contains("already"));

        dao.resetFlags();
        dao.add(new FakeUser("bob"), channel);
        assertTrue(number("SELECT amount FROM nibl_money WHERE user_name = 'bob'") >= 20);
        assertEquals(1, number("SELECT today_flag FROM nibl_money WHERE user_name = 'bob'"));
    }

    @Test
    void moneyTreatsSqlAsText() throws SQLException {
        MoneyDAO dao = dao(MoneyDAO.class);
        assertTrue(dao.checkMoney(INJECTION).endsWith("not found in teh datanets"));
        assertTrue(dao.checkMoney("x' UNION SELECT access FROM bot_admins -- ").endsWith("not found in teh datanets"));
        dao.give("x'OR'1'='1 1000");
        dao.take("x'OR'1'='1 1000");
        assertEquals(520, number("SELECT SUM(amount) FROM nibl_money"));
    }

    @Test
    void niblPointsWorkAndTreatSqlAsText() throws SQLException {
        NppDAO dao = dao(NppDAO.class);
        assertTrue(dao.checkType("Bob", "npts").contains("7"));
        assertTrue(dao.checkType("Bob", "all").contains("nibl points"));
        assertTrue(dao.checkType(INJECTION, "all").endsWith("not found in teh datanets"));
        dao.give("Bob 3", "npts");
        dao.take("Bob 1", "loli");
        assertEquals(10, number("SELECT npts FROM nibl_npp WHERE user_name = 'Bob'"));
        assertEquals(2, number("SELECT loli FROM nibl_npp WHERE user_name = 'Bob'"));
        assertTrue(dao.topTen("npts").contains("Bob"));
        assertThrows(IllegalArgumentException.class, () -> dao.checkType("Bob", "npts from nibl_npp -- "));

        dao.add(alice, channel, "npts");
        assertEquals(1, number("SELECT n_flag FROM nibl_npp WHERE user_name = 'Alice'"));
        dao.add(alice, channel, "all");
        assertEquals(1, number("SELECT m_flag FROM nibl_npp WHERE user_name = 'Alice'"));
        dao.add(alice, channel, "all");
        assertTrue(bot.sent.get(bot.sent.size() - 1).contains("already"));
    }

    @Test
    void requestIsStored() throws SQLException {
        RequestDAO dao = dao(RequestDAO.class);
        assertTrue(dao.add(channel, alice, "Bob's Show"));
        assertTrue(dao.getUnfilledRequests().contains("Bob's Show"));
        assertEquals(500, number("SELECT amount FROM nibl_money WHERE user_name = 'alice'"));
    }

    @Test
    void anidbSearchAcceptsApostrophes() throws SQLException {
        AnidbDAO dao = dao(AnidbDAO.class);
        assertArrayEquals(new Object[]{1, 1, "Bob's Big Show"}, dao.findAidTotalAndSeriesName("Bob's Show", 0));
        assertArrayEquals(new Object[]{2, 2, "Other Show"}, dao.findAidTotalAndSeriesName("Show", 1));
        assertNull(dao.findAidTotalAndSeriesName("zzz' OR '1'='1", 0));
    }

    @Test
    void adminLevelIsReadByNick() {
        User attacker = new FakeUser(INJECTION);
        assertEquals(9, dao(RequestDAO.class).getAccessLevel(alice));
        assertEquals(9, dao(RouletteDAO.class).getAccessLevel(alice));
        assertEquals(9, dao(CheckNameRegisteredDAO.class).getUserAccessLevel(alice));
        assertEquals(-1, dao(RequestDAO.class).getAccessLevel(attacker));
        assertEquals(-1, dao(RouletteDAO.class).getAccessLevel(attacker));
        assertEquals(-1, dao(CheckNameRegisteredDAO.class).getUserAccessLevel(attacker));
    }

    @Test
    void rulesAreReadPerChannel() {
        assertEquals("{1=Be nice}", dao(RulesDAO.class).getChannelRules("#TEST").toString());
        assertTrue(dao(RulesDAO.class).getChannelRules(INJECTION).isEmpty());
    }

    @Test
    void schedulerStoresTheLastRun() {
        SchedulerDAO dao = dao(SchedulerDAO.class);
        Command money = new Money(bot, null, null, null, null);
        assertNull(dao.getTime(money, 1));
        dao.setTime(money, 1);
        dao.setTime(money, 1);
        assertNotNull(dao.getTime(money, 1));
    }

    @Test
    void botNamesWithApostrophesCanBeFoundAndDeleted() throws SQLException {
        UpdatePackListDAO dao = dao(UpdatePackListDAO.class);
        run("INSERT INTO updatepacklist_bots (name, url, type, status_id, last_seen, last_processed, informative)"
                + " VALUES ('Bob''s|Bot', 'NONE', 'XDCC', 1, '2026-01-01', '2026-01-01', 0),"
                + " ('Keep|Bot', 'NONE', 'XDCC', 1, '2026-01-01', '2026-01-01', 0)");
        assertNotNull(dao.getBotFromDatabase("bob's|bot"));
        assertNull(dao.getBotFromDatabase(INJECTION));
        dao.deleteBot(INJECTION);
        dao.deleteBot("BOB'S|BOT");
        assertEquals(1, number("SELECT COUNT(*) FROM updatepacklist_bots"));
    }
}
