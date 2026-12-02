-- MySQL dump 10.13  Distrib 8.0.46, for Linux (x86_64)
--
-- Host: localhost    Database: ry-vue
-- ------------------------------------------------------
-- Server version	8.0.46

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `learner_profile`
--

DROP TABLE IF EXISTS `learner_profile`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `learner_profile` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Primary key ID',
  `user_id` bigint NOT NULL COMMENT 'User ID (references sys_user)',
  `profile_json` mediumtext NOT NULL COMMENT 'Complete learner profile JSON (at least 6 dimensions)',
  `version` int DEFAULT '1' COMMENT 'Profile version (incremented after each update)',
  `dimension_count` int DEFAULT '0' COMMENT 'Extracted dimension count (target: at least 6)',
  `last_extract_at` datetime DEFAULT NULL COMMENT 'Last profile extraction time',
  `create_time` datetime DEFAULT NULL COMMENT 'Created at',
  `update_time` datetime DEFAULT NULL COMMENT 'Updated at',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Learner profiles';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `learner_profile`
--

LOCK TABLES `learner_profile` WRITE;
/*!40000 ALTER TABLE `learner_profile` DISABLE KEYS */;
/*!40000 ALTER TABLE `learner_profile` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `conversation_session`
--

DROP TABLE IF EXISTS `conversation_session`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `conversation_session` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Primary key ID',
  `user_id` bigint NOT NULL COMMENT 'User ID',
  `session_id` varchar(64) NOT NULL COMMENT 'Session ID',
  `title` varchar(80) DEFAULT NULL COMMENT 'Title from the first user message',
  `last_active_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Last active at',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created at',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated at',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_conversation_session_user_session` (`user_id`,`session_id`),
  KEY `idx_conversation_session_user_active` (`user_id`,`last_active_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI conversation sessions';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `conversation_history`
--

DROP TABLE IF EXISTS `conversation_history`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `conversation_history` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Primary key ID',
  `user_id` bigint NOT NULL COMMENT 'User ID',
  `session_id` varchar(64) NOT NULL COMMENT 'Session ID (UUID)',
  `role` varchar(16) NOT NULL COMMENT 'Role: user/assistant/system',
  `content` mediumtext NOT NULL COMMENT 'Message content',
  `intent_type` varchar(32) DEFAULT NULL COMMENT 'Recognized intent type',
  `metadata_json` json DEFAULT NULL COMMENT 'Metadata (entities, confidence, etc.)',
  `create_time` datetime DEFAULT NULL COMMENT 'Created at',
  PRIMARY KEY (`id`),
  KEY `idx_user_session` (`user_id`,`session_id`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Conversation history';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `conversation_history`
--

LOCK TABLES `conversation_history` WRITE;
/*!40000 ALTER TABLE `conversation_history` DISABLE KEYS */;
/*!40000 ALTER TABLE `conversation_history` ENABLE KEYS */;
UNLOCK TABLES;

-- Backfill the session table from bundled legacy conversation history.
INSERT INTO `conversation_session` (`user_id`, `session_id`, `title`, `last_active_time`, `create_time`, `update_time`)
SELECT
  ch.`user_id`,
  ch.`session_id`,
  (
    SELECT SUBSTRING(TRIM(first_user.`content`), 1, 80)
    FROM `conversation_history` first_user
    WHERE first_user.`user_id` = ch.`user_id`
      AND first_user.`session_id` = ch.`session_id`
      AND first_user.`role` = 'user'
      AND first_user.`content` IS NOT NULL
      AND TRIM(first_user.`content`) != ''
    ORDER BY first_user.`create_time` ASC, first_user.`id` ASC
    LIMIT 1
  ),
  COALESCE(MAX(ch.`create_time`), CURRENT_TIMESTAMP),
  COALESCE(MIN(ch.`create_time`), CURRENT_TIMESTAMP),
  COALESCE(MAX(ch.`create_time`), CURRENT_TIMESTAMP)
FROM `conversation_history` ch
GROUP BY ch.`user_id`, ch.`session_id`
ON DUPLICATE KEY UPDATE
  `title` = COALESCE(NULLIF(`conversation_session`.`title`, ''), VALUES(`title`)),
  `last_active_time` = GREATEST(`conversation_session`.`last_active_time`, VALUES(`last_active_time`)),
  `update_time` = GREATEST(`conversation_session`.`update_time`, VALUES(`update_time`));

