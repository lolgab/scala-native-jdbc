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

import java.time.Instant
import java.time.LocalDateTime
import com.github.lolgab.jdbc.internal.LocalDateTimes
import com.github.lolgab.jdbc.internal.LocalDateTimes.pad

/** A java.util.Date with nanosecond precision.
  *
  * The superclass keeps the whole milliseconds: Scala Native's Date reads its
  * field directly in equals, before and after.
  */
class Timestamp(time: Long) extends java.util.Date(time) {
  private var nanos: Int = millisOfSecond(time) * 1000000

  def this() = this(System.currentTimeMillis())

  def getNanos(): Int = nanos

  def setNanos(n: Int): Unit = {
    if (n < 0 || n > 999999999) {
      throw IllegalArgumentException("nanos > 999999999 or < 0")
    }
    nanos = n
    super.setTime(Math.floorDiv(super.getTime(), 1000L) * 1000L + n / 1000000)
  }

  override def setTime(time: Long): Unit = {
    super.setTime(time)
    nanos = millisOfSecond(time) * 1000000
  }

  def equals(ts: Timestamp): Boolean =
    ts != null && getTime() == ts.getTime() && nanos == ts.nanos

  override def equals(obj: Any): Boolean = obj match {
    case ts: Timestamp => equals(ts)
    case _             => false
  }

  override def hashCode(): Int = super.hashCode()

  def compareTo(ts: Timestamp): Int = {
    val byTime = java.lang.Long.compare(getTime(), ts.getTime())
    if (byTime != 0) byTime else Integer.compare(nanos, ts.nanos)
  }

  override def compareTo(o: java.util.Date): Int = o match {
    case ts: Timestamp => compareTo(ts)
    case _             => compareTo(Timestamp(o.getTime()))
  }

  def toLocalDateTime(): LocalDateTime =
    LocalDateTimes.toLocal(getTime()).withNano(nanos)

  override def toInstant(): Instant =
    Instant.ofEpochSecond(Math.floorDiv(getTime(), 1000L), nanos)

  def before(ts: Timestamp): Boolean = compareTo(ts) < 0

  def after(ts: Timestamp): Boolean = compareTo(ts) > 0

  /** `yyyy-mm-dd hh:mm:ss.fffffffff` in the local time zone, without trailing
    * zeros in the fraction.
    */
  override def toString(): String = {
    val t = toLocalDateTime()
    val fraction =
      if (nanos == 0) "0"
      else {
        val digits = pad(nanos, 9)
        var end = digits.length
        while (digits.charAt(end - 1) == '0') end -= 1
        digits.substring(0, end)
      }
    s"${pad(t.getYear(), 4)}-${pad(t.getMonthValue(), 2)}-${pad(t.getDayOfMonth(), 2)} " +
      s"${pad(t.getHour(), 2)}:${pad(t.getMinute(), 2)}:${pad(t.getSecond(), 2)}.$fraction"
  }

  private def millisOfSecond(time: Long): Int =
    Math.floorMod(time, 1000L).toInt
}

object Timestamp {
  private val format =
    """(\d{4})-(\d{1,2})-(\d{1,2}) (\d{1,2}):(\d{1,2}):(\d{1,2})(?:\.(\d{1,9}))?""".r

  /** Parses `yyyy-[m]m-[d]d hh:mm:ss[.f...]` in the local time zone. */
  def valueOf(s: String): Timestamp = s.trim match {
    case format(year, month, day, hour, minute, second, fraction)
        if month.toInt >= 1 && month.toInt <= 12 &&
          day.toInt >= 1 && day.toInt <= 31 =>
      val nanos =
        if (fraction == null) 0 else (fraction + "00000000").take(9).toInt
      val millis = LocalDateTimes.epochMillis(
        year.toInt,
        month.toInt,
        day.toInt,
        hour.toInt,
        minute.toInt,
        second.toInt,
        0
      )
      val timestamp = Timestamp(millis)
      timestamp.setNanos(nanos)
      timestamp
    case _ =>
      throw IllegalArgumentException(
        "Timestamp format must be yyyy-mm-dd hh:mm:ss[.fffffffff]"
      )
  }

  def valueOf(dateTime: LocalDateTime): Timestamp = {
    val timestamp = Timestamp(LocalDateTimes.toEpochMillis(dateTime))
    timestamp.setNanos(dateTime.getNano())
    timestamp
  }

  def from(instant: Instant): Timestamp = {
    val timestamp = Timestamp(instant.toEpochMilli())
    timestamp.setNanos(instant.getNano())
    timestamp
  }
}
