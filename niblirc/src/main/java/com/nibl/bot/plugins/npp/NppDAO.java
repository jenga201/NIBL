package com.nibl.bot.plugins.npp;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Random;
import java.util.Set;

import org.pircbotx.Channel;
import org.pircbotx.Colors;
import org.pircbotx.User;

import com.nibl.bot.Bot;
import com.nibl.bot.dao.DataAccessObject;

public class NppDAO extends DataAccessObject {

    /** Column names cannot be SQL parameters, so only these are accepted. */
    private static final Set<String> COLUMNS = Set.of("npts", "loli", "shta", "trap", "moeh", "cows", "peng");

    public NppDAO(Bot myBot) {
        super(myBot);
    }

    @Override
    public void createTables() {
        if (!tableExists("nibl_npp")) {
            try (Connection connection = getConnection();
                 Statement statement = connection.createStatement()) {
                statement.execute("CREATE TABLE IF NOT EXISTS `nibl_npp` (`user_name` varchar(30) NOT NULL, `npts` INT(11) DEFAULT 0 NOT NULL, `loli` int(11) DEFAULT 0 NOT NULL, `shta` int(11) DEFAULT 0 NOT NULL, `trap` int(11) DEFAULT 0 NOT NULL, `moeh` int(11) DEFAULT 0 NOT NULL, `cows` int(11) DEFAULT 0 NOT NULL, `peng` int(11) DEFAULT 0 NOT NULL, `n_flag` BOOL DEFAULT 0 NOT NULL, `l_flag` BOOL DEFAULT 0 NOT NULL, `s_flag` BOOL DEFAULT 0 NOT NULL, `t_flag` BOOL DEFAULT 0 NOT NULL, `m_flag` BOOL DEFAULT 0 NOT NULL, PRIMARY KEY  (`user_name`)) ENGINE=InnoDB;");
            } catch (SQLException e) {
                _myBot.getLogger().error("createTables", e);
            }
        }
    }

