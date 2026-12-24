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

/** ResultSetMetaData, checked against xerial. */
class ResultSetMetaDataTest extends munit.FunSuite {

  private def connection(): Connection = {
    val c = DriverManager.getConnection("jdbc:sqlite::memory:")
    val s = c.createStatement()
    s.executeUpdate(
      """CREATE TABLE t (
        |  id INTEGER PRIMARY KEY,
        |  name VARCHAR(20) NOT NULL,
        |  price DECIMAL(10, 2),
        |  data BLOB,
        |  flag BOOLEAN,
        |  created DATETIME,
        |  big BIGINT
        |)""".stripMargin
    )
    s.executeUpdate(
      "INSERT INTO t VALUES (1, 'a', 1.5, x'00', 1, '2024-01-01', 5000000000)"
    )
    s.close()
    c
  }

  private val query =
    "SELECT id, name AS label, price, data, flag, created, big, 1 + 1 AS expr, CAST(name AS TEXT) AS c FROM t"

  private def withRow[A](f: ResultSetMetaData => A): A = {
    val c = connection()
    try {
      val rs = c.createStatement().executeQuery(query)
      assert(rs.next())
      f(rs.getMetaData())
    } finally c.close()
  }

  test("column count, names and labels") {
    withRow { m =>
      assertEquals(m.getColumnCount(), 9)
      assertEquals(m.getColumnName(1), "id")
      assertEquals(m.getColumnName(2), "label")
      assertEquals(m.getColumnLabel(2), "label")
      assertEquals(m.getColumnName(8), "expr")
    }
  }

  test("column type names") {
    withRow { m =>
      assertEquals(
        (1 to 9).map(m.getColumnTypeName).toList,
        List(
          "INTEGER",
          "VARCHAR",
          "DECIMAL",
          "BLOB",
          "BOOLEAN",
          "DATETIME",
          "BIGINT",
          "INTEGER",
          "TEXT"
        )
      )
    }
  }

  test("column types") {
    withRow { m =>
      assertEquals(
        (1 to 9).map(m.getColumnType).toList,
        List(
          Types.INTEGER,
          Types.VARCHAR,
          Types.DECIMAL,
          Types.BLOB,
          Types.BOOLEAN,
          Types.DATE,
          Types.BIGINT,
          Types.INTEGER,
          Types.VARCHAR
        )
      )
    }
  }

  test("column class names") {
    withRow { m =>
      assertEquals(m.getColumnClassName(1), "java.lang.Integer")
      assertEquals(m.getColumnClassName(2), "java.lang.String")
      assertEquals(m.getColumnClassName(3), "java.lang.Double")
      assertEquals(m.getColumnClassName(4), "java.lang.Object")
      assertEquals(m.getColumnClassName(7), "java.lang.Long")
    }
  }

  test("precision, scale and signedness") {
    withRow { m =>
      assertEquals(m.getPrecision(2), 20)
      assertEquals(m.getScale(2), 0)
      assertEquals(m.getPrecision(3), 10)
      assertEquals(m.getScale(3), 2)
      assertEquals(m.getPrecision(1), 0)
      assert(m.isSigned(1))
      assert(!m.isSigned(2))
    }
  }

  test("declared types are known before the first row") {
    val c = connection()
    try {
      val m = c.createStatement().executeQuery(query).getMetaData()
      assertEquals(m.getColumnCount(), 9)
      assertEquals(m.getColumnTypeName(2), "VARCHAR")
      assertEquals(m.getColumnType(2), Types.VARCHAR)
      assertEquals(m.getColumnType(5), Types.BOOLEAN)
    } finally c.close()
  }

  test("PreparedStatement.getMetaData before executing") {
    val c = connection()
    try {
      val p = c.prepareStatement("SELECT id, name FROM t WHERE id = ?")
      val m = p.getMetaData()
      assertEquals(m.getColumnCount(), 2)
      assertEquals(m.getColumnName(2), "name")
      assertEquals(m.getColumnTypeName(1), "INTEGER")
    } finally c.close()
  }

  test("a column out of range throws") {
    withRow { m =>
      intercept[SQLException](m.getColumnName(0))
      intercept[SQLException](m.getColumnType(10))
    }
  }

  test("metadata of a closed ResultSet throws") {
    val c = connection()
    try {
      val rs = c.createStatement().executeQuery(query)
      val m = rs.getMetaData()
      rs.close()
      intercept[SQLException](m.getColumnCount())
    } finally c.close()
  }
}
