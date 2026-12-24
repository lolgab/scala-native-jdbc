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

/** Statement and PreparedStatement batches, checked against xerial. */
class BatchTest extends munit.FunSuite {

  private def connection(): Connection = {
    val c = DriverManager.getConnection("jdbc:sqlite::memory:")
    val s = c.createStatement()
    s.executeUpdate("CREATE TABLE t (name TEXT NOT NULL UNIQUE)")
    s.executeUpdate("CREATE TABLE kv (k INTEGER, v)")
    s.close()
    c
  }

  private def rows(c: Connection, sql: String): List[String] = {
    val s = c.createStatement()
    val rs = s.executeQuery(sql)
    val b = List.newBuilder[String]
    while (rs.next()) b += rs.getString(1)
    s.close()
    b.result()
  }

  test("Statement batch returns one update count per command") {
    val c = connection()
    try {
      val s = c.createStatement()
      s.addBatch("INSERT INTO t VALUES ('a')")
      s.addBatch("INSERT INTO t VALUES ('b'), ('c')")
      s.addBatch("UPDATE t SET name = 'x' WHERE name = 'a'")
      assertEquals(s.executeBatch().toList, List(1, 2, 1))
      assertEquals(
        rows(c, "SELECT name FROM t ORDER BY name"),
        List("b", "c", "x")
      )
      assertEquals(s.executeBatch().toList, Nil)
    } finally c.close()
  }

  test("an empty batch returns no update counts") {
    val c = connection()
    try {
      assertEquals(c.createStatement().executeBatch().toList, Nil)
      assertEquals(
        c.prepareStatement("INSERT INTO t VALUES (?)").executeBatch().toList,
        Nil
      )
    } finally c.close()
  }

  test("clearBatch discards the commands") {
    val c = connection()
    try {
      val s = c.createStatement()
      s.addBatch("INSERT INTO t VALUES ('a')")
      s.clearBatch()
      assertEquals(s.executeBatch().toList, Nil)
      val p = c.prepareStatement("INSERT INTO t VALUES (?)")
      p.setString(1, "b")
      p.addBatch()
      p.clearBatch()
      assertEquals(p.executeBatch().toList, Nil)
      assertEquals(rows(c, "SELECT name FROM t"), Nil)
    } finally c.close()
  }

  test("a failing Statement batch keeps the commands that ran before it") {
    val c = connection()
    try {
      val s = c.createStatement()
      s.addBatch("INSERT INTO t VALUES ('a')")
      s.addBatch("INSERT INTO t VALUES ('a')")
      s.addBatch("INSERT INTO t VALUES ('b')")
      val e = intercept[BatchUpdateException](s.executeBatch())
      assert(e.getMessage.startsWith("batch entry 1:"), e.getMessage)
      assertEquals(e.getUpdateCounts().toList, List(1, 0, 0))
      assertEquals(rows(c, "SELECT name FROM t"), List("a"))
      assertEquals(s.executeBatch().toList, Nil)
    } finally c.close()
  }

  test("a query in a Statement batch fails") {
    val c = connection()
    try {
      val s = c.createStatement()
      s.addBatch("SELECT 1")
      val e = intercept[BatchUpdateException](s.executeBatch())
      assert(e.getMessage.startsWith("batch entry 0:"), e.getMessage)
    } finally c.close()
  }

  test("PreparedStatement batch runs once per parameter set") {
    val c = connection()
    try {
      val p = c.prepareStatement("INSERT INTO t VALUES (?)")
      p.setString(1, "a")
      p.addBatch()
      p.setString(1, "b")
      p.addBatch()
      assertEquals(p.executeBatch().toList, List(1, 1))
      assertEquals(rows(c, "SELECT name FROM t ORDER BY name"), List("a", "b"))
    } finally c.close()
  }

  test("parameters stay set after addBatch") {
    val c = connection()
    try {
      val p = c.prepareStatement("INSERT INTO kv VALUES (?, ?)")
      p.setInt(1, 1)
      p.setString(2, "x")
      p.addBatch()
      p.setInt(1, 2)
      p.addBatch()
      assertEquals(p.executeBatch().toList, List(1, 1))
      assertEquals(
        rows(c, "SELECT k || v FROM kv ORDER BY k"),
        List("1x", "2x")
      )
    } finally c.close()
  }

