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

package com.github.lolgab.jdbc.sqlite

import java.sql.*
import java.util.Properties

class DateFormatTest extends munit.FunSuite {

  private def connection(settings: (String, String)*): Connection = {
    val props = Properties()
    settings.foreach((k, v) => props.setProperty(k, v))
    DriverManager.getConnection("jdbc:sqlite::memory:", props)
  }

  private def timestamp(c: Connection, text: String): Timestamp = {
    val p = c.prepareStatement("SELECT ?")
    p.setString(1, text)
    val rs = p.executeQuery()
    assert(rs.next())
    rs.getTimestamp(1)
  }

  test("the default format reads any fraction length") {
    val c = connection()
    try {
      assertEquals(
        timestamp(c, "2024-01-15 10:20:30.1").toString,
        "2024-01-15 10:20:30.1"
      )
      assertEquals(
        timestamp(c, "2024-01-15 10:20:30.123456").toString,
        "2024-01-15 10:20:30.123"
      )
    } finally c.close()
  }

  test("invalid or partly matching text throws") {
    val c = connection()
    try
      for (
        text <- List(
          "2024-13-45 25:61:61.999",
          "2024-02-30 10:20:30",
          "2024-01-15 10:20:30.123Z",
          "2024-1-5 1:2:3.4"
        )
      )
        intercept[SQLException](timestamp(c, text))
    finally c.close()
  }

  test("getObject with a java.time type throws SQLException for bad text") {
    val c = connection()
    try {
      val p = c.prepareStatement("SELECT 'x'")
      val rs = p.executeQuery()
      assert(rs.next())
      intercept[SQLException](rs.getObject(1, classOf[java.time.LocalDate]))
    } finally c.close()
  }

  test("a format with an offset") {
    val c = connection(
      "date_class" -> "TEXT",
      "date_string_format" -> "yyyy-MM-dd'T'HH:mm:ssXXX"
    )
    try {
      assertEquals(
        timestamp(c, "2024-01-15T10:20:30Z").getTime(),
        1705314030000L
      )
      assertEquals(
        timestamp(c, "2024-01-15T12:20:30+02:00").getTime(),
        1705314030000L
      )
      val p = c.prepareStatement("SELECT ?")
      p.setTimestamp(1, Timestamp(1705314030000L))
      val rs = p.executeQuery()
      assert(rs.next())
      assertEquals(rs.getTimestamp(1).getTime(), 1705314030000L)
    } finally c.close()
  }

  test("a format without a day or a time") {
    val month = connection("date_string_format" -> "yyyy-MM")
    try
      assertEquals(
        timestamp(month, "2024-03").toString,
        "2024-03-01 00:00:00.0"
      )
    finally month.close()
    val time = connection("date_string_format" -> "HH:mm")
    try
      assertEquals(timestamp(time, "10:20").toString, "1970-01-01 10:20:00.0")
    finally time.close()
  }

  test("an invalid date_string_format fails to connect") {
    intercept[SQLException](connection("date_string_format" -> "yyyy{"))
  }
}
