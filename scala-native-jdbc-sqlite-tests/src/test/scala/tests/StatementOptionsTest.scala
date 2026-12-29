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

class StatementOptionsTest extends munit.FunSuite {

  private def connection(): Connection = {
    val c = DriverManager.getConnection("jdbc:sqlite::memory:")
    val s = c.createStatement()
    s.executeUpdate("CREATE TABLE t (id INTEGER PRIMARY KEY, name TEXT)")
    s.executeUpdate(
      "INSERT INTO t (name) VALUES ('a'), ('b'), ('c'), ('d'), ('e')"
    )
    s.close()
    c
  }

  private def names(rs: ResultSet): List[String] = {
    val b = List.newBuilder[String]
    while (rs.next()) b += rs.getString("name")
    b.result()
  }

  test("connection defaults") {
    val c = connection()
    try {
      assertEquals(c.getWarnings(), null)
      c.clearWarnings()
      assertEquals(c.getHoldability(), ResultSet.CLOSE_CURSORS_AT_COMMIT)
      c.setHoldability(ResultSet.CLOSE_CURSORS_AT_COMMIT)
      intercept[SQLException](
        c.setHoldability(ResultSet.HOLD_CURSORS_OVER_COMMIT)
      )
      assertEquals(c.getCatalog(), null)
      assertEquals(c.getSchema(), null)
      assertEquals(c.nativeSQL("SELECT 1"), "SELECT 1")
      assert(!c.isReadOnly())
      c.setReadOnly(false)
      intercept[SQLException](c.setReadOnly(true))
    } finally c.close()
  }

  test("a connection opened read-only says so") {
    val f = java.io.File.createTempFile("options", ".db")
    f.deleteOnExit()
    DriverManager.getConnection(s"jdbc:sqlite:${f.getPath}").close()
    val c = DriverManager.getConnection(s"jdbc:sqlite:${f.getPath}?open_mode=1")
    try assert(c.isReadOnly())
    finally c.close()
  }

  test("only forward-only, read-only result sets") {
    val c = connection()
    try {
      import ResultSet.*
      c.createStatement(TYPE_FORWARD_ONLY, CONCUR_READ_ONLY).close()
      c.createStatement(
        TYPE_FORWARD_ONLY,
        CONCUR_READ_ONLY,
        CLOSE_CURSORS_AT_COMMIT
      ).close()
      c.prepareStatement("SELECT 1", TYPE_FORWARD_ONLY, CONCUR_READ_ONLY)
        .close()
      intercept[SQLException](
        c.createStatement(TYPE_SCROLL_INSENSITIVE, CONCUR_READ_ONLY)
      )
      intercept[SQLException](
        c.prepareStatement("SELECT 1", TYPE_FORWARD_ONLY, CONCUR_UPDATABLE)
      )
    } finally c.close()
  }

  test("statement defaults") {
    val c = connection()
    try {
      val s = c.createStatement()
      assertEquals(s.getFetchDirection(), ResultSet.FETCH_FORWARD)
      s.setFetchDirection(ResultSet.FETCH_REVERSE)
      assertEquals(s.getResultSetType(), ResultSet.TYPE_FORWARD_ONLY)
      assertEquals(s.getResultSetConcurrency(), ResultSet.CONCUR_READ_ONLY)
      assertEquals(
        s.getResultSetHoldability(),
        ResultSet.CLOSE_CURSORS_AT_COMMIT
      )
      assertEquals(s.getMaxFieldSize(), 0)
      s.setMaxFieldSize(10)
      intercept[SQLException](s.setMaxFieldSize(-1))
      assert(!s.isPoolable())
      s.setPoolable(true)
      assertEquals(s.getWarnings(), null)
      s.clearWarnings()
      s.setEscapeProcessing(false)
      s.setCursorName("cursor")
      assert(!s.isCloseOnCompletion())
    } finally c.close()
  }

  test("fetch size is stored and passed to the result set") {
    val c = connection()
    try {
      val s = c.createStatement()
      assertEquals(s.getFetchSize(), 0)
      s.setFetchSize(10)
      assertEquals(s.getFetchSize(), 10)
      intercept[SQLException](s.setFetchSize(-1))
      val rs = s.executeQuery("SELECT name FROM t")
      assertEquals(rs.getFetchSize(), 10)
      rs.setFetchSize(3)
      assertEquals(rs.getFetchSize(), 3)
      s.setMaxRows(2)
      intercept[SQLException](s.setFetchSize(3))
    } finally c.close()
  }

