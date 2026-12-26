package com.nibl.bot.plugins.roulette;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.pircbotx.User;

import com.nibl.bot.Bot;
import com.nibl.bot.dao.DataAccessObject;

public class RouletteDAO extends DataAccessObject {

    public RouletteDAO(Bot bot) {
        super(bot);
    }

    @Override
    public void createTables() {
    }

    @Override
    public void dropTables() {
    }

    public Integer getAccessLevel(User user) {
        try {
            if (user.isVerified()) {
                try (Connection connection = getConnection();
                     PreparedStatement statement = connection.prepareStatement("select access from bot_admins where user_name = ?")) {
                    statement.setString(1, user.getNick().toLowerCase());
                    ResultSet rs = statement.executeQuery();
                    if (rs.next()) {
                        return rs.getInt(1);
                    }
                }
            }
        } catch (SQLException e) {
            _myBot.getLogger().error("getAccessLevel", e);
        }
        return -1;
    }

}