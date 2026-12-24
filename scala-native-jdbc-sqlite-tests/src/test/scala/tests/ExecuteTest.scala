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

/** Statement.execute and PreparedStatement.execute, checked against xerial. */
class ExecuteTest extends munit.FunSuite {

  private def connection(): Connection = {
    val c = DriverManager.getConnection("jdbc:sqlite::memory:")
    val s = c.createStatement()
    s.executeUpdate(
      "CREATE TABLE t (id INTEGER PRIMARY KEY, name TEXT NOT NULL UNIQUE)"
    )
    s.close()
    c
  }

  private def count(c: Connection): Int = {
    val s = c.createStatement()
    val rs = s.executeQuery("SELECT count(*) FROM t")
    rs.next()
    val n = rs.getInt(1)
    s.close()
    n
  }

  test("PreparedStatement.execute of a query gives a ResultSet") {
    val c = connection()
    try {
      c.createStatement()
        .executeUpdate("INSERT INTO t (name) VALUES ('a'), ('b')")
      val p = c.prepareStatement("SELECT name FROM t ORDER BY name")
      assert(p.execute())
      assertEquals(p.getUpdateCount(), -1)
      val rs = p.getResultSet()
      assert(rs.next())
      assertEquals(rs.getString(1), "a")
      assert(rs.next())
      assertEquals(rs.getString(1), "b")
      assert(!rs.next())
    } finally c.close()
  }

  test("PreparedStatement.execute of an empty query") {
    val c = connection()
    try {
      val p = c.prepareStatement("SELECT name FROM t")
      assert(p.execute())
      assert(!p.getResultSet().next())
    } finally c.close()
  }

  test("PreparedStatement.execute of an update gives an update count") {
    val c = connection()
    try {
      val p = c.prepareStatement("INSERT INTO t (name) VALUES (?)")
      p.setString(1, "a")
      assert(!p.execute())
      assertEquals(p.getUpdateCount(), 1)
      assertEquals(p.getResultSet(), null)
      p.setString(1, "b")
      assert(!p.execute())
      assertEquals(count(c), 2)
    } finally c.close()
  }

  test("PreparedStatement.execute runs INSERT ... RETURNING without reading") {
    val c = connection()
    try {
      val p = c.prepareStatement("INSERT INTO t (name) VALUES (?) RETURNING id")
      p.setString(1, "a")
      assert(p.execute())
      p.close()
      assertEquals(count(c), 1)
    } finally c.close()
  }

  test("PreparedStatement.execute that fails throws and can run again") {
    val c = connection()
    try {
      val p = c.prepareStatement("INSERT INTO t (name) VALUES (?)")
      p.setString(1, "a")
      p.execute()
      intercept[SQLException](p.execute())
      p.setString(1, "b")
      assert(!p.execute())
      assertEquals(count(c), 2)
    } finally c.close()
  }

  test("PreparedStatement.execute then executeQuery") {
    val c = connection()
    try {
      c.createStatement().executeUpdate("INSERT INTO t (name) VALUES ('a')")
      val p = c.prepareStatement("SELECT name FROM t")
      assert(p.execute())
      val rs = p.executeQuery()
      assert(rs.next())
      assertEquals(rs.getString(1), "a")
    } finally c.close()
  }

  test("Statement.execute of a query gives a ResultSet") {
    val c = connection()
    try {
      val s = c.createStatement()
      assert(s.execute("SELECT 1 UNION ALL SELECT 2"))
      assertEquals(s.getUpdateCount(), -1)
      val rs = s.getResultSet()
      assert(rs.next())
      assertEquals(rs.getInt(1), 1)
      assert(rs.next())
      assertEquals(rs.getInt(1), 2)
      assert(!rs.next())
    } finally c.close()
  }

  test("Statement.execute of an update gives an update count") {
    val c = connection()
    try {
      val s = c.createStatement()
      assert(!s.execute("INSERT INTO t (name) VALUES ('a')"))
      assertEquals(s.getUpdateCount(), 1)
      assertEquals(s.getResultSet(), null)
      assert(!s.execute("CREATE TABLE u (x)"))
    } finally c.close()
  }

  test("Statement.execute that fails throws") {
    val c = connection()
    try {
      val s = c.createStatement()
      s.execute("INSERT INTO t (name) VALUES ('a')")
      intercept[SQLException](s.execute("INSERT INTO t (name) VALUES ('a')"))
      intercept[SQLException](s.execute("SELECT * FROM nowhere"))
      assert(!s.execute("INSERT INTO t (name) VALUES ('b')"))
      assertEquals(count(c), 2)
    } finally c.close()
  }

  test("getMoreResults ends the results") {
    val c = connection()
    try {
      val s = c.createStatement()
      assert(s.execute("SELECT 1"))
      val rs = s.getResultSet()
      assert(!s.getMoreResults())
      assert(rs.isClosed())
      assertEquals(s.getResultSet(), null)
      assertEquals(s.getUpdateCount(), -1)
    } finally c.close()
  }

  test("ResultSet.getStatement") {
    val c = connection()
    try {
      val s = c.createStatement()
      val rs = s.executeQuery("SELECT 1")
      assert(rs.getStatement() eq s)
    } finally c.close()
  }
}
