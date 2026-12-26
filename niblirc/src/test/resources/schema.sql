-- In-memory H2 schema for the niblirc unit tests.
--
-- Derived from the canonical NIBL schema (NIBL/niblmysql/schema.sql) and the
-- DDL in UpdatePackListDAO.createTables(). MySQL-dump-only clauses (ENGINE,
-- CHARSET, COLLATE, KEY index definitions, AUTO_INCREMENT counters) are
-- stripped so H2 in MySQL compatibility mode accepts the file.
--
-- Only lookup tables are seeded here; test classes insert their own fake
-- bots/packs via com.nibl.bot.testing.TestBot.

CREATE TABLE IF NOT EXISTS updatepacklist_status (
  id INT NOT NULL,
  description VARCHAR(20) NOT NULL,
  PRIMARY KEY (id)
);

INSERT INTO updatepacklist_status (id, description) VALUES (1, 'ONLINE');
INSERT INTO updatepacklist_status (id, description) VALUES (0, 'OFFLINE');

CREATE TABLE IF NOT EXISTS updatepacklist_bots (
  id INT NOT NULL AUTO_INCREMENT,
  name VARCHAR(40) NOT NULL,
  url VARCHAR(200) NOT NULL,
  type VARCHAR(10) NOT NULL,
  owner VARCHAR(255) DEFAULT NULL,
  status_id INT NOT NULL,
  last_seen DATETIME NOT NULL,
  last_processed DATETIME NOT NULL,
  informative TINYINT NOT NULL,
  batchenable TINYINT NOT NULL DEFAULT 1,
  external TINYINT NOT NULL DEFAULT 0,
  parser_id INT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  CONSTRAINT updatepacklist_bots_name UNIQUE (name),
  CONSTRAINT updatepacklist_bots_ibfk_1 FOREIGN KEY (status_id) REFERENCES updatepacklist_status (id)
);

-- The canonical schema has no UNIQUE (bot_id, number), but the DAO DDL does
-- and the ON DUPLICATE KEY UPDATE upsert in insertAndUpdateListFor relies on it.
CREATE TABLE IF NOT EXISTS updatepacklist_packs (
  id BIGINT NOT NULL AUTO_INCREMENT,
  bot_id INT NOT NULL,
  number INT NOT NULL,
  name TEXT,
  size VARCHAR(8) NOT NULL,
  sizekbits BIGINT NOT NULL DEFAULT 0,
  episode_number INT DEFAULT NULL,
  last_modified DATETIME NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT updatepacklist_packs_bot_number UNIQUE (bot_id, number)
);

CREATE TABLE IF NOT EXISTS bot_admins (
  user_name VARCHAR(30) NOT NULL,
  password VARCHAR(255) NOT NULL,
  access SMALLINT NOT NULL,
  loglevel SMALLINT DEFAULT 0,
  PRIMARY KEY (user_name)
);

CREATE TABLE IF NOT EXISTS nibl_money (
  user_name VARCHAR(30) NOT NULL,
  amount INT NOT NULL,
  today_flag TINYINT NOT NULL,
  PRIMARY KEY (user_name)
);

CREATE TABLE IF NOT EXISTS nibl_npp (
  user_name VARCHAR(30) NOT NULL,
  npts INT NOT NULL DEFAULT 0,
  loli INT NOT NULL DEFAULT 0,
  shta INT NOT NULL DEFAULT 0,
  trap INT NOT NULL DEFAULT 0,
  moeh INT NOT NULL DEFAULT 0,
  cows INT NOT NULL DEFAULT 0,
  peng INT NOT NULL DEFAULT 0,
  n_flag TINYINT NOT NULL DEFAULT 0,
  l_flag TINYINT NOT NULL DEFAULT 0,
  s_flag TINYINT NOT NULL DEFAULT 0,
  t_flag TINYINT NOT NULL DEFAULT 0,
  m_flag TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (user_name)
);

CREATE TABLE IF NOT EXISTS requests (
  id INT NOT NULL AUTO_INCREMENT,
  in_channel VARCHAR(20),
  made_by VARCHAR(20),
  made_date DATETIME,
  request VARCHAR(100),
  status_id TINYINT,
  filled_by VARCHAR(20),
  filled_date DATETIME,
  PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS anidb (
  id INT NOT NULL,
  title VARCHAR(255) NOT NULL,
  type VARCHAR(300),
  lang VARCHAR(300)
);

CREATE TABLE IF NOT EXISTS rules (
  id INT NOT NULL AUTO_INCREMENT,
  channel VARCHAR(255) NOT NULL,
  number INT NOT NULL,
  rule TEXT NOT NULL,
  PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS schedules (
  commandName VARCHAR(50) NOT NULL,
  lastRun TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (commandName)
);
