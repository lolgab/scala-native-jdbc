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
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.Properties

class DatesTest extends munit.FunSuite {

  private def connection(settings: (String, String)*): Connection = {
    val props = Properties()
    settings.foreach((k, v) => props.setProperty(k, v))
    DriverManager.getConnection("jdbc:sqlite::memory:", props)
  }

  private def stored(c: Connection)(bind: (PreparedStatement, Int) => Unit) = {
    val p = c.prepareStatement("SELECT typeof(?1), CAST(?1 AS TEXT)")
    bind(p, 1)
    val rs = p.executeQuery()
    assert(rs.next())
    val result = (rs.getString(1), rs.getString(2))
    p.close()
    result
  }

  private def select(c: Connection, value: Any): ResultSet = {
    val p = c.prepareStatement("SELECT ?")
    value match {
      case s: String => p.setString(1, s)
      case d: Double => p.setDouble(1, d)
      case l: Long   => p.setLong(1, l)
      case null      => p.setNull(1, Types.NULL)
    }
    val rs = p.executeQuery()
    assert(rs.next())
    rs
  }

  private val millis = 1705314030123L

  test("dates are stored as INTEGER milliseconds by default") {
    val c = connection()
    try {
      assertEquals(
        stored(c)(_.setTimestamp(_, Timestamp(millis))),
        ("integer", millis.toString)
      )
      assertEquals(
        stored(c)(_.setDate(_, Date(millis))),
        ("integer", millis.toString)
      )
      assertEquals(
        stored(c)(_.setTime(_, Time(millis))),
        ("integer", millis.toString)
      )
      assertEquals(
        stored(c)(_.setObject(_, java.util.Date(millis))),
        ("integer", millis.toString)
      )
      assertEquals(stored(c)(_.setTimestamp(_, null)), ("null", null))
    } finally c.close()
  }

  test("INTEGER dates read back as milliseconds") {
    val c = connection()
    try {
      val rs = select(c, millis)
      assertEquals(rs.getTimestamp(1).getTime(), millis)
      assertEquals(rs.getTimestamp(1).getNanos(), 123000000)
      assertEquals(rs.getDate(1).getTime(), millis)
      assertEquals(rs.getTime(1).getTime(), millis)
    } finally c.close()
  }

  test("date_precision=SECONDS") {
    val c = connection("date_precision" -> "SECONDS")
    try {
      assertEquals(
        stored(c)(_.setTimestamp(_, Timestamp(millis))),
        ("integer", "1705314030")
      )
      assertEquals(
        select(c, 1705314030L).getTimestamp(1).getTime(),
        1705314030000L
      )
    } finally c.close()
  }

  test("date_class=TEXT stores date_string_format in local time") {
    val c = connection("date_class" -> "text")
    try {
      val ts = Timestamp.valueOf("2024-01-15 10:20:30.123")
      assertEquals(
        stored(c)(_.setTimestamp(_, ts)),
        ("text", "2024-01-15 10:20:30.123")
      )
    } finally c.close()
  }

  test("date_class=REAL stores a Julian day") {
    val c = connection("date_class" -> "REAL")
    try {
      assertEquals(
        stored(c)(_.setTimestamp(_, Timestamp(0))),
        ("real", "2440587.5")
      )
    } finally c.close()
  }

  test("REAL dates read back as local time") {
    val c = connection()
    try {
      assertEquals(
        select(c, 2460324.5).getTimestamp(1).toString,
        "2024-01-15 00:00:00.0"
      )
      assertEquals(
        select(c, 2440587.5).getTimestamp(1).toString,
        "1970-01-01 00:00:00.0"
      )
    } finally c.close()
  }

  test("TEXT dates parse with date_string_format") {
    val c = connection()
    try {
      def read(text: String) = select(c, text).getTimestamp(1).toString
      assertEquals(read("2024-01-15 10:20:30.123"), "2024-01-15 10:20:30.123")
      assertEquals(read("2024-01-15 10:20:30"), "2024-01-15 10:20:30.0")
      assertEquals(
        select(c, "2024-01-15 10:20:30.5").getDate(1).toString,
        "2024-01-15"
      )
      assertEquals(
        select(c, "2024-01-15 10:20:30.5").getTime(1).toString,
        "10:20:30"
      )
    } finally c.close()
  }

