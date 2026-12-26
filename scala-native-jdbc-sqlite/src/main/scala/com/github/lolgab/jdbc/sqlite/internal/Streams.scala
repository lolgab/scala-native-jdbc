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

package com.github.lolgab.jdbc.sqlite.internal

import java.io.{ByteArrayOutputStream, IOException, InputStream, Reader}
import java.nio.charset.StandardCharsets
import java.sql.{SQLException, SQLFeatureNotSupportedException}

object Streams {

  def intLength(length: Long): Int =
    if (length < 0 || length > Int.MaxValue) {
      throw SQLFeatureNotSupportedException(
        "Data must have a length between 0 and Integer.MAX_VALUE"
      )
    } else length.toInt

  def readBytes(in: InputStream, length: Int): Array[Byte] =
    if (in == null) null
    else {
      if (length < 0) {
        throw SQLException(
          "Error reading stream. Length should be non-negative"
        )
      }
      val bytes = new Array[Byte](length)
      try {
        var total = 0
        while (total < length) {
          val read = in.read(bytes, total, length - total)
          if (read == -1) throw IOException("End of stream has been reached")
          total += read
        }
        bytes
      } catch {
        case e: IOException => throw SQLException("Error reading stream", e)
      }
    }

  def readAll(in: InputStream): Array[Byte] =
    if (in == null) null
    else {
      val out = ByteArrayOutputStream()
      val buffer = new Array[Byte](8192)
      try {
        var read = in.read(buffer)
        while (read > 0) {
          out.write(buffer, 0, read)
          read = in.read(buffer)
        }
        out.toByteArray()
      } catch {
        case e: IOException => throw SQLException("Error reading stream", e)
      }
    }

  def readChars(reader: Reader, length: Int): String =
    if (reader == null) null
    else {
      val sb = new java.lang.StringBuilder()
      val buffer = new Array[Char](8192)
      try {
        var remaining = length
        var read = reader.read(buffer, 0, math.min(remaining, buffer.length))
        while (read > 0) {
          sb.append(buffer, 0, read)
          remaining -= read
          read = reader.read(buffer, 0, math.min(remaining, buffer.length))
        }
        sb.toString
      } catch {
        case e: IOException =>
          throw SQLException(
            s"Cannot read from character stream, exception message: ${e.getMessage}"
          )
      }
    }

  def utf8(bytes: Array[Byte]): String =
    if (bytes == null) null else String(bytes, StandardCharsets.UTF_8)
}
