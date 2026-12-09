package com.example.sqltrainer

import com.example.sqltrainer.data.ProgressRules
import com.example.sqltrainer.data.QueryType
import com.example.sqltrainer.sql.SqlText
import org.junit.Assert.*
import org.junit.Test

class RulesTest {
    @Test fun passThreshold() { assertFalse(ProgressRules.passed(5,8)); assertTrue(ProgressRules.passed(6,8)); assertEquals(75,ProgressRules.percent(6,8)) }
    @Test fun rewards() { assertEquals(10,ProgressRules.reward(1,false)); assertEquals(5,ProgressRules.reward(1,true)); assertEquals(5,ProgressRules.reward(2,false)) }
    @Test fun quotedSemicolon() { assertEquals(1,SqlText.statements("SELECT 'a;b'; -- done").size) }
    @Test fun commentsAndQuotes() { assertEquals("SELECT 'it''s;ok'",SqlText.validate("/*comment*/ SELECT 'it''s;ok';",QueryType.SELECT)) }
    @Test(expected=IllegalArgumentException::class) fun multipleStatements() { SqlText.validate("SELECT 1; DELETE FROM employees",QueryType.SELECT) }
    @Test(expected=IllegalArgumentException::class) fun wrongOperation() { SqlText.validate("DELETE FROM employees",QueryType.SELECT) }
    @Test(expected=IllegalArgumentException::class) fun unterminatedQuote() { SqlText.statements("SELECT 'a") }
}
