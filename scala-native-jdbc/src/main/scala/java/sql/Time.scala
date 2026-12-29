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
import java.time.LocalTime
import com.github.lolgab.jdbc.internal.LocalDateTimes
import com.github.lolgab.jdbc.internal.LocalDateTimes.pad

/** A time of day, in the local time zone. */
class Time(time: Long) extends java.util.Date(time) {
  def toLocalTime(): LocalTime =
    LocalDateTimes.toLocal(getTime()).toLocalTime().withNano(0)

  override def toString(): String = {
    val t = toLocalTime()
    s"${pad(t.getHour(), 2)}:${pad(t.getMinute(), 2)}:${pad(t.getSecond(), 2)}"
  }
}

object Time {
  private val format = """(\d+):(\d+):(\d+)""".r

  /** Parses `hh:mm:ss` as a local time on 1970-01-01. */
  def valueOf(s: String): Time = s match {
    case format(hour, minute, second) =>
      Time(
        LocalDateTimes.epochMillis(
          1970,
          1,
          1,
          hour.toInt,
          minute.toInt,
          second.toInt,
          0
        )
      )
    case _ => throw IllegalArgumentException()
  }

  def valueOf(time: LocalTime): Time =
    Time(
      LocalDateTimes.toEpochMillis(
        time.withNano(0).atDate(LocalDate.of(1970, 1, 1))
      )
    )
}
