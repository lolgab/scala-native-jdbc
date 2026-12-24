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
import java.util.Properties

/** URL parameters and connection Properties, read as xerial reads them. */
class ConnectionConfigTest extends munit.FunSuite {

  private def tempDb(): String = {
    val file = java.io.File.createTempFile("snjdbc-config", ".db")
    file.deleteOnExit()
    file.getAbsolutePath
  }

  private def withConnection[A](url: String, info: Properties = Properties())(
      f: Connection => A
  ): A = {
    val c = DriverManager.getConnection(url, info)
    try f(c)
    finally c.close()
  }

  private def queryString(c: Connection, sql: String): String = {
    val s = c.createStatement()
    try {
      val rs = s.executeQuery(sql)
      assert(rs.next())
      rs.getString(1)
    } finally s.close()
  }

  private def update(c: Connection, sql: String): Unit = {
    val s = c.createStatement()
    try s.executeUpdate(sql)
    finally s.close()
  }

  private def props(entries: (String, String)*): Properties = {
    val p = Properties()
    entries.foreach((k, v) => p.setProperty(k, v))
    p
  }

  test("busy_timeout defaults to 3000 ms") {
    withConnection("jdbc:sqlite::memory:") { c =>
      assertEquals(queryString(c, "PRAGMA busy_timeout"), "3000")
    }
  }

  test("busy_timeout from the URL") {
    withConnection("jdbc:sqlite::memory:?busy_timeout=1234") { c =>
      assertEquals(queryString(c, "PRAGMA busy_timeout"), "1234")
    }
  }

  test("busy_timeout from Properties") {
    withConnection("jdbc:sqlite::memory:", props("busy_timeout" -> "500")) {
      c => assertEquals(queryString(c, "PRAGMA busy_timeout"), "500")
    }
  }

  test("Properties override URL parameters") {
    withConnection(
      "jdbc:sqlite::memory:?busy_timeout=1234",
      props("busy_timeout" -> "500")
    )(c => assertEquals(queryString(c, "PRAGMA busy_timeout"), "500"))
  }

  test("the last of a repeated URL parameter wins") {
    withConnection("jdbc:sqlite::memory:?busy_timeout=1&busy_timeout=2") { c =>
      assertEquals(queryString(c, "PRAGMA busy_timeout"), "2")
    }
  }

  test("pragmas from the URL run on open") {
    withConnection("jdbc:sqlite::memory:?foreign_keys=true") { c =>
      assertEquals(queryString(c, "PRAGMA foreign_keys"), "1")
    }
  }

  test("pragmas from Properties run on open") {
    withConnection("jdbc:sqlite::memory:", props("foreign_keys" -> "true")) {
      c => assertEquals(queryString(c, "PRAGMA foreign_keys"), "1")
    }
  }

  test("a pragma that returns a row") {
    withConnection(s"jdbc:sqlite:${tempDb()}?journal_mode=wal") { c =>
      assertEquals(queryString(c, "PRAGMA journal_mode"), "wal")
    }
  }

  test("a URL pragma without a value throws") {
    intercept[SQLException](
      DriverManager.getConnection("jdbc:sqlite::memory:?foreign_keys")
    )
  }

  test("other URL parameters reach SQLite as a URI") {
    val url = "jdbc:sqlite:file:snjdbc-config-shared?mode=memory&cache=shared"
    withConnection(url) { c1 =>
      update(c1, "CREATE TABLE t (id INTEGER)")
      update(c1, "INSERT INTO t VALUES (1)")
      withConnection(url) { c2 =>
        assertEquals(queryString(c2, "SELECT count(*) FROM t"), "1")
      }
    }
  }

  test("open_mode=1 opens read-only") {
    val path = tempDb()
    withConnection(s"jdbc:sqlite:$path") { c =>
      update(c, "CREATE TABLE t (id INTEGER)")
    }
    withConnection(s"jdbc:sqlite:$path?open_mode=1") { c =>
      assertEquals(queryString(c, "SELECT count(*) FROM t"), "0")
      intercept[SQLException](update(c, "INSERT INTO t VALUES (1)"))
    }
  }

  test("opening a missing file read-only throws") {
    val path = tempDb()
    java.io.File(path).delete()
    intercept[SQLException](
      DriverManager.getConnection(s"jdbc:sqlite:$path?open_mode=1")
    )
  }

  test("transaction_mode=EXCLUSIVE locks out readers") {
    val path = tempDb()
    withConnection(s"jdbc:sqlite:$path") { c =>
      update(c, "CREATE TABLE t (id INTEGER)")
    }
    withConnection(s"jdbc:sqlite:$path?transaction_mode=EXCLUSIVE") { writer =>
      writer.setAutoCommit(false)
      withConnection(s"jdbc:sqlite:$path?busy_timeout=0") { reader =>
        intercept[SQLException](queryString(reader, "SELECT count(*) FROM t"))
      }
    }
  }

  test("the default DEFERRED transaction lets readers in") {
    val path = tempDb()
    withConnection(s"jdbc:sqlite:$path") { c =>
      update(c, "CREATE TABLE t (id INTEGER)")
    }
    withConnection(s"jdbc:sqlite:$path") { writer =>
      writer.setAutoCommit(false)
      withConnection(s"jdbc:sqlite:$path?busy_timeout=0") { reader =>
        assertEquals(queryString(reader, "SELECT count(*) FROM t"), "0")
      }
    }
  }

  test("limit_attached from the URL") {
    withConnection("jdbc:sqlite::memory:?limit_attached=0") { c =>
      intercept[SQLException](update(c, "ATTACH ':memory:' AS other"))
    }
  }

  test("getConnection with user and password") {
    val c = DriverManager.getConnection("jdbc:sqlite::memory:", "user", "pw")
    try assertEquals(queryString(c, "SELECT 1"), "1")
    finally c.close()
  }
}
