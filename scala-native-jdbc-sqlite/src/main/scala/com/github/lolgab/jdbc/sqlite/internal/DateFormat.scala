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
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.ResolverStyle
import java.time.temporal.ChronoField
import java.time.temporal.TemporalQueries
import com.github.lolgab.jdbc.internal.LocalDateTimes

private[sqlite] final class DateFormat private (
    formatter: DateTimeFormatter,
    parser: DateTimeFormatter
) {
  def format(epochMillis: Long): String =
    formatter.format(LocalDateTimes.toOffset(epochMillis))

  /** Missing date fields default to 1970-01-01, a missing time to midnight and
    * a missing offset to local time. Throws DateTimeException.
    */
  def parse(text: String): Long = {
    val parsed = parser.parse(text)
    def field(f: ChronoField, default: Int): Int =
      if (parsed.isSupported(f)) parsed.getLong(f).toInt else default
    // STRICT leaves "yyyy" unresolved without an era.
    val date = parsed.query(TemporalQueries.localDate()) match {
      case null =>
        LocalDate.of(
          field(ChronoField.YEAR, field(ChronoField.YEAR_OF_ERA, 1970)),
          field(ChronoField.MONTH_OF_YEAR, 1),
          field(ChronoField.DAY_OF_MONTH, 1)
        )
      case date => date
    }
    val time = parsed.query(TemporalQueries.localTime())
    val local =
      LocalDateTime.of(date, if (time == null) LocalTime.MIDNIGHT else time)
    val offset = parsed.query(TemporalQueries.offset())
    if (offset == null) LocalDateTimes.toEpochMillis(local)
    else local.toInstant(offset).toEpochMilli()
  }
}

private[sqlite] object DateFormat {
  val defaultPattern = "yyyy-MM-dd HH:mm:ss.SSS"

  // Also reads SQLite's datetime() text, which has no fraction.
  val default: DateFormat = new DateFormat(
    DateTimeFormatter.ofPattern(defaultPattern),
    DateTimeFormatterBuilder()
      .appendPattern("yyyy-MM-dd HH:mm:ss")
      .appendFraction(ChronoField.NANO_OF_SECOND, 0, 9, true)
      .toFormatter()
      .withResolverStyle(ResolverStyle.STRICT)
  )

  def apply(pattern: String): DateFormat =
    if (pattern == defaultPattern) default
    else
      try {
        val formatter = DateTimeFormatter
          .ofPattern(pattern)
          .withResolverStyle(ResolverStyle.STRICT)
        new DateFormat(formatter, formatter)
      } catch {
        case e: IllegalArgumentException =>
          throw SQLException(s"Invalid date_string_format: $pattern", e)
      }
}