  test("result set defaults") {
    val c = connection()
    try {
      val rs = c.createStatement().executeQuery("SELECT name FROM t")
      assertEquals(rs.getType(), ResultSet.TYPE_FORWARD_ONLY)
      assertEquals(rs.getConcurrency(), ResultSet.CONCUR_READ_ONLY)
      assertEquals(rs.getFetchDirection(), ResultSet.FETCH_FORWARD)
      rs.setFetchDirection(ResultSet.FETCH_FORWARD)
      intercept[SQLException](rs.setFetchDirection(ResultSet.FETCH_REVERSE))
      assertEquals(rs.getWarnings(), null)
      rs.clearWarnings()
      assertEquals(rs.getCursorName(), null)
      assert(!rs.isClosed())
      rs.close()
      assert(rs.isClosed())
    } finally c.close()
  }

  test("isLast is not supported") {
    val c = connection()
    try {
      val rs = c.createStatement().executeQuery("SELECT name FROM t")
      assert(rs.next())
      intercept[SQLFeatureNotSupportedException](rs.isLast())
      assertEquals(rs.getString(1), "a")
    } finally c.close()
  }

  test("maxRows limits the rows a query returns") {
    val c = connection()
    try {
      val s = c.createStatement()
      s.setMaxRows(2)
      assertEquals(
        names(s.executeQuery("SELECT name FROM t ORDER BY id")),
        List("a", "b")
      )
      val p = c.prepareStatement("SELECT name FROM t ORDER BY id")
      p.setMaxRows(3)
      assertEquals(names(p.executeQuery()), List("a", "b", "c"))
      p.setMaxRows(0)
      assertEquals(names(p.executeQuery()).length, 5)
    } finally c.close()
  }

  test("closeOnCompletion closes the statement with its result set") {
    val c = connection()
    try {
      val s = c.createStatement()
      s.closeOnCompletion()
      assert(s.isCloseOnCompletion())
      val rs = s.executeQuery("SELECT name FROM t")
      assert(!s.isClosed())
      rs.close()
      assert(s.isClosed())
    } finally c.close()
  }

  test("getMoreResults only closes the current result") {
    val c = connection()
    try {
      val s = c.createStatement()
      s.execute("SELECT name FROM t")
      intercept[SQLFeatureNotSupportedException](
        s.getMoreResults(Statement.KEEP_CURRENT_RESULT)
      )
      assert(!s.getMoreResults(Statement.CLOSE_CURRENT_RESULT))
      assertEquals(s.getResultSet(), null)
    } finally c.close()
  }

  test("rollback to a savepoint") {
    val c = connection()
    try {
      c.setAutoCommit(false)
      val s = c.createStatement()
      s.executeUpdate("INSERT INTO t (name) VALUES ('f')")
      val sp = c.setSavepoint()
      s.executeUpdate("INSERT INTO t (name) VALUES ('g')")
      c.rollback(sp)
      c.commit()
      c.setAutoCommit(true)
      assertEquals(
        names(c.createStatement().executeQuery("SELECT name FROM t")),
        List("a", "b", "c", "d", "e", "f")
      )
      intercept[SQLException](c.rollback(sp))
    } finally c.close()
  }

  test("generated keys") {
    val c = connection()
    try {
      val s = c.createStatement()
      s.executeUpdate(
        "INSERT INTO t (name) VALUES ('f')",
        Statement.RETURN_GENERATED_KEYS
      )
      val keys = s.getGeneratedKeys()
      assert(keys.next())
      assertEquals(keys.getLong(1), 6L)

      val p = c.prepareStatement(
        "INSERT INTO t (name) VALUES (?)",
        Statement.RETURN_GENERATED_KEYS
      )
      p.setString(1, "g")
      p.executeUpdate()
      val pk = p.getGeneratedKeys()
      assert(pk.next())
      assertEquals(pk.getLong(1), 7L)

      val n = c.prepareStatement(
        "INSERT INTO t (name) VALUES (?)",
        scala.Array("id")
      )
      n.setString(1, "h")
      n.executeUpdate()
      val nk = n.getGeneratedKeys()
      assert(nk.next())
      assertEquals(nk.getLong(1), 8L)
    } finally c.close()
  }

  test("unwrap and isWrapperFor") {
    val c = connection()
    try {
      assert(c.isWrapperFor(classOf[Connection]))
      assert(!c.isWrapperFor(classOf[String]))
      assert(c.unwrap(classOf[Connection]) eq c)
      val s = c.createStatement()
      assert(s.isWrapperFor(classOf[Statement]))
      val rs = s.executeQuery("SELECT 1")
      assert(rs.isWrapperFor(classOf[ResultSet]))
      assert(rs.getMetaData().isWrapperFor(classOf[ResultSetMetaData]))
    } finally c.close()
  }

  test("setNull with a type name") {
    val c = connection()
    try {
      val p = c.prepareStatement("SELECT ? IS NULL")
      p.setNull(1, Types.VARCHAR, "TEXT")
      val rs = p.executeQuery()
      assert(rs.next())
      assert(rs.getBoolean(1))
    } finally c.close()
  }
}
