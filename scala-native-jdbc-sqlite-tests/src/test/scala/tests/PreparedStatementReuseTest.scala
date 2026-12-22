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

/** Closing a ResultSet releases the cursor, not the statement: a
  * PreparedStatement stays usable until Statement.close().
  */
class PreparedStatementReuseTest extends munit.FunSuite {

  private def withConnection[A](f: Connection => A): A = {
    val c = DriverManager.getConnection("jdbc:sqlite::memory:")
    try f(c)
    finally c.close()
  }

  private def withNumbers[A](n: Int)(f: Connection => A): A =
    withConnection { c =>
      val s = c.createStatement()
      s.executeUpdate("CREATE TABLE t (x INTEGER)")
      s.executeUpdate(
        s"WITH RECURSIVE c(x) AS (SELECT 1 UNION ALL SELECT x + 1 FROM c WHERE x < $n) INSERT INTO t SELECT x FROM c"
      )
      s.close()
      f(c)
    }

  /** xerial, the JVM reference, leaves some result sets and statements open
    * where JDBC closes them; these checks only hold for this driver.
    */
  private def strict(c: Connection): Boolean =
    c.getClass.getName.startsWith("com.github.lolgab.")

  private def readAll(rs: ResultSet): List[Int] = {
    val b = List.newBuilder[Int]
    while (rs.next()) b += rs.getInt(1)
    b.result()
  }

  test("a prepared query runs 10,000 times with different bindings") {
    withConnection { c =>
      val p = c.prepareStatement("SELECT ?1 + 1")
      var i = 0
      while (i < 10000) {
        p.setInt(1, i)
        val rs = p.executeQuery()
        assert(rs.next())
        assertEquals(rs.getInt(1), i + 1)
        assert(!rs.next())
        rs.close()
        i += 1
      }
      p.close()
    }
  }

  test("a prepared query runs again after its result set is exhausted") {
    withNumbers(3) { c =>
      val p = c.prepareStatement("SELECT x FROM t ORDER BY x")
      assertEquals(readAll(p.executeQuery()), List(1, 2, 3))
      assertEquals(readAll(p.executeQuery()), List(1, 2, 3))
      p.close()
    }
  }

  test("executing again closes the previous result set") {
    withNumbers(3) { c =>
      val p = c.prepareStatement("SELECT x FROM t WHERE x >= ? ORDER BY x")
      p.setInt(1, 1)
      val first = p.executeQuery()
      assert(first.next())
      assertEquals(first.getInt(1), 1)
      p.setInt(1, 2)
      val second = p.executeQuery()
      assertEquals(readAll(second), List(2, 3))
      // xerial hands out the same ResultSet object again; this driver a new one.
      if (first ne second) {
        assert(first.isClosed())
        intercept[SQLException](first.next())
      }
      p.close()
    }
  }

  test("bindings survive the execution and closing the result set") {
    withNumbers(3) { c =>
      val p = c.prepareStatement("SELECT x FROM t WHERE x >= ? ORDER BY x")
      p.setInt(1, 2)
      val rs = p.executeQuery()
      assertEquals(readAll(rs), List(2, 3))
      rs.close()
      assertEquals(readAll(p.executeQuery()), List(2, 3))
      p.close()
    }
  }

  test("a result set closed half-way does not break the next execution") {
    withNumbers(10) { c =>
      val p = c.prepareStatement("SELECT x FROM t ORDER BY x")
      val rs = p.executeQuery()
      for (i <- 1 to 5) {
        assert(rs.next())
        assertEquals(rs.getInt(1), i)
      }
      rs.close()
      assert(rs.isClosed())
      assertEquals(readAll(p.executeQuery()), (1 to 10).toList)
      p.close()
    }
  }

  test("closing a result set twice is harmless") {
    withNumbers(3) { c =>
      val p = c.prepareStatement("SELECT x FROM t ORDER BY x")
      val rs = p.executeQuery()
      rs.next()
      rs.close()
      rs.close()
      assertEquals(readAll(p.executeQuery()), List(1, 2, 3))
      p.close()
      rs.close()
    }
  }

  test("PreparedStatement.executeUpdate while its query result set is open") {
    withNumbers(3) { c =>
      val p = c.prepareStatement("SELECT x FROM t WHERE x >= ? ORDER BY x")
      p.setInt(1, 2)
      val rs = p.executeQuery()
      assert(rs.next())
      // A statement that returns rows is not an update: JDBC wants SQLException.
      intercept[SQLException](p.executeUpdate())
      if (strict(c)) assert(rs.isClosed())
      // The statement and its bindings are still usable.
      assertEquals(readAll(p.executeQuery()), List(2, 3))
      p.close()
    }
  }

  test("a failed PreparedStatement.executeUpdate leaves the statement usable") {
    withNumbers(0) { c =>
      c.createStatement().executeUpdate("CREATE UNIQUE INDEX tx ON t (x)")
      val p = c.prepareStatement("INSERT INTO t VALUES (?)")
      p.setInt(1, 1)
      intercept[SQLException](p.executeUpdate()) // 1 is already there
      p.setInt(1, 2)
      assertEquals(p.executeUpdate(), 1)
      p.close()
    }
  }

