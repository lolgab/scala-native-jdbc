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
import scala.Array

class StringsAndBytesTest extends munit.FunSuite {

  private def withTable[A](f: Connection => A): A = {
    val c = DriverManager.getConnection("jdbc:sqlite::memory:")
    try {
      c.createStatement().executeUpdate("CREATE TABLE s (id INTEGER, v)")
      f(c)
    } finally c.close()
  }

  private def roundTripString(
      c: Connection,
      value: String
  ): (String, Boolean) = {
    val insert = c.prepareStatement("INSERT INTO s (id, v) VALUES (1, ?)")
    insert.setString(1, value)
    insert.executeUpdate()
    insert.close()
    val select = c.prepareStatement("SELECT v FROM s WHERE id = 1")
    val rs = select.executeQuery()
    assert(rs.next())
    val result = (rs.getString(1), rs.wasNull())
    select.close()
    c.createStatement().executeUpdate("DELETE FROM s")
    result
  }

  private val strings = List(
    "plain ascii",
    "a\u0000b",
    "\u0000",
    "é",
    "日本",
    "😀",
    "",
    "mixed: a\u0000é日本😀z",
    "x" * 10000 + "é" * 1000 + "😀" * 1000
  )

  for (value <- strings) {
    test(s"setString/getString round-trip: ${value
        .take(20)
        .map(c => if (c < ' ') '·' else c)}") {
      withTable { c =>
        assertEquals(roundTripString(c, value), (value, false))
      }
    }
  }

  test("an unpaired surrogate is stored as '?'") {
    withTable { c =>
      assertEquals(roundTripString(c, "a\uD800b"), ("a?b", false))
      assertEquals(roundTripString(c, "a\uDC00b"), ("a?b", false))
      assertEquals(roundTripString(c, "\uD83D"), ("?", false))
      assertEquals(roundTripString(c, "😀\uDE00"), ("😀?", false))
    }
  }

  test("setString(null) stores NULL") {
    withTable { c =>
      assertEquals(roundTripString(c, null), (null, true))
    }
  }

  test("strings are stored as UTF-8 with their full length") {
    withTable { c =>
      val p = c.prepareStatement(
        "SELECT length(CAST(?1 AS BLOB)), hex(?1), typeof(?1)"
      )
      p.setString(1, "a\u0000é😀")
      val rs = p.executeQuery()
      assert(rs.next())
      assertEquals(rs.getInt(1), 1 + 1 + 2 + 4)
      assertEquals(rs.getString(2), "6100C3A9F09F9880")
      assertEquals(rs.getString(3), "text")
      p.close()
    }
  }

  test("getString reads text with NUL from a plain Statement") {
    withTable { c =>
      val rs = c
        .createStatement()
        .executeQuery("SELECT 'a' || char(0) || 'b', char(233, 0, 26085)")
      assert(rs.next())
      assertEquals(rs.getString(1), "a\u0000b")
      assertEquals(rs.getString(2), "é\u0000日")
    }
  }

  test("getString replaces bytes that are not UTF-8 with U+FFFD") {
    withTable { c =>
      val rs = c
        .createStatement()
        .executeQuery("SELECT CAST(x'61ff62' AS TEXT)")
      assert(rs.next())
      // How many U+FFFD a longer malformed sequence gives differs between
      // decoders, xerial's included; a lone 0xFF is one everywhere.
      assertEquals(rs.getString(1), "a\uFFFDb")
    }
  }

  test("getString of numbers") {
    withTable { c =>
      val rs = c.createStatement().executeQuery("SELECT 42, 1.5, NULL")
      assert(rs.next())
      assertEquals(rs.getString(1), "42")
      assertEquals(rs.getString(2), "1.5")
      assertEquals(rs.getString(3), null)
      assert(rs.wasNull())
    }
  }

  private def roundTripBytes(c: Connection, value: Array[Byte]): Array[Byte] = {
    val insert = c.prepareStatement("INSERT INTO s (id, v) VALUES (2, ?)")
    insert.setBytes(1, value)
    insert.executeUpdate()
    insert.close()
    val select = c.prepareStatement("SELECT v FROM s WHERE id = 2")
    val rs = select.executeQuery()
    assert(rs.next())
    val result = rs.getBytes(1)
    select.close()
    c.createStatement().executeUpdate("DELETE FROM s")
    result
  }

  test("setBytes/getBytes round-trip") {
    withTable { c =>
      val all = Array.tabulate[Byte](256)(_.toByte)
      assertEquals(roundTripBytes(c, all).toList, all.toList)
      val big = Array.tabulate[Byte](100000)(i => (i * 31).toByte)
      assertEquals(roundTripBytes(c, big).toList, big.toList)
      assertEquals(roundTripBytes(c, Array[Byte](0)).toList, List[Byte](0))
    }
  }

  test("setBytes with an empty array stores an empty blob") {
    withTable { c =>
      val p = c.prepareStatement("SELECT typeof(?1), length(?1)")
      p.setBytes(1, Array.emptyByteArray)
      val rs = p.executeQuery()
      assert(rs.next())
      assertEquals(rs.getString(1), "blob")
      assertEquals(rs.getInt(2), 0)
      p.close()
      assertEquals(roundTripBytes(c, Array.emptyByteArray).toList, Nil)
    }
  }

  test("setBytes(null) stores NULL") {
    withTable { c =>
      assertEquals(roundTripBytes(c, null), null)
    }
  }
}
