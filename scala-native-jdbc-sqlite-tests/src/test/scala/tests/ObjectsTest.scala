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

/** getObject and setObject, checked against xerial. */
class ObjectsTest extends munit.FunSuite {

  private def connection(): Connection =
    DriverManager.getConnection("jdbc:sqlite::memory:")

  private def select(c: Connection, sql: String): ResultSet = {
    val rs = c.createStatement().executeQuery(sql)
    assert(rs.next())
    rs
  }

  test("getObject maps storage classes to Java types") {
    val c = connection()
    try {
      val rs = select(
        c,
        "SELECT 42, 5000000000, 1.5, 'text', x'0102', NULL"
      )
      assertEquals(rs.getObject(1), Integer.valueOf(42): Object)
      assertEquals(rs.getObject(2), java.lang.Long.valueOf(5000000000L): Object)
      assertEquals(rs.getObject(3), java.lang.Double.valueOf(1.5): Object)
      assertEquals(rs.getObject(4), "text": Object)
      assertEquals(
        rs.getObject(5).asInstanceOf[scala.Array[Byte]].toList,
        List[Byte](1, 2)
      )
      assert(!rs.wasNull())
      assertEquals(rs.getObject(6), null)
      assert(rs.wasNull())
    } finally c.close()
  }

  test("getObject by label") {
    val c = connection()
    try {
      val rs = select(c, "SELECT 7 AS seven")
      assertEquals(rs.getObject("seven"), Integer.valueOf(7): Object)
      assertEquals(
        rs.getObject("seven", classOf[java.lang.Long]),
        java.lang.Long.valueOf(7)
      )
    } finally c.close()
  }

  test("getObject with a type") {
    val c = connection()
    try {
      val rs = select(c, "SELECT 42, 'text', 1, x'01', 2.5")
      assertEquals(
        rs.getObject(1, classOf[java.lang.Integer]),
        Integer.valueOf(42)
      )
      assertEquals(
        rs.getObject(1, classOf[java.lang.Long]),
        java.lang.Long.valueOf(42)
      )
      assertEquals(
        rs.getObject(1, classOf[java.lang.Double]),
        java.lang.Double.valueOf(42)
      )
      assertEquals(rs.getObject(1, classOf[String]), "42")
      assertEquals(rs.getObject(2, classOf[String]), "text")
      assertEquals(
        rs.getObject(3, classOf[java.lang.Boolean]),
        java.lang.Boolean.TRUE
      )
      assertEquals(
        rs.getObject(4, classOf[scala.Array[Byte]]).toList,
        List[Byte](1)
      )
      assertEquals(
        rs.getObject(5, classOf[java.lang.Float]),
        java.lang.Float.valueOf(2.5f)
      )
    } finally c.close()
  }

  test("getObject with a numeric type on text or NULL throws") {
    val c = connection()
    try {
      val rs = select(c, "SELECT 'text', NULL")
      intercept[SQLException](rs.getObject(1, classOf[java.lang.Integer]))
      intercept[SQLException](rs.getObject(2, classOf[java.lang.Long]))
    } finally c.close()
  }

  test("getShort and getByte") {
    val c = connection()
    try {
      val rs = select(c, "SELECT 300 AS n")
      assertEquals(rs.getShort(1), 300.toShort)
      assertEquals(rs.getByte("n"), 300.toByte)
    } finally c.close()
  }

  private def storedAs(c: Connection, value: Object): (String, String) = {
    val p = c.prepareStatement("SELECT typeof(?1), CAST(?1 AS TEXT)")
    p.setObject(1, value)
    val rs = p.executeQuery()
    assert(rs.next())
    val result = (rs.getString(1), rs.getString(2))
    p.close()
    result
  }

  test("setObject binds by Java type") {
    val c = connection()
    try {
      assertEquals(storedAs(c, null), ("null", null))
      assertEquals(storedAs(c, Integer.valueOf(42)), ("integer", "42"))
      assertEquals(
        storedAs(c, java.lang.Long.valueOf(5000000000L)),
        ("integer", "5000000000")
      )
      assertEquals(
        storedAs(c, java.lang.Short.valueOf(7.toShort)),
        ("integer", "7")
      )
      assertEquals(storedAs(c, java.lang.Float.valueOf(1.5f)), ("real", "1.5"))
      assertEquals(storedAs(c, java.lang.Double.valueOf(2.5)), ("real", "2.5"))
      assertEquals(storedAs(c, java.lang.Boolean.TRUE), ("integer", "1"))
      assertEquals(storedAs(c, scala.Array[Byte](65, 66)), ("blob", "AB"))
      assertEquals(storedAs(c, "text"), ("text", "text"))
      assertEquals(
        storedAs(c, java.math.BigDecimal("12.50")),
        ("text", "12.50")
      )
      val uuid =
        java.util.UUID.fromString("123e4567-e89b-12d3-a456-426614174000")
      assertEquals(storedAs(c, uuid), ("text", uuid.toString))
    } finally c.close()
  }

  test("setObject ignores the target SQL type") {
    val c = connection()
    try {
      val p = c.prepareStatement("SELECT typeof(?), typeof(?)")
      p.setObject(1, Integer.valueOf(1), Types.VARCHAR)
      p.setObject(2, "x", Types.INTEGER, 0)
      val rs = p.executeQuery()
      assert(rs.next())
      assertEquals(rs.getString(1), "integer")
      assertEquals(rs.getString(2), "text")
    } finally c.close()
  }

  test("setShort and setByte bind integers") {
    val c = connection()
    try {
      val p = c.prepareStatement("SELECT typeof(?), ?2")
      p.setShort(1, 3.toShort)
      p.setByte(2, 4.toByte)
      val rs = p.executeQuery()
      assert(rs.next())
      assertEquals(rs.getString(1), "integer")
      assertEquals(rs.getInt(2), 4)
    } finally c.close()
  }
}
