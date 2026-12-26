package com.nibl.bot.plugins.admin;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedList;

import com.nibl.bot.Bot;
import com.nibl.bot.dao.DataAccessObject;

public class AdminSessionDAO extends DataAccessObject {

    public AdminSessionDAO(Bot myBot) {
        super(myBot);
        updateCurrentBotUsers();
    }

    @Override
    public void createTables() {
        if (!tableExists("bot_admins")) {
            try (Connection connection = getConnection();
                 Statement statement = connection.createStatement()) {
                statement.execute("CREATE TABLE IF NOT EXISTS `bot_admins` (`user_name` varchar(30) NOT NULL,`password` varchar(255) NOT NULL,`access` smallint unsigned NOT NULL, PRIMARY KEY  (`user_name`)) ENGINE=InnoDB;");
            } catch (SQLException e) {
                _myBot.getLogger().error("createTables", e);
            }
            _myBot.getLogger().info("Tables Created for Admin Users");
        }
    }

    @Override
    public void dropTables() {
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE IF EXISTS bot_admins;");
        } catch (SQLException e) {
            _myBot.getLogger().error("dropTables", e);
        }
    }

    /** @param info "user password level" */
    public String addAdmin(String info) {
        String[] parts = info.trim().split("\\s+");
        if (parts.length != 3 || !parts[2].matches("\\d|10")) {
            return "Usage: adduser [user] [pw] [level 0-10]";
        }
        String userName = parts[0].toLowerCase();
        int access = Integer.parseInt(parts[2]);
        String hash = PasswordHasher.hash(parts[1]);
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "insert into bot_admins (user_name, password, access) values (?, ?, ?)"
                             + " on duplicate key update password = ?, access = ?")) {
            statement.setString(1, userName);
            statement.setString(2, hash);
            statement.setInt(3, access);
            statement.setString(4, hash);
            statement.setInt(5, access);
            statement.executeUpdate();
        } catch (SQLException e) {
            _myBot.getLogger().error("addAdmin", e);
            return "Could not add " + userName;
        }
        updateCurrentBotUsers();
        return "Added " + userName + " with access level " + access;
    }

    public String delAdmin(String user) {
        String userName = user.trim().toLowerCase();
        int affectedRows;
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "delete from bot_admins where user_name = ? and user_name not in ('jenga', 'sirus')")) {
            statement.setString(1, userName);
            affectedRows = statement.executeUpdate();
        } catch (SQLException e) {
            _myBot.getLogger().error("delAdmin", e);
            return "Could not delete " + userName;
        }
        updateCurrentBotUsers();
        return (affectedRows == 1 ? "Deleted " : "Unknown user: ") + userName;
    }

    public String setAdminLogLevel(String loglevel, String username) {
        try {
            int logLevel = Integer.parseInt(loglevel);
            if (!(logLevel == 0 || logLevel == 1 || logLevel == 2 || logLevel == 3)) {
                return "Log level " + loglevel + " is not valid.  Must be either 0, 1, 2, or 3!";
            }
        } catch (Exception e) {
            return "Log level must be either 0, 1, 2, or 3!";
        }

        int affectedRows;
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "update bot_admins set loglevel = ? where user_name = ?")) {
            statement.setInt(1, Integer.parseInt(loglevel));
            statement.setString(2, username.toLowerCase());
            affectedRows = statement.executeUpdate();
        } catch (SQLException e) {
            _myBot.getLogger().error("setAdminLogLevel", e);
            return "Could not update the log level";
        }
        updateCurrentBotUsers();
        return affectedRows == 1 ? "Updated log level to " + loglevel : "Unknown user: " + username;
    }

    public String changePass(String pw, String username) {
        String userName = username.toLowerCase();
        if (pw.isBlank()) {
            return "The new password is empty";
        }
        String current = getPasswordHash(userName);
        if (current == null) {
            return "Unknown user: " + username;
        }
        if (PasswordHasher.verify(pw, current)) {
            return "The new password must differ from the current one";
        }
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "update bot_admins set password = ? where user_name = ?")) {
            statement.setString(1, PasswordHasher.hash(pw));
            statement.setString(2, userName);
            statement.executeUpdate();
        } catch (SQLException e) {
            _myBot.getLogger().error("changePass", e);
            return "Could not change the password";
        }
        return "Updated " + username + " with new password";
    }

    public void updateCurrentBotUsers() {
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            ResultSet rs = statement.executeQuery("select user_name, access, loglevel from bot_admins");
            LinkedList<BotUser> admins = new LinkedList<BotUser>();
            while (rs.next()) {
                BotUser admin = new BotUser();
                admin.setUserName(rs.getString("user_name"));
                admin.setAccessLevel(rs.getInt("access"));
                admin.setLogLevel(rs.getInt("loglevel"));
                admins.add(admin);
            }
            _myBot.setBotAdmins(admins);
        } catch (SQLException e) {
            _myBot.getLogger().error("Error getting current admins", e);
        }
    }

    public int getAccessLevel(String nick) {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement("select access from bot_admins where user_name = ?")) {
            statement.setString(1, nick.toLowerCase());
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            _myBot.getLogger().error("getAccessLevel", e);
        }
        return -1;
    }

    public boolean authorizeUser(String nick, String password) {
        String stored = getPasswordHash(nick);
        return stored != null && PasswordHasher.verify(password, stored);
    }

    /**
     * True while the account still has an unsalted MD5 hash. Such a hash gives
     * no real protection, so the owner has to choose a new password.
     */
    public boolean mustChangePassword(String nick) {
        String stored = getPasswordHash(nick);
        return stored == null || PasswordHasher.isLegacy(stored);
    }

    private String getPasswordHash(String nick) {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement("select password from bot_admins where user_name = ?")) {
            statement.setString(1, nick.toLowerCase());
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return rs.getString(1);
                }
            }
        } catch (SQLException e) {
            _myBot.getLogger().error("getPasswordHash", e);
        }
        return null;
    }

}
