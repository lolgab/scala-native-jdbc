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

import com.github.lolgab.jdbc.sqlite.internal.SQLiteOps.unsupported
import java.io.{
  ByteArrayInputStream,
  InputStream,
  OutputStream,
  Reader,
  StringReader,
  Writer
}
import java.nio.charset.StandardCharsets
import java.sql.{Clob, SQLException}

class SQLiteClob(private var data: String) extends Clob {

  override def length(): Long = value().length

  override def getSubString(pos: Long, length: Int): String = {
    val text = value()
    if (pos < 1) {
      throw SQLException("Position must be greater than or equal to 1")
    }
    if (length < 0) {
      throw SQLException("Length must be greater than or equal to 0")
    }
    val start = (pos - 1).toInt
    text.substring(start, math.min(start + length, text.length))
  }

  override def getCharacterStream(): Reader =
    if (data == null) null else StringReader(data)

  override def getCharacterStream(pos: Long, length: Long): Reader =
    getCharacterStream()

  override def getAsciiStream(): InputStream =
    if (data == null) null
    else ByteArrayInputStream(data.getBytes(StandardCharsets.US_ASCII))

  override def free(): Unit = data = null

  override def position(searchstr: String, start: Long): Long = unsupported()
  override def position(searchstr: Clob, start: Long): Long = unsupported()
  override def setString(pos: Long, str: String): Int = unsupported()
  override def setString(pos: Long, str: String, offset: Int, len: Int): Int =
    unsupported()
  override def setAsciiStream(pos: Long): OutputStream = unsupported()
  override def setCharacterStream(pos: Long): Writer = unsupported()
  override def truncate(len: Long): Unit = unsupported()

  private def value(): String = {
    if (data == null) throw SQLException("no data")
    data
  }
}