  test("empty TEXT is a null date") {
    val c = connection()
    try {
      val rs = select(c, "")
      assertEquals(rs.getTimestamp(1), null)
      assertEquals(rs.getDate(1), null)
      assertEquals(rs.getTime(1), null)
    } finally c.close()
  }

  test("NULL is a null date") {
    val c = connection()
    try {
      val rs = select(c, null)
      assertEquals(rs.getTimestamp(1), null)
      assert(rs.wasNull())
    } finally c.close()
  }

  test("TEXT that does not match date_string_format throws") {
    val c = connection()
    try {
      for (
        text <- List(
          "2024-01-15",
          "abc",
          "2024-01-15T10:20:30.123",
          " 2024-01-15 10:20:30.123"
        )
      )
        intercept[SQLException](select(c, text).getTimestamp(1))
    } finally c.close()
  }

  test("a custom date_string_format") {
    val c = connection(
      "date_class" -> "TEXT",
      "date_string_format" -> "yyyy/MM/dd'T'HH-mm-ss SSS"
    )
    try {
      val ts = Timestamp.valueOf("2024-01-15 10:20:30.123")
      assertEquals(
        stored(c)(_.setTimestamp(_, ts)),
        ("text", "2024/01/15T10-20-30 123")
      )
      assertEquals(
        select(c, "2024/01/15T10-20-30 123").getTimestamp(1).toString,
        "2024-01-15 10:20:30.123"
      )
    } finally c.close()
  }

  test("unpadded and date-only formats") {
    val ts = Timestamp.valueOf("2024-01-05 01:02:03.004")
    val short = connection(
      "date_class" -> "TEXT",
      "date_string_format" -> "y-M-d H:m:s"
    )
    try
      assertEquals(
        stored(short)(_.setTimestamp(_, ts)),
        ("text", "2024-1-5 1:2:3")
      )
    finally short.close()
    val dateOnly = connection("date_string_format" -> "yyyy-MM-dd")
    try {
      assertEquals(
        select(dateOnly, "2024-01-15").getTimestamp(1).toString,
        "2024-01-15 00:00:00.0"
      )
    } finally dateOnly.close()
  }

  test("an invalid date_class fails to connect") {
    intercept[Exception](connection("date_class" -> "nope"))
  }

  test("getObject with date types and BigDecimal") {
    val c = connection()
    try {
      val rs = select(c, millis)
      assertEquals(rs.getObject(1, classOf[Timestamp]), Timestamp(millis))
      assertEquals(rs.getObject(1, classOf[Date]).getTime(), millis)
      assertEquals(rs.getObject(1, classOf[Time]).getTime(), millis)
      assertEquals(
        rs.getObject(1, classOf[java.math.BigDecimal]),
        java.math.BigDecimal(millis.toString)
      )
    } finally c.close()
  }

  test("getObject with java.time types") {
    val c = connection()
    try {
      val rs = select(c, "2024-01-15 10:20:30.123")
      assertEquals(
        rs.getObject(1, classOf[LocalDateTime]),
        LocalDateTime.of(2024, 1, 15, 10, 20, 30, 123000000)
      )
      assertEquals(
        rs.getObject(1, classOf[LocalDate]),
        LocalDate.of(2024, 1, 15)
      )
      assertEquals(
        rs.getObject(1, classOf[LocalTime]),
        LocalTime.of(10, 20, 30)
      )
      assertEquals(
        select(c, "2024-01-15").getObject(1, classOf[LocalDate]),
        LocalDate.of(2024, 1, 15)
      )
      assertEquals(
        select(c, "10:20:30").getObject(1, classOf[LocalTime]),
        LocalTime.of(10, 20, 30)
      )
      assertEquals(
        select(c, "2024-01-15T10:20:30").getObject(1, classOf[LocalDateTime]),
        LocalDateTime.of(2024, 1, 15, 10, 20, 30)
      )
      assertEquals(select(c, null).getObject(1, classOf[LocalDate]), null)
    } finally c.close()
  }

