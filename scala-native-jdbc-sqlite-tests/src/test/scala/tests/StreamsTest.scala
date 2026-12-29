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

import java.io.*
import java.nio.charset.StandardCharsets
import java.sql.*
import scala.Array

class StreamsTest extends munit.FunSuite {

  private def connection(): Connection = {
    val c = DriverManager.getConnection("jdbc:sqlite::memory:")
    c.createStatement().executeUpdate("CREATE TABLE t (id INTEGER, v)")
    c
  }

  private def stored(
      c: Connection
  )(bind: PreparedStatement => Unit): ResultSet = {
    c.createStatement().executeUpdate("DELETE FROM t")
    val p = c.prepareStatement("INSERT INTO t VALUES (1, ?)")
    bind(p)
    p.executeUpdate()
    val rs = c.createStatement().executeQuery("SELECT v, typeof(v) FROM t")
    assert(rs.next())
    rs
  }

  private def bytes(in: InputStream): List[Byte] = {
    val out = ByteArrayOutputStream()
    var b = in.read()
    while (b != -1) { out.write(b); b = in.read() }
    out.toByteArray().toList
  }

  private def text(reader: Reader): String = {
    val sb = new StringBuilder
    var ch = reader.read()
    while (ch != -1) { sb += ch.toChar; ch = reader.read() }
    sb.result()
  }

  private def in(data: Array[Byte]) = ByteArrayInputStream(data)

  test("binary streams are stored as blobs") {
    val c = connection()
    try {
      val data = Array[Byte](1, 2, 3, 4, 5)
      var rs = stored(c)(_.setBinaryStream(1, in(data), 3))
      assertEquals(rs.getString(2), "blob")
      assertEquals(rs.getBytes(1).toList, List[Byte](1, 2, 3))
      assertEquals(bytes(rs.getBinaryStream(1)), List[Byte](1, 2, 3))
      assertEquals(bytes(rs.getBinaryStream("v")), List[Byte](1, 2, 3))
      rs = stored(c)(_.setBinaryStream(1, in(data)))
      assertEquals(rs.getBytes(1).toList, data.toList)
      rs = stored(c)(_.setBinaryStream(1, in(data), 5L))
      assertEquals(rs.getBytes(1).toList, data.toList)
      rs = stored(c)(_.setBlob(1, in(data)))
      assertEquals(rs.getBytes(1).toList, data.toList)
      rs = stored(c)(_.setBlob(1, in(data), 2L))
      assertEquals(rs.getBytes(1).toList, List[Byte](1, 2))
    } finally c.close()
  }

  test("a stream shorter than its length fails") {
    val c = connection()
    try {
      val p = c.prepareStatement("INSERT INTO t VALUES (1, ?)")
      intercept[SQLException](p.setBinaryStream(1, in(Array[Byte](1)), 2))
      intercept[SQLFeatureNotSupportedException](
        p.setBinaryStream(1, in(Array[Byte](1)), -1L)
      )
    } finally c.close()
  }

  test("character streams are stored as text") {
    val c = connection()
    try {
      var rs =
        stored(c)(_.setCharacterStream(1, StringReader("hello world"), 5))
      assertEquals(rs.getString(2), "text")
      assertEquals(rs.getString(1), "hello")
      assertEquals(text(rs.getCharacterStream(1)), "hello")
      assertEquals(text(rs.getCharacterStream("v")), "hello")
      assertEquals(text(rs.getNCharacterStream(1)), "hello")
      rs = stored(c)(_.setCharacterStream(1, StringReader("hello world")))
      assertEquals(rs.getString(1), "hello world")
      rs = stored(c)(_.setCharacterStream(1, StringReader("hello world"), 20L))
      assertEquals(rs.getString(1), "hello world")
      rs = stored(c)(_.setClob(1, StringReader("clob")))
      assertEquals(rs.getString(1), "clob")
      rs = stored(c)(_.setClob(1, StringReader("clob"), 2L))
      assertEquals(rs.getString(1), "cl")
    } finally c.close()
  }

  test("ascii and unicode streams are read as UTF-8 text") {
    val c = connection()
    try {
      val utf8 = "héllo".getBytes(StandardCharsets.UTF_8)
      var rs = stored(c)(_.setAsciiStream(1, in(utf8)))
      assertEquals(rs.getString(2), "text")
      assertEquals(rs.getString(1), "héllo")
      rs = stored(c)(_.setAsciiStream(1, in(utf8), utf8.length))
      assertEquals(rs.getString(1), "héllo")
      rs = stored(c)(_.setAsciiStream(1, in(utf8), utf8.length.toLong))
      assertEquals(rs.getString(1), "héllo")
      rs = stored(c)(_.setUnicodeStream(1, in(utf8), utf8.length))
      assertEquals(rs.getString(1), "héllo")
      assertEquals(bytes(rs.getAsciiStream(1)), "h?llo".getBytes().toList)
      assertEquals(bytes(rs.getUnicodeStream("v")), "h?llo".getBytes().toList)
    } finally c.close()
  }

  test("clobs read text") {
    val c = connection()
    try {
      val rs = stored(c)(_.setString(1, "hello world"))
      val clob = rs.getClob(1)
      assertEquals(clob.length(), 11L)
      assertEquals(clob.getSubString(1, 5), "hello")
      assertEquals(clob.getSubString(7, 100), "world")
      assertEquals(text(clob.getCharacterStream()), "hello world")
      assertEquals(bytes(clob.getAsciiStream()).length, 11)
      intercept[SQLException](clob.getSubString(0, 1))
      assertEquals(rs.getClob("v").length(), 11L)
      clob.free()
      intercept[SQLException](clob.length())
    } finally c.close()
  }

  test("null columns give null streams") {
    val c = connection()
    try {
      val rs = stored(c)(_.setNull(1, Types.BLOB))
      assertEquals(rs.getBinaryStream(1), null)
      assertEquals(rs.getCharacterStream(1), null)
      assertEquals(rs.getAsciiStream(1), null)
      assertEquals(rs.getClob(1), null)
      assert(rs.wasNull())
    } finally c.close()
  }
}
