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
import java.sql.SQLFeatureNotSupportedException
import org.sqlite.{SQLiteErrorCode, SQLiteException}

import com.github.lolgab.jdbc.internal.LocalDateTimes

import scala.scalanative.libc.string.memcpy
import scala.scalanative.unsafe.*
import scala.scalanative.unsigned.*

import aliases.*
import constants.*
import structs.*
import functions.*

object SQLiteOps {

  def unsupported(): Nothing =
    throw SQLFeatureNotSupportedException("Not supported by the SQLite driver")

  def checkFetchSize(rows: Int, maxRows: Int): Unit =
    if (rows < 0 || (maxRows != 0 && rows > maxRows)) {
      throw SQLException(s"Fetch size $rows out of bounds $maxRows")
    }

  def unwrap[T](self: AnyRef, iface: Class[T]): T =
    if (iface.isInstance(self)) self.asInstanceOf[T]
    else throw SQLException(s"Does not wrap ${iface.getName}")
  def createStatementHandle(db: Ptr[sqlite3], sql: String)(using
      Zone
  ): Ptr[sqlite3_stmt] = {
    val stmtPtr = alloc[Ptr[sqlite3_stmt]]()
    val result =
      sqlite3_prepare_v3(db, toCString(sql), -1, 0.toUInt, stmtPtr, null)
    if (result != SQLITE_OK) {
      throw sqliteException(db)
    }
    !stmtPtr
  }

  def withStatement[A](db: Ptr[sqlite3], sql: String)(
      f: Ptr[sqlite3_stmt] => A
  )(using Zone): A = {
    val stmt = createStatementHandle(db, sql)
    try {
      f(stmt)
    } finally {
      sqlite3_finalize(stmt)
    }
  }

  def step(db: Ptr[sqlite3], stmt: Ptr[sqlite3_stmt]): Boolean = {
    val result = sqlite3_step(stmt)
    result match {
      case SQLITE_ROW  => true
      case SQLITE_DONE => false
      case _           => throw sqliteException(db)
    }
  }

  def getString(stmt: Ptr[sqlite3_stmt], col: Int): String = {
    if (sqlite3_column_type(stmt, col) == SQLITE_NULL) null
    else {
      // column_text before column_bytes, as SQLite documents.
      val text = sqlite3_column_text(stmt, col).asInstanceOf[Ptr[Byte]]
      val length = sqlite3_column_bytes(stmt, col)
      if (text == null && length > 0)
        throw SQLException("Out of memory while reading a text column")
      Utf8.decode(text, length)
    }
  }

  def getInt(stmt: Ptr[sqlite3_stmt], col: Int): Int = {
    sqlite3_column_int(stmt, col)
  }

  def getLong(stmt: Ptr[sqlite3_stmt], col: Int): Long = {
    sqlite3_column_int64(stmt, col).value
  }

  def getDouble(stmt: Ptr[sqlite3_stmt], col: Int): Double = {
    sqlite3_column_double(stmt, col)
  }

  def getBytes(stmt: Ptr[sqlite3_stmt], col: Int): scala.Array[Byte] = {
    if (sqlite3_column_type(stmt, col) == SQLITE_NULL) null
    else {
      // A zero-length blob comes back as a NULL pointer.
      val blob = sqlite3_column_blob(stmt, col)
      val size = sqlite3_column_bytes(stmt, col)
      val arr = new scala.Array[Byte](size)
      if (size > 0) {
        if (blob == null)
          throw SQLException("Out of memory while reading a blob column")
        memcpy(arr.at(0), blob, size.toCSize)
      }
      arr
    }
  }

  def bindString(
      db: Ptr[sqlite3],
      stmt: Ptr[sqlite3_stmt],
      idx: Int,
      value: String
  ): Unit =
    if (value == null) checkResult(db, sqlite3_bind_null(stmt, idx))
    else {
      val bytes = Utf8.encode(value)
      // A NULL pointer would bind NULL.
      val ptr = if (bytes.length == 0) emptyCString else bytes.at(0)
      checkResult(
        db,
        sqlite3_bind_text(stmt, idx, ptr, bytes.length, SQLITE_TRANSIENT)
      )
    }

  private val emptyCString: CString = c""

  def bindInt(
      db: Ptr[sqlite3],
      stmt: Ptr[sqlite3_stmt],
      idx: Int,
      value: Int
  ): Unit = {
    checkResult(db, sqlite3_bind_int(stmt, idx, value))
  }

  def bindLong(
      db: Ptr[sqlite3],
      stmt: Ptr[sqlite3_stmt],
      idx: Int,
      value: Long
  ): Unit = {
    checkResult(db, sqlite3_bind_int64(stmt, idx, sqlite_int64(value)))
  }

  def bindDouble(
      db: Ptr[sqlite3],
      stmt: Ptr[sqlite3_stmt],
      idx: Int,
      value: Double
  ): Unit = {
    checkResult(db, sqlite3_bind_double(stmt, idx, value))
  }

  def bindBytes(
      db: Ptr[sqlite3],
      stmt: Ptr[sqlite3_stmt],
      idx: Int,
      value: scala.Array[Byte]
  ): Unit = {
    val result =
      if (value == null) sqlite3_bind_null(stmt, idx)
      // An empty array has no element to point at.
      else if (value.length == 0) sqlite3_bind_zeroblob(stmt, idx, 0)
      else
        sqlite3_bind_blob(
          stmt,
          idx,
          value.at(0),
          value.length,
          SQLITE_TRANSIENT
        )
    checkResult(db, result)
  }

  private def checkResult(db: Ptr[sqlite3], result: Int): Unit = {
    if (result != SQLITE_OK) {
      throw sqliteException(db)
    }
  }

  /** Reads the Julian day as local time, not UTC. */
  def julianDayToMillis(jd: Double): Long = {
    val w = jd + 0.5
    val z = w.toInt
    val f = w - z
    val a =
      if (z < 2299161) z
      else {
        val alpha = ((z - 1867216.25) / 36524.25).toInt
        z + 1 + alpha - (alpha / 4.0).toInt
      }
    val b = a + 1524
    val c = ((b - 122.1) / 365.25).toInt
    val d = (365.25 * c).toInt
    val e = ((b - d) / 30.6001).toInt
    val month = e - (if (e < 13.5) 1 else 13)
    val year = c - (if (month > 2.5) 4716 else 4715)
    val dayFraction = b - d - (30.6001 * e).toInt + f
    val day = dayFraction.toInt
    val hours = 24 * (dayFraction - day)
    val hour = hours.toInt
    val minutes = 60 * (hours - hour)
    val minute = minutes.toInt
    val seconds = 60 * (minutes - minute)
    val second = seconds.toInt
    val millis = (1000 * (seconds - second)).toInt
    LocalDateTimes.epochMillis(year, month, day, hour, minute, second, millis)
  }

  def millisToJulianDay(millis: Long): Double = millis / 86400000.0 + 2440587.5

  def sqliteException(db: Ptr[sqlite3]): SQLiteException = {
    val errorCode = sqlite3_extended_errcode(db)
    val code = SQLiteErrorCode.getErrorCode(errorCode)
    val reason = fromCString(sqlite3_errmsg(db))
    val message =
      if (code == SQLiteErrorCode.UNKNOWN_ERROR) s"$code:$errorCode ($reason)"
      else s"$code ($reason)"
    SQLiteException(message, code)
  }
}
