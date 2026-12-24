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

package com.github.lolgab.jdbc.internal

import scala.scalanative.posix.time.*
import scala.scalanative.posix.timeOps.*
import scala.scalanative.unsafe.*

/** Local time through libc: Scala Native has no TimeZone or Calendar. */
object LocalDateTimes {

  /** `month` is 1-12. */
  final class Fields(
      val year: Int,
      val month: Int,
      val day: Int,
      val hour: Int,
      val minute: Int,
      val second: Int,
      val millis: Int
  )

  def fields(epochMillis: Long): Fields = {
    val time = stackalloc[time_t]()
    !time = Math.floorDiv(epochMillis, 1000L).toSize
    val tm = stackalloc[tm]()
    localtime_r(time, tm)
    Fields(
      tm.tm_year + 1900,
      tm.tm_mon + 1,
      tm.tm_mday,
      tm.tm_hour,
      tm.tm_min,
      tm.tm_sec,
      Math.floorMod(epochMillis, 1000L).toInt
    )
  }

  /** Out of range fields carry over, like a lenient Calendar. */
  def epochMillis(
      year: Int,
      month: Int,
      day: Int,
      hour: Int,
      minute: Int,
      second: Int,
      millis: Long
  ): Long = {
    val tm = stackalloc[tm]()
    tm.tm_year = year - 1900
    tm.tm_mon = month - 1
    tm.tm_mday = day
    tm.tm_hour = hour
    tm.tm_min = minute
    tm.tm_sec = second
    tm.tm_isdst = -1
    mktime(tm).toLong * 1000L + millis
  }

  def pad(value: Int, width: Int): String = {
    val digits = Integer.toString(Math.abs(value))
    val sign = if (value < 0) "-" else ""
    if (digits.length >= width) sign + digits
    else sign + "0" * (width - digits.length) + digits
  }
}