--
-- Table structure for table `quiz_question`
--

DROP TABLE IF EXISTS `quiz_question`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `quiz_question` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Primary key ID',
  `question_type` varchar(20) NOT NULL COMMENT 'Question type: single_choice/multi_choice/fill_blank/short_answer/code',
  `stem` text NOT NULL COMMENT 'Question text',
  `options` json DEFAULT NULL COMMENT 'Options JSON (choice questions)',
  `answer` text NOT NULL COMMENT 'Correct answer',
  `explanation` text COMMENT 'Answer explanation',
  `difficulty` varchar(10) DEFAULT 'medium' COMMENT 'Difficulty: easy/medium/hard',
  `knowledge_points` json DEFAULT NULL COMMENT 'Related knowledge points',
  `source` varchar(20) DEFAULT 'AI_GENERATED' COMMENT 'Source: AI_GENERATED/MANUAL/IMPORTED',
  `correct_rate` decimal(5,2) DEFAULT NULL COMMENT 'Historical accuracy (updated dynamically)',
  `status` char(1) DEFAULT '0' COMMENT 'Status: 0=enabled, 1=disabled',
  `create_by` varchar(64) DEFAULT 'AI' COMMENT 'Created by',
  `create_time` datetime DEFAULT NULL COMMENT 'Created at',
  `update_time` datetime DEFAULT NULL COMMENT 'Updated at',
  PRIMARY KEY (`id`),
  KEY `idx_difficulty` (`difficulty`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Question bank';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `quiz_question`
--

LOCK TABLES `quiz_question` WRITE;
/*!40000 ALTER TABLE `quiz_question` DISABLE KEYS */;
INSERT INTO `quiz_question` (`id`, `question_type`, `stem`, `options`, `answer`, `explanation`, `difficulty`, `knowledge_points`, `source`, `correct_rate`, `status`, `create_by`, `create_time`, `update_time`) VALUES (1,'single_choice','In SQL, which clause filters results after grouping?','[\"A. WHERE\", \"B. GROUP BY\", \"C. HAVING\", \"D. ORDER BY\"]','C','The correct answer is C. HAVING filters the results of GROUP BY, usually using aggregate functions such as COUNT() or SUM(). Option A, WHERE, filters individual rows before grouping. Option B, GROUP BY, specifies the grouping columns. Option D, ORDER BY, sorts the final result set. Understanding that WHERE runs before GROUP BY and HAVING after it is central to SQL query logic.','medium','[\"SQL logical processing order\", \"Grouping and aggregation\"]','AI_GENERATED',NULL,'0','AI','2026-06-17 10:38:46','2026-06-17 10:38:46');
INSERT INTO `quiz_question` (`id`, `question_type`, `stem`, `options`, `answer`, `explanation`, `difficulty`, `knowledge_points`, `source`, `correct_rate`, `status`, `create_by`, `create_time`, `update_time`) VALUES (2,'single_choice','An orders table has customer_id and order_amount columns. Which SQL statement finds customers whose total order amount exceeds 500, together with their order counts?','[\"A. SELECT customer_id, COUNT(*) FROM orders WHERE order_amount > 500 GROUP BY customer_id;\", \"B. SELECT customer_id, COUNT(*) FROM orders GROUP BY customer_id HAVING SUM(order_amount) > 500;\", \"C. SELECT customer_id, COUNT(*) FROM orders GROUP BY customer_id WHERE SUM(order_amount) > 500;\", \"D. SELECT customer_id, COUNT(*) FROM orders GROUP BY customer_id HAVING order_amount > 500;\"]','B','The correct answer is B. Filtering customers by a total order amount above 500 requires HAVING after grouping by customer and aggregating with SUM. Aggregate functions cannot be used in WHERE. Option A filters individual orders over 500 before counting, not the customer total. Option C is invalid because WHERE appears after GROUP BY and contains an aggregate. Option D tests an individual order amount rather than the aggregated total.','medium','[\"Aggregate functions\", \"HAVING clause\", \"Filtering groups\"]','AI_GENERATED',NULL,'0','AI','2026-06-17 10:38:46','2026-06-17 10:38:46');
INSERT INTO `quiz_question` (`id`, `question_type`, `stem`, `options`, `answer`, `explanation`, `difficulty`, `knowledge_points`, `source`, `correct_rate`, `status`, `create_by`, `create_time`, `update_time`) VALUES (3,'single_choice','Which statement about SQL window functions is correct?','[\"A. Window functions execute after GROUP BY and WHERE.\", \"B. ROW_NUMBER() assigns distinct row numbers even when ordering values are equal.\", \"C. PARTITION BY has exactly the same effect as GROUP BY.\", \"D. No aggregate function can be used as a window function.\"]','B','The intended answer is B. ROW_NUMBER() assigns a unique sequential integer to every row, including rows with equal ordering values within a partition. Window functions are evaluated after WHERE, GROUP BY, and HAVING, but before ORDER BY. Unlike GROUP BY, PARTITION BY defines the calculation partition without collapsing result rows. Most aggregate functions, including SUM, AVG, and COUNT, can also be used as window functions, for example SUM(salary) OVER().','medium','[\"Window functions\", \"ROW_NUMBER()\", \"PARTITION BY\"]','AI_GENERATED',NULL,'0','AI','2026-06-17 10:38:46','2026-06-17 10:38:46');
INSERT INTO `quiz_question` (`id`, `question_type`, `stem`, `options`, `answer`, `explanation`, `difficulty`, `knowledge_points`, `source`, `correct_rate`, `status`, `create_by`, `create_time`, `update_time`) VALUES (4,'single_choice','When designing database indexes, which situation generally calls for caution about adding indexes?','[\"A. A column frequently used in WHERE clauses.\", \"B. A column frequently used in JOIN conditions.\", \"C. A table with frequent, large INSERT, UPDATE, and DELETE workloads.\", \"D. A highly selective column with many unique values, such as a user ID.\"]','C','The correct answer is C. Indexes can greatly speed up SELECT queries but add work to INSERT, UPDATE, and DELETE because each data change must also maintain the index structures. Too many indexes can bottleneck write-heavy tables. A, B, and D are common reasons to consider an index: WHERE and JOIN columns affect query performance, and highly selective columns can substantially narrow the search.','easy','[\"Index fundamentals\", \"Database performance optimization\"]','AI_GENERATED',NULL,'0','AI','2026-06-17 10:38:46','2026-06-17 10:38:46');
INSERT INTO `quiz_question` (`id`, `question_type`, `stem`, `options`, `answer`, `explanation`, `difficulty`, `knowledge_points`, `source`, `correct_rate`, `status`, `create_by`, `create_time`, `update_time`) VALUES (5,'short_answer','Describe the logical processing order of SELECT, FROM, WHERE, GROUP BY, HAVING, and ORDER BY in a SQL query.',NULL,'The logical order is: 1. FROM identifies the source tables and performs any JOIN operations. 2. WHERE filters individual rows from that source. 3. GROUP BY groups the remaining rows by the specified columns. 4. HAVING filters groups and can use aggregates. 5. SELECT produces the output columns and expressions, including aggregates or window functions. 6. ORDER BY sorts the final result. This is the logical processing order, not the written clause order, which usually begins SELECT ... FROM ... WHERE ....','This question tests SQL query logic. The processing order explains why WHERE cannot use aggregate functions: WHERE runs before GROUP BY. It also explains why SELECT after grouping can use aggregates. These principles help when writing complex queries and diagnosing SQL errors.','medium','[\"SQL logical processing order\"]','AI_GENERATED',NULL,'0','AI','2026-06-17 10:38:46','2026-06-17 10:38:46');
INSERT INTO `quiz_question` (`id`, `question_type`, `stem`, `options`, `answer`, `explanation`, `difficulty`, `knowledge_points`, `source`, `correct_rate`, `status`, `create_by`, `create_time`, `update_time`) VALUES (6,'short_answer','Explain the main difference between LEFT JOIN and INNER JOIN, and give one appropriate use case for each.',NULL,'INNER JOIN returns only rows that satisfy the join condition in both tables; unmatched rows are omitted. LEFT JOIN returns every row from the left table, even if the right table has no match. Columns from an unmatched right-hand row are NULL. Use INNER JOIN to find customers with orders. Use LEFT JOIN to list all customers with any available order information, including customers who have never ordered.','Understanding the semantic difference between INNER JOIN and LEFT JOIN is essential to correct multi-table queries. LEFT JOIN preserves all records from the primary table, which is useful for reports that must include records with no related activity.','easy','[\"Multi-table joins\", \"LEFT JOIN\", \"INNER JOIN\"]','AI_GENERATED',NULL,'0','AI','2026-06-17 10:38:46','2026-06-17 10:38:46');
INSERT INTO `quiz_question` (`id`, `question_type`, `stem`, `options`, `answer`, `explanation`, `difficulty`, `knowledge_points`, `source`, `correct_rate`, `status`, `create_by`, `create_time`, `update_time`) VALUES (7,'short_answer','Both window functions and GROUP BY aggregates support grouped calculations. What is their fundamental difference?',NULL,'The key difference is their effect on row counts. GROUP BY collapses input rows into one result row per group. A window function computes a value for each result row, using a window that can be partitioned with PARTITION BY, without collapsing those rows. Thus window functions allow grouped statistics while retaining the corresponding detailed records.','GROUP BY produces summary reports, whereas window functions with an OVER clause attach analytical results to detail rows. For example, GROUP BY can produce total salary per department. SUM(salary) OVER(PARTITION BY department) can show that same department total alongside each employee record without discarding the employee details.','medium','[\"Window functions\", \"Aggregate functions\", \"GROUP BY\"]','AI_GENERATED',NULL,'0','AI','2026-06-17 10:38:46','2026-06-17 10:38:46');
INSERT INTO `quiz_question` (`id`, `question_type`, `stem`, `options`, `answer`, `explanation`, `difficulty`, `knowledge_points`, `source`, `correct_rate`, `status`, `create_by`, `create_time`, `update_time`) VALUES (8,'code','Given students(id, name, class_id) and scores(student_id, subject, score), write a SQL query to find the student name and average score for the highest-scoring student in each class.',NULL,'WITH StudentAvg AS (\\n    SELECT s.class_id, sc.student_id, s.name, AVG(sc.score) AS avg_score\\n    FROM students s\\n    JOIN scores sc ON s.id = sc.student_id\\n    GROUP BY s.class_id, sc.student_id, s.name\\n),\\nClassMaxAvg AS (\\n    SELECT class_id, MAX(avg_score) AS max_avg_score\\n    FROM StudentAvg\\n    GROUP BY class_id\\n)\\nSELECT sa.class_id, sa.name, sa.avg_score\\nFROM StudentAvg sa\\nJOIN ClassMaxAvg cma ON sa.class_id = cma.class_id AND sa.avg_score = cma.max_avg_score;\\n-- Alternative solution (using a window function):\\nSELECT class_id, name, avg_score\\nFROM (\\n    SELECT s.class_id, s.name, AVG(sc.score) AS avg_score,\\n           ROW_NUMBER() OVER(PARTITION BY s.class_id ORDER BY AVG(sc.score) DESC) as rn\\n    FROM students s\\n    JOIN scores sc ON s.id = sc.student_id\\n    GROUP BY s.class_id, s.id, s.name\\n) t\\nWHERE rn = 1;','This problem combines joins, grouped aggregation, and subqueries or window functions. First, join students to scores and calculate each student average within a class. Then identify the highest average in each class. The CTE solution makes the two stages explicit. The ROW_NUMBER() solution orders each class partition by descending average and keeps row 1. Consider ties: use DENSE_RANK() instead if all students tied for first place must be returned.','hard','[\"Multi-table joins\", \"Grouped aggregation\", \"Common table expressions (CTEs)\", \"Window functions\", \"Subqueries\"]','AI_GENERATED',NULL,'0','AI','2026-06-17 10:38:46','2026-06-17 10:38:46');
INSERT INTO `quiz_question` (`id`, `question_type`, `stem`, `options`, `answer`, `explanation`, `difficulty`, `knowledge_points`, `source`, `correct_rate`, `status`, `create_by`, `create_time`, `update_time`) VALUES (9,'code','Given an access-log table logs(user_id, page_url, access_time), write a SQL query to find the maximum number of consecutive days on which each user visited the same page.',NULL,'WITH GroupedLogs AS (\\n    SELECT user_id, page_url, access_time,\\n           -- Core step: subtract a row number from each date to identify consecutive-day groups\\n           DATE(access_time) - INTERVAL (ROW_NUMBER() OVER(PARTITION BY user_id, page_url ORDER BY access_time)) DAY AS grp\\n    FROM (\\n        -- Deduplicate visits: keep one visit per user, page, and day\\n        SELECT DISTINCT user_id, page_url, DATE(access_time) as access_time\\n        FROM logs\\n    ) AS distinct_logs\\n),\\nConsecutiveDays AS (\\n    SELECT user_id, page_url, grp, COUNT(*) AS consecutive_days\\n    FROM GroupedLogs\\n    GROUP BY user_id, page_url, grp\\n)\\nSELECT user_id, MAX(consecutive_days) AS max_consecutive_days\\nFROM ConsecutiveDays\\nGROUP BY user_id;','This is a consecutive-login or consecutive-visit problem using window functions. First, deduplicate by user_id, page_url, and DATE(access_time) so each day counts once per page. Next, use ROW_NUMBER() ordered by date within each (user_id, page_url) partition. Subtract the row number in days from the date to obtain a constant group key across consecutive dates. For example, consecutive dates numbered 1, 2, and 3 all shift back to the same date. Finally, count each (user_id, page_url, grp) group and take the maximum per user. This transforms the continuity problem into grouped aggregation.','hard','[\"Window functions\", \"ROW_NUMBER()\", \"Consecutive sequences\", \"Date handling\"]','AI_GENERATED',NULL,'0','AI','2026-06-17 10:38:46','2026-06-17 10:38:46');
/*!40000 ALTER TABLE `quiz_question` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `quiz_record`
--

DROP TABLE IF EXISTS `quiz_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `quiz_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Primary key ID',
  `user_id` bigint NOT NULL COMMENT 'User ID',
  `question_id` bigint NOT NULL COMMENT 'Question ID',
  `session_id` varchar(64) DEFAULT NULL COMMENT 'Session ID',
  `user_answer` text COMMENT 'User answer',
  `is_correct` tinyint(1) DEFAULT NULL COMMENT 'Correct answer flag: 0/1',
  `score` decimal(5,2) DEFAULT NULL COMMENT 'Score',
  `time_spent_sec` int DEFAULT NULL COMMENT 'Time spent answering (seconds)',
  `answer_time` datetime DEFAULT NULL COMMENT 'Answered at',
  `create_time` datetime DEFAULT NULL COMMENT 'Created at',
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`),
  KEY `idx_question` (`question_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Quiz answer records';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `quiz_record`
--

LOCK TABLES `quiz_record` WRITE;
/*!40000 ALTER TABLE `quiz_record` DISABLE KEYS */;
/*!40000 ALTER TABLE `quiz_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `learning_behavior_log`
--

DROP TABLE IF EXISTS `learning_behavior_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `learning_behavior_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Primary key ID',
  `user_id` bigint NOT NULL COMMENT 'User ID',
  `action_type` varchar(32) NOT NULL COMMENT 'Behavior type: VIEW_RESOURCE/COMPLETE_NODE/START_QUIZ/SUBMIT_ANSWER/ASK_QUESTION/GENERATE_RESOURCE',
  `target_type` varchar(32) DEFAULT NULL COMMENT 'Target type: resource/quiz/agent',
  `target_id` bigint DEFAULT NULL COMMENT 'Target ID',
  `session_id` varchar(64) DEFAULT NULL COMMENT 'Session ID',
  `duration_sec` int DEFAULT NULL COMMENT 'Duration (seconds)',
  `metadata_json` json DEFAULT NULL COMMENT 'Additional metadata',
  `create_time` datetime DEFAULT NULL COMMENT 'Created at',
  PRIMARY KEY (`id`),
  KEY `idx_user_time` (`user_id`,`create_time`),
  KEY `idx_action_type` (`action_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Learning behavior logs';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `learning_behavior_log`
--

LOCK TABLES `learning_behavior_log` WRITE;
/*!40000 ALTER TABLE `learning_behavior_log` DISABLE KEYS */;
/*!40000 ALTER TABLE `learning_behavior_log` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;