    @Override
    public void dropTables() {
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE IF EXISTS nibl_npp;");
        } catch (SQLException e) {
            _myBot.getLogger().error("dropTables", e);
        }
    }

    /**
     * This method will attempt to give a user money if a 24 hour period has
     * passed
     */
    public void add(User user, Channel channel, String type) {
        try (Connection connection = getConnection()) {
            if (!type.equalsIgnoreCase("all")) {
                String column = column(type);
                String flagColumn = column.charAt(0) + "_flag";
                PreparedStatement select = connection.prepareStatement("SELECT " + column + ", " + flagColumn + " from nibl_npp where user_name = ?");
                select.setString(1, user.getNick());
                ResultSet rs = select.executeQuery();
                int amount = 0;
                if (rs.next()) {
                    amount = rs.getInt(1);
                    if (rs.getInt(2) == 1) {
                        StringBuilder sb = new StringBuilder();
                        sb.append(Colors.OLIVE + user.getNick() + Colors.NORMAL + ", you have already recieved your ");
                        sb.append(Colors.TEAL + type + Colors.NORMAL + " today");
                        _myBot.sendMessageFair(channel, sb.toString());
                        return;
                    }
                }

                Random rand = new Random();
                int newAmount = 0;
                if (type.equals("npts")) {
                    newAmount = rand.nextInt(100);
                } else if (type.equals("loli") || type.equals("shta")) {
                    newAmount = rand.nextInt(25);
                } else {
                    newAmount = rand.nextInt(10);
                }

                try (PreparedStatement save = connection.prepareStatement("INSERT INTO nibl_npp (user_name, " + column + ", " + flagColumn
                        + ") values (?, ?, 1) ON DUPLICATE KEY UPDATE " + column + " = ?, " + flagColumn + " = 1")) {
                    save.setString(1, user.getNick());
                    save.setInt(2, amount + newAmount);
                    save.setInt(3, amount + newAmount);
                    save.executeUpdate();
                }

                StringBuilder sb = new StringBuilder();
                sb.append(Colors.OLIVE + user.getNick() + Colors.NORMAL + " obtained " + Colors.TEAL + newAmount + " ");
                sb.append(Colors.NORMAL + type + " today. " + Colors.OLIVE + user.getNick() + Colors.NORMAL);
                sb.append(" has a total of " + Colors.TEAL + (amount + newAmount) + Colors.NORMAL);
                sb.append(" " + type + " .");
                _myBot.sendMessageFair(channel, sb.toString());
            } else {
                // all
                int[] flag = new int[5];
                int[] value = new int[7];
                boolean allSet = true;
                PreparedStatement select = connection.prepareStatement("SELECT n_flag, l_flag, s_flag, t_flag, m_flag, npts, loli, shta, trap, moeh, cows, peng from nibl_npp where user_name = ?");
                select.setString(1, user.getNick());
                ResultSet rs = select.executeQuery();
                if (rs.next()) {
                    for (int i = 0; i < 5; i++) {
                        flag[i] = rs.getInt(i + 1);
                        value[i] = rs.getInt(i + 6);
                        if (flag[i] == 0)
                            allSet = false;
                    }
                    value[5] = rs.getInt(11);
                    value[6] = rs.getInt(12);
                    if (allSet) {
                        StringBuilder sb = new StringBuilder();
                        sb.append(Colors.OLIVE + user.getNick() + Colors.NORMAL + ", you have already recieved your ");
                        sb.append(Colors.TEAL + "npts, loli, shta, trap, and moeh" + Colors.NORMAL + " today");
                        _myBot.sendMessageFair(channel, sb.toString());
                        return;
                    }
                }

                int[] newVal = new int[7];
                Random rand = new Random();
                for (int i = 0; i < 5; i++) {
                    if (flag[i] == 0) {
                        newVal[i] = rand.nextInt(mapping(i));
                    }
                }

                if (10 == rand.nextInt(100)) {
                    newVal[5] = rand.nextInt(mapping(5)) + 1;
                } else {
                    newVal[5] = 0;
                }

                if (10 == rand.nextInt(1000)) {
                    newVal[6] = rand.nextInt(mapping(6)) + 1;
                } else {
                    newVal[6] = 0;
                }

                StringBuilder sb = new StringBuilder();
                sb.append("INSERT INTO nibl_npp (user_name,npts,loli,shta,trap,moeh,n_flag,l_flag,s_flag,t_flag,m_flag) values (");
                sb.append("?,");
                for (int i = 0; i < 5; i++) {
                    sb.append(value[i] + newVal[i] + ",");
                }
                sb.append("1,1,1,1,1) ON DUPLICATE KEY ");
                sb.append("UPDATE npts=" + (value[0] + newVal[0]) + ", n_flag=1,");
                sb.append("loli=" + (value[1] + newVal[1]) + ", l_flag=1,");
                sb.append("shta=" + (value[2] + newVal[2]) + ", s_flag=1,");
                sb.append("trap=" + (value[3] + newVal[3]) + ", t_flag=1,");
                sb.append("moeh=" + (value[4] + newVal[4]) + ", m_flag=1");
                if (newVal[5] != 0) {
                    sb.append(",cows=" + (value[5] + newVal[5]));
                }
                if (newVal[6] != 0) {
                    sb.append(",peng=" + (value[6] + newVal[6]));
                }
                try (PreparedStatement save = connection.prepareStatement(sb.toString())) {
                    save.setString(1, user.getNick());
                    save.executeUpdate();
                }

                sb = new StringBuilder();
                sb.append(Colors.OLIVE + user.getNick() + Colors.NORMAL + " obtained " + Colors.TEAL + newVal[0] + Colors.NORMAL + " nibl points, ");
                sb.append(Colors.TEAL + newVal[1] + Colors.NORMAL + " loli, " + Colors.TEAL + newVal[2] + Colors.NORMAL + " shota, ");
                sb.append(Colors.TEAL + newVal[3] + Colors.NORMAL + " traps, and " + Colors.TEAL + newVal[4] + Colors.NORMAL + " moehawks");

                if (newVal[5] != 0) {
                    sb.append(", " + Colors.BOLD + Colors.RED + newVal[5] + Colors.NORMAL + " cows");
                }
                if (newVal[6] != 0) {
                    if (newVal[5] != 0) {
                        sb.append(", ");
                    }
                    sb.append(Colors.BOLD + Colors.RED + newVal[6] + Colors.NORMAL + " penguins");
                }

                sb.append(" today. ");
                sb.append(Colors.OLIVE + user.getNick() + Colors.NORMAL + " has a total of " + Colors.TEAL + (value[0] + newVal[0]) + Colors.NORMAL + " nibl points, ");
                sb.append(Colors.TEAL + (value[1] + newVal[1]) + Colors.NORMAL + " loli, " + Colors.TEAL + (value[2] + newVal[2]) + Colors.NORMAL + " shota, ");
                sb.append(Colors.TEAL + (value[3] + newVal[3]) + Colors.NORMAL + " traps, " + Colors.TEAL + (value[4] + newVal[4]) + Colors.NORMAL + " moehawks, ");
                sb.append(Colors.TEAL + (value[5] + newVal[5]) + Colors.NORMAL + " cows, and " + Colors.TEAL + (value[6] + newVal[6]) + Colors.NORMAL + " penguins.");
                _myBot.sendMessageFair(channel, sb.toString());
            }
        } catch (SQLException e) {
            _myBot.getLogger().error("SQL error in nibl++/child trigger", e);
        }
    }

    private static String column(String type) {
        if (!COLUMNS.contains(type)) {
            throw new IllegalArgumentException("Unknown nibl++ type: " + type);
        }
        return type;
    }

    private int mapping(int i) {
        switch (i) {
            case 0:
                return 100;
            case 1:
            case 2:
                return 25;
            case 3:
            case 4:
                return 10;
            case 5:
                return 5;
            case 6:
                return 2;
            default:
                return 10;
        }
    }

    public void resetFlags() {
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("UPDATE nibl_npp SET n_flag=0, l_flag=0, s_flag=0, m_flag=0, t_flag=0");
        } catch (SQLException e) {
            _myBot.getLogger().error("SQL error resetting nibl++ flags", e);
        }
    }

    public String checkType(String username, String type) {
        int amount;
        String output = "";
        String columns = type.equals("all") ? "npts, loli, shta, trap, moeh, cows, peng" : column(type);
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT " + columns + " from nibl_npp where user_name = ?")) {
            statement.setString(1, username);
            ResultSet rs = statement.executeQuery();
            if (!type.equals("all")) {
                rs.next();
                amount = rs.getInt(1);
                output = Colors.OLIVE + username + Colors.NORMAL + " has " + Colors.TEAL + amount + Colors.NORMAL + " " + type + ".";
            } else {
                rs.next();
                StringBuilder sb = new StringBuilder();
                sb.append(Colors.OLIVE + username + Colors.NORMAL + " has " + Colors.TEAL + rs.getInt(1) + Colors.NORMAL + " nibl points, ");
                sb.append(Colors.TEAL + rs.getInt(2) + Colors.NORMAL + " loli, " + Colors.TEAL + rs.getInt(3) + Colors.NORMAL + " shota, ");
                sb.append(Colors.TEAL + rs.getInt(4) + Colors.NORMAL + " traps, " + Colors.TEAL + rs.getInt(5) + Colors.NORMAL + " moehawks, ");
                sb.append(Colors.TEAL + rs.getInt(6) + Colors.NORMAL + " cows, and " + Colors.TEAL + rs.getInt(7) + Colors.NORMAL + " penguins.");
                output = sb.toString();
            }
        } catch (SQLException e) {
            output = username + " not found in teh datanets";
        }
        return output;
    }

    public String topTen(String type) {
        StringBuilder sb = new StringBuilder();
        String output = "";
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            ResultSet rs = statement.executeQuery("SELECT user_name, " + column(type) + " from nibl_npp ORDER BY " + column(type) + " DESC LIMIT 10");
            while (rs.next()) {
                sb.append(Colors.OLIVE + rs.getString(1) + Colors.NORMAL + " has " + Colors.TEAL + rs.getInt(2) + Colors.NORMAL + " " + type + ", ");
            }
            output = sb.toString().substring(0, sb.toString().length() - 2) + ".";
        } catch (SQLException e) {
            output = "Error in top10, Jenga";
            _myBot.getLogger().error("Error in top10", e);
        }
        return output;
    }

    public String give(String info, String type) {
        String username = info.split(" ")[0];
        int amount = Integer.parseInt(info.split(" ")[1]);
        String output = "";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement("update nibl_npp set " + column(type) + " = " + column(type) + " + ? where user_name = ?")) {
            statement.setInt(1, amount);
            statement.setString(2, username);
            statement.executeUpdate();
            output = "Gave " + username + " " + amount + " " + type;
        } catch (SQLException e) {
            output = "invalid syntax";
        }
        return output;
    }

    public String take(String info, String type) {
        String username = info.split(" ")[0];
        int amount = Integer.parseInt(info.split(" ")[1]);
        String output = "";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement("update nibl_npp set " + column(type) + " = " + column(type) + " - ? where user_name = ?")) {
            statement.setInt(1, amount);
            statement.setString(2, username);
            statement.executeUpdate();
            output = "Took " + amount + " " + type + " from " + username;
        } catch (SQLException e) {
            output = "invalid syntax";
        }
        return output;
    }

}