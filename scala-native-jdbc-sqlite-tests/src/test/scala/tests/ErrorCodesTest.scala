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

class ErrorCodesTest extends munit.FunSuite {

  private def connection(): Connection = {
    val c = DriverManager.getConnection("jdbc:sqlite::memory:")
    c.createStatement()
      .executeUpdate(
        "CREATE TABLE test (id INTEGER PRIMARY KEY, name TEXT NOT NULL UNIQUE)"
      )
    c
  }

  test("a unique violation carries its extended code") {
    val c = connection()
    try {
      val s = c.createStatement()
      s.executeUpdate("INSERT INTO test (name) VALUES ('a')")
      val e = intercept[SQLiteException](
        s.executeUpdate("INSERT INTO test (name) VALUES ('a')")
      )
      assertEquals(e.getResultCode(), SQLiteErrorCode.SQLITE_CONSTRAINT_UNIQUE)
      assertEquals(e.getErrorCode(), 19)
      assertEquals(
        e.getMessage(),
        "[SQLITE_CONSTRAINT_UNIQUE] A UNIQUE constraint failed " +
          "(UNIQUE constraint failed: test.name)"
      )
    } finally c.close()
  }

  test("a NOT NULL violation from a prepared statement") {
    val c = connection()
    try {
      val p = c.prepareStatement("INSERT INTO test (name) VALUES (?)")
      p.setNull(1, Types.VARCHAR)
      val e = intercept[SQLiteException](p.executeUpdate())
      assertEquals(e.getResultCode(), SQLiteErrorCode.SQLITE_CONSTRAINT_NOTNULL)
      assertEquals(e.getErrorCode(), 19)
    } finally c.close()
  }

  test("a syntax error") {
    val c = connection()
    try {
      val e = intercept[SQLiteException](c.prepareStatement("SELEC 1"))
      assertEquals(e.getResultCode(), SQLiteErrorCode.SQLITE_ERROR)
      assertEquals(e.getErrorCode(), 1)
      assertEquals(
        e.getMessage(),
        "[SQLITE_ERROR] SQL error or missing database " +
          "(near \"SELEC\": syntax error)"
      )
    } finally c.close()
  }

  test("a locked database") {
    val file = java.io.File.createTempFile("snjdbc-errors", ".db")
    file.deleteOnExit()
    val url = s"jdbc:sqlite:${file.getPath}?busy_timeout=0"
    val holder = DriverManager.getConnection(url)
    val other = DriverManager.getConnection(url)
    try {
      holder.createStatement().executeUpdate("CREATE TABLE t (x INTEGER)")
      holder.createStatement().executeUpdate("BEGIN EXCLUSIVE")
      val e = intercept[SQLiteException](
        other.createStatement().executeUpdate("INSERT INTO t VALUES (1)")
      )
      assertEquals(e.getResultCode(), SQLiteErrorCode.SQLITE_BUSY)
      assertEquals(e.getErrorCode(), 5)
    } finally {
      other.close()
      holder.close()
    }
  }

  test("an error inside a result set") {
    val c = connection()
    try {
      val rs = c
        .createStatement()
        .executeQuery(
          "SELECT abs(column1) FROM (VALUES (1), (-9223372036854775807 - 1))"
        )
      assert(rs.next())
      val e = intercept[SQLiteException](rs.next())
      assertEquals(e.getResultCode(), SQLiteErrorCode.SQLITE_ERROR)
      assertEquals(
        e.getMessage(),
        "[SQLITE_ERROR] SQL error or missing database (integer overflow)"
      )
    } finally c.close()
  }

  test("lookup by code") {
    assertEquals(SQLiteErrorCode.getErrorCode(5), SQLiteErrorCode.SQLITE_BUSY)
    assertEquals(
      SQLiteErrorCode.getErrorCode(12345),
      SQLiteErrorCode.UNKNOWN_ERROR
    )
    assertEquals(
      SQLiteErrorCode.SQLITE_BUSY.toString(),
      "[SQLITE_BUSY] The database file is locked"
    )
  }
}
