/*
 * Copyright 2025 Lorenzo Gabriele
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package tests

import java.sql.*
import org.sqlite.{SQLiteErrorCode, SQLiteException}

class QueryTimeoutTest extends munit.FunSuite {

  private def locked(test: (Connection, Connection) => Unit): Unit = {
    val file = java.io.File.createTempFile("snjdbc-timeout", ".db")
    file.deleteOnExit()
    val url = s"jdbc:sqlite:${file.getPath}?busy_timeout=0"
    val holder = DriverManager.getConnection(url)
    val other = DriverManager.getConnection(url)
    try {
      holder.createStatement().executeUpdate("CREATE TABLE t (x INTEGER)")
      // Loads the schema, which prepareStatement needs under the lock.
      other.createStatement().executeQuery("SELECT * FROM t").close()
      holder.createStatement().executeUpdate("BEGIN EXCLUSIVE")
      test(holder, other)
    } finally {
      other.close()
      holder.close()
    }
  }

  private def millis(body: => Unit): Long = {
    val start = System.nanoTime()
    body
    (System.nanoTime() - start) / 1000000
  }

  test("the query timeout waits for a lock") {
    locked { (_, other) =>
      val s = other.createStatement()
      val fast = millis(
        intercept[SQLException](s.executeUpdate("INSERT INTO t VALUES (1)"))
      )
      assert(fast < 500, fast)
      s.setQueryTimeout(1)
      val slow = millis(
        intercept[SQLException](s.executeUpdate("INSERT INTO t VALUES (1)"))
      )
      assert(slow >= 900, slow)
    }
  }

  test("the query timeout applies to queries and prepared statements") {
    locked { (_, other) =>
      val s = other.createStatement()
      s.setQueryTimeout(1)
      val query = millis(intercept[SQLException] {
        val rs = s.executeQuery("SELECT * FROM t")
        rs.next()
      })
      assert(query >= 900, query)
      val p = other.prepareStatement("INSERT INTO t VALUES (?)")
      p.setQueryTimeout(1)
      p.setInt(1, 1)
      val update = millis(intercept[SQLException](p.executeUpdate()))
      assert(update >= 900, update)
    }
  }

  test("the connection's busy timeout comes back afterwards") {
    locked { (_, other) =>
      val timed = other.createStatement()
      timed.setQueryTimeout(1)
      intercept[SQLException](timed.executeUpdate("INSERT INTO t VALUES (1)"))
      val plain = other.createStatement()
      val fast = millis(
        intercept[SQLException](plain.executeUpdate("INSERT INTO t VALUES (1)"))
      )
      assert(fast < 500, fast)
    }
  }

  test("cancel interrupts a running query") {
    val c = DriverManager.getConnection("jdbc:sqlite::memory:")
    try {
      val s = c.createStatement()
      val rs = s.executeQuery(
        "WITH RECURSIVE n(x) AS (SELECT 1 UNION ALL SELECT x + 1 FROM n LIMIT 1000) SELECT x FROM n"
      )
      assert(rs.next())
      s.cancel()
      val e = intercept[SQLiteException](while (rs.next()) ())
      assertEquals(e.getResultCode(), SQLiteErrorCode.SQLITE_INTERRUPT)
      rs.close()
      val again = s.executeQuery("SELECT 1")
      assert(again.next())
    } finally c.close()
  }
}
