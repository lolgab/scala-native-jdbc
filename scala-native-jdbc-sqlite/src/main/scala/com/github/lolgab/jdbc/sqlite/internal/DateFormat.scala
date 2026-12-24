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

import java.sql.SQLException
import com.github.lolgab.jdbc.internal.LocalDateTimes
import com.github.lolgab.jdbc.internal.LocalDateTimes.pad

/** xerial's date_string_format for the numeric letters y, M, d, H, m, s and S,
  * printed and parsed like its FastDateFormat, in the local time zone.
  */
private[sqlite] final class DateFormat private (
    tokens: Array[DateFormat.Token]
) {
  import DateFormat.*

  def format(epochMillis: Long): String = {
    val f = LocalDateTimes.fields(epochMillis)
    val sb = new java.lang.StringBuilder
    tokens.foreach {
      case Literal(text)     => sb.append(text)
      case Field('y', 2)     => sb.append(pad(Math.floorMod(f.year, 100), 2))
      case Field('y', width) => sb.append(pad(f.year, math.max(width, 4)))
      case Field('M', width) => sb.append(pad(f.month, width))
      case Field('d', width) => sb.append(pad(f.day, width))
      case Field('H', width) => sb.append(pad(f.hour, width))
      case Field('m', width) => sb.append(pad(f.minute, width))
      case Field('s', width) => sb.append(pad(f.second, width))
      case Field(_, width)   => sb.append(pad(f.millis, width))
    }
    sb.toString
  }

  /** Matches a prefix of `source`; unset fields default to 1970-01-01 00:00. */
  def parse(source: String): Long = {
    // As xerial: lets "yyyy-MM-dd HH:mm:ss" text match the default format.
    val text = if (source.length == 19) source + ".000" else source
    def fail() = throw IllegalArgumentException(s"Unparseable date: \"$text\"")
    var year = 1970
    var month = 1
    var day = 1
    var hour = 0
    var minute = 0
    var second = 0
    var millis = 0L
    var pos = 0
    var i = 0
    while (i < tokens.length) {
      tokens(i) match {
        case Literal(literal) =>
          if (!text.startsWith(literal, pos)) fail()
          pos += literal.length
        case Field(letter, width) =>
          val available = digitsAt(text, pos)
          val length = if (nextIsNumber(i)) width else available
          if (length == 0 || available < length) fail()
          val value =
            try Integer.parseInt(text.substring(pos, pos + length))
            catch { case _: NumberFormatException => fail() }
          pos += length
          letter match {
            case 'y' =>
              year =
                if (width <= 2 && value < 100) twoDigitYear(value) else value
            case 'M' => month = value
            case 'd' => day = value
            case 'H' => hour = value
            case 'm' => minute = value
            case 's' => second = value
            case _   => millis = value
          }
      }
      i += 1
    }
    LocalDateTimes.epochMillis(year, month, day, hour, minute, second, millis)
  }

  private def nextIsNumber(i: Int): Boolean =
    i + 1 < tokens.length && (tokens(i + 1) match {
      case _: Field         => true
      case Literal(literal) => Character.isDigit(literal.charAt(0))
    })
}

private[sqlite] object DateFormat {
  sealed trait Token
  final case class Literal(text: String) extends Token
  final case class Field(letter: Char, width: Int) extends Token

  private val supported = Set('y', 'M', 'd', 'H', 'm', 's', 'S')

  def apply(pattern: String): DateFormat = {
    val tokens = Array.newBuilder[Token]
    var i = 0
    while (i < pattern.length) {
      val c = pattern.charAt(i)
      if (c == '\'') {
        val text = new java.lang.StringBuilder
        i += 1
        if (i < pattern.length && pattern.charAt(i) == '\'') {
          text.append('\'')
          i += 1
        } else {
          var closed = false
          while (!closed) {
            if (i >= pattern.length)
              throw SQLException(
                s"Unterminated quote in date_string_format: $pattern"
              )
            if (pattern.charAt(i) == '\'') {
              if (i + 1 < pattern.length && pattern.charAt(i + 1) == '\'') {
                text.append('\'')
                i += 2
              } else {
                closed = true
                i += 1
              }
            } else {
              text.append(pattern.charAt(i))
              i += 1
            }
          }
        }
        tokens += Literal(text.toString)
      } else if (Character.isLetter(c)) {
        var end = i
        while (end < pattern.length && pattern.charAt(end) == c) end += 1
        val width = end - i
        if (!supported(c) || (c == 'M' && width > 2))
          throw SQLException(
            s"Unsupported pattern ${pattern.substring(i, end)} in date_string_format: $pattern"
          )
        tokens += Field(c, width)
        i = end
      } else {
        tokens += Literal(c.toString)
        i += 1
      }
    }
    new DateFormat(tokens.result())
  }

  private def digitsAt(text: String, pos: Int): Int = {
    var end = pos
    while (end < text.length && Character.isDigit(text.charAt(end))) end += 1
    end - pos
  }

  // Two digit years land within 80 years before and 20 after now.
  private def twoDigitYear(value: Int): Int = {
    val centuryStart =
      LocalDateTimes.fields(System.currentTimeMillis()).year - 80
    val century = centuryStart / 100 * 100
    val trial = century + value
    if (value >= centuryStart - century) trial else trial + 100
  }
}