  test("PreparedStatement batch keeps every value type") {
    val c = connection()
    try {
      val p = c.prepareStatement("INSERT INTO kv VALUES (?, ?)")
      val values: List[(Int, PreparedStatement => Unit)] = List(
        1 -> (_.setLong(2, 1L << 40)),
        2 -> (_.setDouble(2, 1.5)),
        3 -> (_.setFloat(2, 2.5f)),
        4 -> (_.setBoolean(2, true)),
        5 -> (_.setBytes(2, scala.Array[Byte](1, 2))),
        6 -> (_.setNull(2, Types.VARCHAR)),
        7 -> (_.setString(2, "s")),
        8 -> (_.setObject(2, new Timestamp(1000L))),
        9 -> (_.setBigDecimal(2, new java.math.BigDecimal("1.25")))
      )
      for ((k, set) <- values) {
        p.setInt(1, k)
        set(p)
        p.addBatch()
      }
      assertEquals(p.executeBatch().toList, List.fill(values.length)(1))
      assertEquals(
        rows(c, "SELECT typeof(v) || ':' || quote(v) FROM kv ORDER BY k"),
        List(
          "integer:1099511627776",
          "real:1.5",
          "real:2.5",
          "integer:1",
          "blob:X'0102'",
          "null:NULL",
          "text:'s'",
          "integer:1000",
          "text:'1.25'"
        )
      )
    } finally c.close()
  }

  test("a failing PreparedStatement batch keeps the rows that ran before it") {
    val c = connection()
    try {
      val p = c.prepareStatement("INSERT INTO t VALUES (?)")
      for (name <- List("a", "a", "b")) {
        p.setString(1, name)
        p.addBatch()
      }
      intercept[SQLException](p.executeBatch())
      assertEquals(rows(c, "SELECT name FROM t"), List("a"))
      assertEquals(p.executeBatch().toList, Nil)
    } finally c.close()
  }

  test("a query in a PreparedStatement batch fails") {
    val c = connection()
    try {
      val p = c.prepareStatement("SELECT ?")
      p.setInt(1, 1)
      p.addBatch()
      val e = intercept[BatchUpdateException](p.executeBatch())
      assert(e.getMessage.startsWith("batch entry 0:"), e.getMessage)
    } finally c.close()
  }

  test("PreparedStatement rejects addBatch with SQL") {
    val c = connection()
    try {
      val p = c.prepareStatement("INSERT INTO t VALUES (?)")
      intercept[SQLException](p.addBatch("INSERT INTO t VALUES ('a')"))
    } finally c.close()
  }

  test("the statement runs normally after a batch") {
    val c = connection()
    try {
      val p = c.prepareStatement("INSERT INTO t VALUES (?)")
      p.setString(1, "a")
      p.addBatch()
      p.executeBatch()
      p.setString(1, "b")
      assertEquals(p.executeUpdate(), 1)
      assertEquals(rows(c, "SELECT name FROM t ORDER BY name"), List("a", "b"))
    } finally c.close()
  }

  test("a batch inside a transaction rolls back with it") {
    val c = connection()
    try {
      c.setAutoCommit(false)
      val p = c.prepareStatement("INSERT INTO t VALUES (?)")
      for (name <- List("a", "b")) {
        p.setString(1, name)
        p.addBatch()
      }
      p.executeBatch()
      val s = c.createStatement()
      s.addBatch("INSERT INTO t VALUES ('c')")
      s.executeBatch()
      c.rollback()
      c.setAutoCommit(true)
      assertEquals(rows(c, "SELECT name FROM t"), Nil)
    } finally c.close()
  }

  test("Statement.executeUpdate runs every statement in the string") {
    val c = connection()
    try {
      val s = c.createStatement()
      assertEquals(
        s.executeUpdate(
          "INSERT INTO t VALUES ('a'); SELECT 1; INSERT INTO t VALUES ('b'), ('c')"
        ),
        3
      )
      assertEquals(s.executeUpdate("CREATE TABLE u (x)"), 0)
      assertEquals(rows(c, "SELECT count(*) FROM t"), List("3"))
    } finally c.close()
  }
}
