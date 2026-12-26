package com.nibl.bot.plugins.rules;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;

import com.nibl.bot.Bot;
import com.nibl.bot.dao.DataAccessObject;

public class RulesDAO extends DataAccessObject {

    public RulesDAO(Bot bot) {
        super(bot);
    }

    @Override
    public void createTables() {
    }

    @Override
    public void dropTables() {
    }

    public LinkedHashMap<Integer, String> getChannelRules(String channel) {
        LinkedHashMap<Integer, String> rules = new LinkedHashMap<Integer, String>();
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT number, rule FROM rules WHERE channel = ?")) {
            statement.setString(1, channel.toLowerCase());
            ResultSet rs = statement.executeQuery();
            while (rs.next()) {
                rules.put(rs.getInt("number"), rs.getString("rule"));
            }
        } catch (SQLException e) {
            _myBot.getLogger().error("Could not select from rules where channel = " + channel, e);
        }
        return rules;
    }

}