  test("setObject stores java.time values as ISO text") {
    val c = connection()
    try {
      assertEquals(
        stored(c)(_.setObject(_, LocalDate.of(2024, 1, 15))),
        ("text", "2024-01-15")
      )
      assertEquals(
        stored(c)(_.setObject(_, LocalDateTime.of(2024, 1, 15, 10, 20, 30))),
        ("text", "2024-01-15T10:20:30")
      )
    } finally c.close()
  }

  test("getBigDecimal") {
    val c = connection()
    try {
      val rs = c
        .createStatement()
        .executeQuery("SELECT 1.5, 10, '1e3', 0.1, NULL, 'x'")
      assert(rs.next())
      assertEquals(rs.getBigDecimal(1).toString, "1.5")
      assertEquals(rs.getBigDecimal(2).toString, "10")
      assertEquals(rs.getBigDecimal(3).toString, "1E+3")
      assertEquals(rs.getBigDecimal(4).toString, "0.1")
      assertEquals(rs.getBigDecimal(5), null)
      intercept[SQLException](rs.getBigDecimal(6))
    } finally c.close()
  }

  test("Timestamp keeps milliseconds and nanoseconds in step") {
    val ts = Timestamp(millis)
    assertEquals(ts.getNanos(), 123000000)
    assertEquals(ts.getTime(), millis)
    val negative = Timestamp(-1L)
    assertEquals(negative.getNanos(), 999000000)
    assertEquals(negative.getTime(), -1L)
    val half = Timestamp(1000L)
    half.setNanos(500000000)
    assertEquals(half.getTime(), 1500L)
    half.setTime(2001L)
    assertEquals(half.getNanos(), 1000000)
  }

  test("Timestamp.valueOf and toString") {
    assertEquals(
      Timestamp.valueOf("2024-01-15 10:20:30.5").toString,
      "2024-01-15 10:20:30.5"
    )
    val precise = Timestamp.valueOf("2024-01-15 10:20:30.123456789")
    assertEquals(precise.getNanos(), 123456789)
    assertEquals(precise.toString, "2024-01-15 10:20:30.123456789")
    assertEquals(
      Timestamp.valueOf("2024-01-15 10:20:30").toString,
      "2024-01-15 10:20:30.0"
    )
    intercept[IllegalArgumentException](Timestamp.valueOf("2024-01-15"))
  }

  test("Timestamp ordering and equality") {
    val a = Timestamp.valueOf("2024-01-15 10:20:30.100000001")
    val b = Timestamp.valueOf("2024-01-15 10:20:30.100000002")
    assert(a.before(b))
    assert(b.after(a))
    assert(a.compareTo(b) < 0)
    assertNotEquals(a, b)
    assertEquals(a, Timestamp.valueOf("2024-01-15 10:20:30.100000001"))
    assert(!Timestamp(0).equals(java.util.Date(0)))
  }

  test("Date and Time valueOf and toString") {
    assertEquals(Date.valueOf("2024-01-15").toString, "2024-01-15")
    assertEquals(Date.valueOf("2024-1-5").toString, "2024-01-05")
    assertEquals(Time.valueOf("10:20:30").toString, "10:20:30")
    assertEquals(
      Date.valueOf("2024-01-15").getTime(),
      Timestamp.valueOf("2024-01-15 00:00:00").getTime()
    )
    intercept[IllegalArgumentException](Date.valueOf("2024/01/15"))
  }

  test("conversions to and from java.time") {
    val local = LocalDateTime.of(2024, 1, 15, 10, 20, 30, 123456789)
    val ts = Timestamp.valueOf(local)
    assertEquals(ts.toString, "2024-01-15 10:20:30.123456789")
    assertEquals(ts.toLocalDateTime(), local)
    assertEquals(
      Timestamp(millis).toInstant(),
      Instant.ofEpochMilli(millis)
    )
    assertEquals(
      Date.valueOf(LocalDate.of(2024, 1, 15)).toLocalDate(),
      LocalDate.of(2024, 1, 15)
    )
    assertEquals(Date.valueOf(LocalDate.of(2024, 1, 15)).toString, "2024-01-15")
    assertEquals(Time.valueOf(LocalTime.of(10, 20, 30)).toString, "10:20:30")
    assertEquals(
      Time.valueOf(LocalTime.of(10, 20, 30, 500)).toLocalTime(),
      LocalTime.of(10, 20, 30)
    )
  }
}
