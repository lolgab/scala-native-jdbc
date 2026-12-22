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

package com.github.lolgab.jdbc.sqlite

import java.sql.*

/** Counts the sqlite3_stmt handles SQLite holds, to check that each one is
  * finalized exactly when its owner is closed.
  */
class StatementHandlesTest extends munit.FunSuite {

  private def withConnection[A](f: SQLiteConnection => A): A = {
    val c = DriverManager
      .getConnection("jdbc:sqlite::memory:")
      .asInstanceOf[SQLiteConnection]
    try {
      val s = c.createStatement()
      s.executeUpdate("CREATE TABLE t (x)")
      s.executeUpdate("INSERT INTO t VALUES (1), (2), (3)")
      s.close()
      f(c)
    } finally c.close()
  }

  test("Statement.executeQuery frees its handle when its result set closes") {
    withConnection { c =>
      assertEquals(c.openStatementCount(), 0)
      val s = c.createStatement()
      val rs = s.executeQuery("SELECT x FROM t")
      assertEquals(c.openStatementCount(), 1)
      assert(rs.next())
      rs.close()
      assertEquals(c.openStatementCount(), 0)
      s.close()
      assertEquals(c.openStatementCount(), 0)
    }
  }

  test("Statement.executeQuery frees the previous result set's handle") {
    withConnection { c =>
      val s = c.createStatement()
      for (_ <- 1 to 10) assert(s.executeQuery("SELECT x FROM t").next())
      assertEquals(c.openStatementCount(), 1)
      s.close()
      assertEquals(c.openStatementCount(), 0)
    }
  }

  test("a PreparedStatement keeps one handle until it is closed") {
    withConnection { c =>
      val p = c.prepareStatement("SELECT x FROM t WHERE x >= ?")
      assertEquals(c.openStatementCount(), 1)
      for (i <- 1 to 100) {
        p.setInt(1, i % 3)
        val rs = p.executeQuery()
        assert(rs.next())
        if (i % 2 == 0) rs.close()
      }
      assertEquals(c.openStatementCount(), 1)
      p.close()
      assertEquals(c.openStatementCount(), 0)
      p.close()
      assertEquals(c.openStatementCount(), 0)
    }
  }

  test("a PreparedStatement used for updates frees its handle on close") {
    withConnection { c =>
      val p = c.prepareStatement("INSERT INTO t VALUES (?)")
      p.setInt(1, 4)
      p.executeUpdate()
      assertEquals(c.openStatementCount(), 1)
      p.close()
      assertEquals(c.openStatementCount(), 0)
    }
  }

  test("closing a PreparedStatement closes its generated keys") {
    withConnection { c =>
      val p = c.prepareStatement(
        "INSERT INTO t VALUES (4)",
        Statement.RETURN_GENERATED_KEYS
      )
      p.executeUpdate()
      val keys = p.getGeneratedKeys()
      assert(keys.next())
      assertEquals(c.openStatementCount(), 2)
      p.close()
      assert(keys.isClosed())
      assertEquals(c.openStatementCount(), 0)
    }
  }

  test("a failed prepare leaves no handle") {
    withConnection { c =>
      intercept[SQLException](c.prepareStatement("SELEC nothing"))
      intercept[SQLException](c.createStatement().executeQuery("SELEC 1"))
      assertEquals(c.openStatementCount(), 0)
    }
  }

  test("closing the connection finalizes every open handle") {
    val c = DriverManager
      .getConnection("jdbc:sqlite::memory:")
      .asInstanceOf[SQLiteConnection]
    c.createStatement().executeUpdate("CREATE TABLE t (x)")
    c.createStatement().executeUpdate("INSERT INTO t VALUES (1), (2)")
    val p = c.prepareStatement("SELECT x FROM t")
    assert(p.executeQuery().next())
    c.prepareStatement("INSERT INTO t VALUES (3)").executeUpdate()
    assert(c.createStatement().executeQuery("SELECT x FROM t").next())
    c.prepareStatement("SELECT 1")
    assertEquals(c.openStatementCount(), 4)
    c.close()
    assert(p.isClosed())
    intercept[SQLException](c.openStatementCount())
  }
}