  test("Statement.executeUpdate while its query result set is open") {
    withNumbers(3) { c =>
      val s = c.createStatement()
      val rs = s.executeQuery("SELECT x FROM t ORDER BY x")
      assert(rs.next())
      assertEquals(s.executeUpdate("INSERT INTO t VALUES (4)"), 1)
      assert(rs.isClosed())
      assertEquals(
        readAll(s.executeQuery("SELECT x FROM t ORDER BY x")),
        List(1, 2, 3, 4)
      )
      s.close()
    }
  }

  test("a prepared update can be executed many times") {
    withNumbers(0) { c =>
      val p = c.prepareStatement("INSERT INTO t VALUES (?)")
      for (i <- 1 to 100) {
        p.setInt(1, i)
        assertEquals(p.executeUpdate(), 1)
      }
      p.close()
      val q = c.prepareStatement("SELECT count(*), sum(x) FROM t")
      val rs = q.executeQuery()
      assert(rs.next())
      assertEquals(rs.getInt(1), 101) // withNumbers(0) inserts the row 1
      assertEquals(rs.getInt(2), 5051)
      q.close()
    }
  }

  test("a closed PreparedStatement throws SQLException") {
    withConnection { c =>
      val p = c.prepareStatement("SELECT ?1 + 1")
      p.setInt(1, 1)
      val rs = p.executeQuery()
      rs.next()
      p.close()
      assert(p.isClosed())
      assert(rs.isClosed())
      intercept[SQLException](p.executeQuery())
      intercept[SQLException](p.executeUpdate())
      intercept[SQLException](p.setInt(1, 2))
      p.close() // closing again is a no-op
    }
  }

  test("a closed PreparedStatement whose result set was closed first") {
    withConnection { c =>
      val p = c.prepareStatement("SELECT 1")
      val rs = p.executeQuery()
      rs.close()
      p.close()
      intercept[SQLException](p.executeQuery())
    }
  }

  test("a PreparedStatement used only for updates is closed cleanly") {
    withConnection { c =>
      c.createStatement().executeUpdate("CREATE TABLE u (x)")
      val p = c.prepareStatement("INSERT INTO u VALUES (1)")
      p.executeUpdate()
      p.close()
      intercept[SQLException](p.executeUpdate())
    }
  }

  test("Statement.executeQuery result sets are independent of each other") {
    withNumbers(3) { c =>
      val s = c.createStatement()
      val first = s.executeQuery("SELECT x FROM t ORDER BY x")
      assert(first.next())
      val second = s.executeQuery("SELECT x FROM t ORDER BY x DESC")
      if (first ne second) assert(first.isClosed())
      assertEquals(readAll(second), List(3, 2, 1))
      second.close()
      first.close()
      assertEquals(
        readAll(s.executeQuery("SELECT x FROM t ORDER BY x")),
        List(1, 2, 3)
      )
      s.close()
    }
  }

  test("closing the connection closes its statements and result sets") {
    val c = DriverManager.getConnection("jdbc:sqlite::memory:")
    c.createStatement().executeUpdate("CREATE TABLE t (x)")
    c.createStatement().executeUpdate("INSERT INTO t VALUES (1), (2), (3)")
    val p = c.prepareStatement("SELECT x FROM t")
    val prs = p.executeQuery()
    assert(prs.next())
    val updateOnly = c.prepareStatement("INSERT INTO t VALUES (?)")
    updateOnly.setInt(1, 4)
    updateOnly.executeUpdate()
    val s = c.createStatement()
    val srs = s.executeQuery("SELECT x FROM t")
    assert(srs.next())
    val unused = c.prepareStatement("SELECT x FROM t")

    c.close()

    if (strict(c)) {
      for (st <- List(p, updateOnly, s, unused)) assert(st.isClosed())
      assert(prs.isClosed())
      assert(srs.isClosed())
    }
    intercept[SQLException](p.executeQuery())
    intercept[SQLException](updateOnly.executeUpdate())
    intercept[SQLException](s.executeQuery("SELECT 1"))
    intercept[SQLException](prs.next())
    intercept[SQLException](srs.next())
    // Closing after the connection is a no-op, not a double finalize.
    for (st <- List(p, updateOnly, s, unused)) st.close()
    prs.close()
    srs.close()
  }

  test("closing the connection releases the locks of open statements") {
    val file = java.io.File.createTempFile("snjdbc-close", ".db")
    file.deleteOnExit()
    val url = s"jdbc:sqlite:${file.getAbsolutePath}"
    val c1 = DriverManager.getConnection(url)
    c1.createStatement().executeUpdate("CREATE TABLE t (x)")
    c1.createStatement().executeUpdate("INSERT INTO t VALUES (1), (2), (3)")
    // Result sets left half-way hold a read lock on the file until their
    // handle is reset or finalized.
    val p = c1.prepareStatement("SELECT x FROM t")
    assert(p.executeQuery().next())
    assert(c1.createStatement().executeQuery("SELECT x FROM t").next())
    c1.close()

    val c2 = DriverManager.getConnection(url)
    try {
      assertEquals(
        c2.createStatement().executeUpdate("INSERT INTO t VALUES (4)"),
        1
      )
    } finally {
      c2.close()
      file.delete()
    }
  }
}
