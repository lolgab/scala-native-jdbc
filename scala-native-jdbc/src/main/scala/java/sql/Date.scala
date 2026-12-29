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

package java.sql

import java.time.LocalDate
import com.github.lolgab.jdbc.internal.LocalDateTimes
import com.github.lolgab.jdbc.internal.LocalDateTimes.pad

/** A date without time of day, in the local time zone. */
class Date(date: Long) extends java.util.Date(date) {
  def toLocalDate(): LocalDate = LocalDateTimes.toLocal(getTime()).toLocalDate()

  override def toString(): String = {
    val d = toLocalDate()
    s"${pad(d.getYear(), 4)}-${pad(d.getMonthValue(), 2)}-${pad(d.getDayOfMonth(), 2)}"
  }
}

object Date {
  private val format = """(\d{4})-(\d{1,2})-(\d{1,2})""".r

  /** Parses `yyyy-[m]m-[d]d` as local midnight. */
  def valueOf(s: String): Date = s match {
    case format(year, month, day)
        if month.toInt >= 1 && month.toInt <= 12 &&
          day.toInt >= 1 && day.toInt <= 31 =>
      Date(
        LocalDateTimes.epochMillis(
          year.toInt,
          month.toInt,
          day.toInt,
          0,
          0,
          0,
          0
        )
      )
    case _ => throw IllegalArgumentException()
  }

  def valueOf(date: LocalDate): Date =
    Date(LocalDateTimes.toEpochMillis(date.atStartOfDay()))
}
