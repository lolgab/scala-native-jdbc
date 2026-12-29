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
import java.sql.*
import com.github.lolgab.jdbc.sqlite.internal.SQLiteOps
import com.github.lolgab.jdbc.sqlite.internal.constants.*
import com.github.lolgab.jdbc.sqlite.internal.structs.*
import com.github.lolgab.jdbc.sqlite.internal.functions.*
import com.github.lolgab.jdbc.SimpleResultSet
import scala.scalanative.unsafe.*
import java.io.{ByteArrayInputStream, InputStream, StringReader}
import java.nio.charset.StandardCharsets
import java.{util => ju}
import java.io.Reader
import java.net.URL
import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class SQLiteResultSet(
    statement: SQLiteStatement,
    db: Ptr[sqlite3],
    stmt: Ptr[sqlite3_stmt],
    firstStep: Int
) extends SimpleResultSet {

  override def deleteRow(): Unit = unsupported()

  override def getShort(columnIndex: Int): Short = getInt(columnIndex).toShort

  override def updateInt(columnIndex: Int, x: Int): Unit = unsupported()

  override def updateInt(columnLabel: String, x: Int): Unit = unsupported()

  override def updateShort(columnIndex: Int, x: Short): Unit = unsupported()

  override def updateShort(columnLabel: String, x: Short): Unit = unsupported()

  override def updateFloat(columnIndex: Int, x: Float): Unit = unsupported()

  override def updateFloat(columnLabel: String, x: Float): Unit = unsupported()

  override def getAsciiStream(columnIndex: Int): InputStream = {
    val text = getString(columnIndex)
    if (text == null) null
    else ByteArrayInputStream(text.getBytes(StandardCharsets.US_ASCII))
  }

  override def getAsciiStream(columnLabel: String): InputStream =
    getAsciiStream(findColumn(columnLabel))

  override def updateBytes(columnIndex: Int, x: scala.Array[Byte]): Unit =
    unsupported()

  override def updateBytes(columnLabel: String, x: scala.Array[Byte]): Unit =
    unsupported()

  override def updateAsciiStream(
      columnIndex: Int,
      x: InputStream,
      length: Int
  ): Unit = unsupported()

  override def updateAsciiStream(
      columnLabel: String,
      x: InputStream,
      length: Int
  ): Unit = unsupported()

  override def updateAsciiStream(
      columnIndex: Int,
      x: InputStream,
      length: Long
  ): Unit = unsupported()

  override def updateAsciiStream(
      columnLabel: String,
      x: InputStream,
      length: Long
  ): Unit = unsupported()

  override def updateAsciiStream(columnIndex: Int, x: InputStream): Unit =
    unsupported()

  override def updateAsciiStream(columnLabel: String, x: InputStream): Unit =
    unsupported()

  override def rowDeleted(): Boolean = unsupported()

  override def moveToInsertRow(): Unit = unsupported()

  override def getBlob(columnIndex: Int): Blob = unsupported()

  override def getBlob(columnLabel: String): Blob = unsupported()

  override def last(): Boolean = unsupported()

  override def getSQLXML(columnIndex: Int): SQLXML = unsupported()

  override def getSQLXML(columnLabel: String): SQLXML = unsupported()

  override def getFetchDirection(): Int = {
    checkClosed()
    ResultSet.FETCH_FORWARD
  }

  override def updateRowId(columnIndex: Int, x: RowId): Unit = unsupported()

  override def updateRowId(columnLabel: String, x: RowId): Unit = unsupported()

  override def getHoldability(): Int = {
    checkClosed()
    ResultSet.CLOSE_CURSORS_AT_COMMIT
  }

  override def updateTime(columnIndex: Int, x: Time): Unit = unsupported()

  override def updateTime(columnLabel: String, x: Time): Unit = unsupported()

  override def updateBlob(columnIndex: Int, x: Blob): Unit = unsupported()

  override def updateBlob(columnLabel: String, x: Blob): Unit = unsupported()

  override def updateBlob(
      columnIndex: Int,
      inputStream: InputStream,
      length: Long
  ): Unit = unsupported()

  override def updateBlob(
      columnLabel: String,
      inputStream: InputStream,
      length: Long
  ): Unit = unsupported()

  override def updateBlob(columnIndex: Int, inputStream: InputStream): Unit =
    unsupported()

  override def updateBlob(columnLabel: String, inputStream: InputStream): Unit =
    unsupported()

  override def updateNCharacterStream(
      columnIndex: Int,
      x: Reader,
      length: Long
  ): Unit = unsupported()

  override def updateNCharacterStream(
      columnLabel: String,
      reader: Reader,
      length: Long
  ): Unit = unsupported()

  override def updateNCharacterStream(columnIndex: Int, x: Reader): Unit =
    unsupported()

  override def updateNCharacterStream(
      columnLabel: String,
      reader: Reader
  ): Unit = unsupported()

  override def getNCharacterStream(columnIndex: Int): Reader =
    getCharacterStream(columnIndex)

  override def getNCharacterStream(columnLabel: String): Reader =
    getCharacterStream(findColumn(columnLabel))

  override def setFetchDirection(direction: Int): Unit = {
    checkClosed()
    if (direction != ResultSet.FETCH_FORWARD) {
      throw SQLException("Only FETCH_FORWARD is supported")
    }
  }

  override def updateNString(columnIndex: Int, nString: String): Unit =
    unsupported()

  override def updateNString(columnLabel: String, nString: String): Unit =
    unsupported()

  override def updateBigDecimal(
      columnIndex: Int,
      x: java.math.BigDecimal
  ): Unit = unsupported()

  override def updateBigDecimal(
      columnLabel: String,
      x: java.math.BigDecimal
  ): Unit = unsupported()

  override def getObject(columnIndex: Int): Object = {
    checkClosed()
    checkColumnIndex(columnIndex)
    sqlite3_column_type(stmt, columnIndex - 1) match {
      case SQLITE_INTEGER =>
        val v = getLong(columnIndex)
        if (v.isValidInt) Integer.valueOf(v.toInt)
        else java.lang.Long.valueOf(v)
      case SQLITE_FLOAT => java.lang.Double.valueOf(getDouble(columnIndex))
      case SQLITE_BLOB  => getBytes(columnIndex)
      case SQLITE_NULL  =>
        _lastWasNull = true
        null
      case _ => getString(columnIndex)
    }
  }

  override def getObject(
      columnIndex: Int,
      map: ju.Map[String, Class[?]]
  ): Object = unsupported()

  override def getObject(
      columnLabel: String,
      map: ju.Map[String, Class[?]]
  ): Object = unsupported()

  override def getObject[T](columnIndex: Int, `type`: Class[T]): T = {
    def number(value: => Any): T = {
      checkClosed()
      checkColumnIndex(columnIndex)
      sqlite3_column_type(stmt, columnIndex - 1) match {
        case SQLITE_INTEGER | SQLITE_FLOAT => value.asInstanceOf[T]
        case _                             =>
          throw SQLException(s"Bad value for type ${`type`.getSimpleName}")
      }
    }
    val result: Any =
      if (`type` == null) throw SQLException("requested type cannot be null")
      else if (`type` == classOf[String]) getString(columnIndex)
      else if (`type` == classOf[java.lang.Boolean]) getBoolean(columnIndex)
      else if (`type` == classOf[java.math.BigDecimal])
        getBigDecimal(columnIndex)
      else if (`type` == classOf[scala.Array[Byte]]) getBytes(columnIndex)
      else if (`type` == classOf[Date]) getDate(columnIndex)
      else if (`type` == classOf[Time]) getTime(columnIndex)
      else if (`type` == classOf[Timestamp]) getTimestamp(columnIndex)
      else if (`type` == classOf[LocalDate])
        orIso(columnIndex, LocalDate.parse) {
          val date = getDate(columnIndex)
          if (date == null) null else date.toLocalDate()
        }
      else if (`type` == classOf[LocalTime])
        orIso(columnIndex, LocalTime.parse) {
          val time = getTime(columnIndex)
          if (time == null) null else time.toLocalTime()
        }
      else if (`type` == classOf[LocalDateTime])
        orIso(columnIndex, LocalDateTime.parse) {
          val timestamp = getTimestamp(columnIndex)
          if (timestamp == null) null else timestamp.toLocalDateTime()
        }
      else if (`type` == classOf[java.lang.Double])
        number(getDouble(columnIndex))
      else if (`type` == classOf[java.lang.Long]) number(getLong(columnIndex))
      else if (`type` == classOf[java.lang.Float]) number(getFloat(columnIndex))
      else if (`type` == classOf[java.lang.Integer]) number(getInt(columnIndex))
      else
        throw SQLFeatureNotSupportedException(
          s"getObject for ${`type`.getName} is not supported"
        )
    result.asInstanceOf[T]
  }

  // ISO text such as "2024-01-15" or "10:20:30" may not match date_string_format.
  private def orIso(columnIndex: Int, parse: CharSequence => AnyRef)(
      value: => AnyRef
  ): AnyRef =
    try value
    catch {
      case e: SQLException =>
        try parse(getString(columnIndex))
        catch { case _: DateTimeException => throw e }
    }

  override def updateSQLXML(columnIndex: Int, xmlObject: SQLXML): Unit =
    unsupported()

  override def updateSQLXML(columnLabel: String, xmlObject: SQLXML): Unit =
    unsupported()

  override def absolute(row: Int): Boolean = unsupported()

  override def updateNull(columnIndex: Int): Unit = unsupported()

  override def updateNull(columnLabel: String): Unit = unsupported()

  override def getMetaData(): ResultSetMetaData = {
    checkClosed()
    SQLiteResultSetMetaData(stmt, () => checkClosed())
  }

  override def updateRow(): Unit = unsupported()

  override def getDate(columnIndex: Int): Date =
    readDate(columnIndex, "Error parsing date")(Date(_))

  override def getDate(columnIndex: Int, cal: ju.Calendar): Date = noCalendar()

  override def getDate(columnLabel: String, cal: ju.Calendar): Date =
    noCalendar()

  override def moveToCurrentRow(): Unit = unsupported()

  override def getRowId(columnIndex: Int): RowId = unsupported()

  override def getRowId(columnLabel: String): RowId = unsupported()

  override def updateClob(columnIndex: Int, x: Clob): Unit = unsupported()

  override def updateClob(columnLabel: String, x: Clob): Unit = unsupported()

  override def updateClob(
      columnIndex: Int,
      reader: Reader,
      length: Long
  ): Unit = unsupported()

  override def updateClob(
      columnLabel: String,
      reader: Reader,
      length: Long
  ): Unit = unsupported()

  override def updateClob(columnIndex: Int, reader: Reader): Unit =
    unsupported()

  override def updateClob(columnLabel: String, reader: Reader): Unit =
    unsupported()

  override def beforeFirst(): Unit = unsupported()

  override def updateBinaryStream(
      columnIndex: Int,
      x: InputStream,
      length: Int
  ): Unit = unsupported()

  override def updateBinaryStream(
      columnLabel: String,
      x: InputStream,
      length: Int
  ): Unit = unsupported()

  override def updateBinaryStream(
      columnIndex: Int,
      x: InputStream,
      length: Long
  ): Unit = unsupported()

  override def updateBinaryStream(
      columnLabel: String,
      x: InputStream,
      length: Long
  ): Unit = unsupported()

  override def updateBinaryStream(columnIndex: Int, x: InputStream): Unit =
    unsupported()

  override def updateBinaryStream(columnLabel: String, x: InputStream): Unit =
    unsupported()

  override def updateTimestamp(columnIndex: Int, x: Timestamp): Unit =
    unsupported()

  override def updateTimestamp(columnLabel: String, x: Timestamp): Unit =
    unsupported()

  override def clearWarnings(): Unit = ()

  override def updateLong(columnIndex: Int, x: Long): Unit = unsupported()

  override def updateLong(columnLabel: String, x: Long): Unit = unsupported()

  override def insertRow(): Unit = unsupported()

  override def cancelRowUpdates(): Unit = unsupported()

  override def relative(rows: Int): Boolean = unsupported()

  override def updateString(columnIndex: Int, x: String): Unit = unsupported()

  override def updateString(columnLabel: String, x: String): Unit =
    unsupported()

  override def getByte(columnIndex: Int): Byte = getInt(columnIndex).toByte

  override def getFetchSize(): Int = {
    checkClosed()
    fetchSize
  }

  override def rowInserted(): Boolean = unsupported()

  override def getCharacterStream(columnIndex: Int): Reader = {
    val text = getString(columnIndex)
    if (text == null) null else StringReader(text)
  }

  override def getCharacterStream(columnLabel: String): Reader =
    getCharacterStream(findColumn(columnLabel))

  override def getConcurrency(): Int = ResultSet.CONCUR_READ_ONLY

  override def getStatement(): Statement = statement

  override def afterLast(): Unit = unsupported()

  override def first(): Boolean = unsupported()

  override def getArray(columnIndex: Int): Array = unsupported()

  override def getArray(columnLabel: String): Array = unsupported()

  override def getCursorName(): String = null

  override def updateObject(
      columnIndex: Int,
      x: Object,
      scaleOrLength: Int
  ): Unit = unsupported()

  override def updateObject(columnIndex: Int, x: Object): Unit = unsupported()

  override def updateObject(
      columnLabel: String,
      x: Object,
      scaleOrLength: Int
  ): Unit = unsupported()

  override def updateObject(columnLabel: String, x: Object): Unit =
    unsupported()

  override def getWarnings(): SQLWarning = null

  override def setFetchSize(rows: Int): Unit = {
    checkClosed()
    SQLiteOps.checkFetchSize(rows, maxRows)
    fetchSize = rows
  }

  override def updateBoolean(columnIndex: Int, x: Boolean): Unit = unsupported()

  override def updateBoolean(columnLabel: String, x: Boolean): Unit =
    unsupported()

  override def updateCharacterStream(
      columnIndex: Int,
      x: Reader,
      length: Int
  ): Unit = unsupported()

  override def updateCharacterStream(
      columnLabel: String,
      reader: Reader,
      length: Int
  ): Unit = unsupported()

  override def updateCharacterStream(
      columnIndex: Int,
      x: Reader,
      length: Long
  ): Unit = unsupported()

  override def updateCharacterStream(
      columnLabel: String,
      reader: Reader,
      length: Long
  ): Unit = unsupported()

  override def updateCharacterStream(columnIndex: Int, x: Reader): Unit =
    unsupported()

  override def updateCharacterStream(
      columnLabel: String,
      reader: Reader
  ): Unit = unsupported()

  override def getType(): Int = ResultSet.TYPE_FORWARD_ONLY

  override def getURL(columnIndex: Int): URL = unsupported()

  override def getURL(columnLabel: String): URL = unsupported()

  override def getBinaryStream(columnIndex: Int): InputStream = {
    val bytes = getBytes(columnIndex)
    if (bytes == null) null else ByteArrayInputStream(bytes)
  }

  override def getBinaryStream(columnLabel: String): InputStream =
    getBinaryStream(findColumn(columnLabel))

  override def updateNClob(columnIndex: Int, nClob: NClob): Unit = unsupported()

  override def updateNClob(columnLabel: String, nClob: NClob): Unit =
    unsupported()

  override def updateNClob(
      columnIndex: Int,
      reader: Reader,
      length: Long
  ): Unit = unsupported()

  override def updateNClob(
      columnLabel: String,
      reader: Reader,
      length: Long
  ): Unit = unsupported()

  override def updateNClob(columnIndex: Int, reader: Reader): Unit =
    unsupported()

  override def updateNClob(columnLabel: String, reader: Reader): Unit =
    unsupported()

  override def updateDate(columnIndex: Int, x: Date): Unit = unsupported()

  override def updateDate(columnLabel: String, x: Date): Unit = unsupported()

  override def getTime(columnIndex: Int): Time =
    readDate(columnIndex, "Error parsing time")(Time(_))

  override def getTime(columnIndex: Int, cal: ju.Calendar): Time = noCalendar()

  override def getTime(columnLabel: String, cal: ju.Calendar): Time =
    noCalendar()

  override def getTimestamp(columnIndex: Int): Timestamp =
    readDate(columnIndex, "Error parsing time stamp")(Timestamp(_))

  override def getTimestamp(columnIndex: Int, cal: ju.Calendar): Timestamp =
    noCalendar()

  override def getTimestamp(columnLabel: String, cal: ju.Calendar): Timestamp =
    noCalendar()

  override def getNClob(columnIndex: Int): NClob = unsupported()

  override def getNClob(columnLabel: String): NClob = unsupported()

  override def getClob(columnIndex: Int): Clob = {
    val text = getString(columnIndex)
    if (text == null) null else SQLiteClob(text)
  }

  override def getClob(columnLabel: String): Clob =
    getClob(findColumn(columnLabel))

  override def getRef(columnIndex: Int): Ref = unsupported()

  override def getRef(columnLabel: String): Ref = unsupported()

  override def updateByte(columnIndex: Int, x: Byte): Unit = unsupported()

  override def updateByte(columnLabel: String, x: Byte): Unit = unsupported()

  override def previous(): Boolean = unsupported()

  override def rowUpdated(): Boolean = unsupported()

  override def updateDouble(columnIndex: Int, x: Double): Unit = unsupported()

  override def updateDouble(columnLabel: String, x: Double): Unit =
    unsupported()

  override def updateArray(columnIndex: Int, x: Array): Unit = unsupported()

  override def updateArray(columnLabel: String, x: Array): Unit = unsupported()

  override def getNString(columnIndex: Int): String = unsupported()

  override def getNString(columnLabel: String): String = unsupported()

  override def updateRef(columnIndex: Int, x: Ref): Unit = unsupported()

  override def updateRef(columnLabel: String, x: Ref): Unit = unsupported()

  override def getBigDecimal(
      columnIndex: Int,
      scale: Int
  ): java.math.BigDecimal = unsupported()

  override def getBigDecimal(
      columnLabel: String,
      scale: Int
  ): java.math.BigDecimal = unsupported()

  override def getBigDecimal(columnIndex: Int): java.math.BigDecimal = {
    checkClosed()
    checkColumnIndex(columnIndex)
    val col = columnIndex - 1
    val columnType = sqlite3_column_type(stmt, col)
    _lastWasNull = columnType == SQLITE_NULL
    columnType match {
      case SQLITE_NULL    => null
      case SQLITE_INTEGER =>
        java.math.BigDecimal.valueOf(sqlite3_column_int64(stmt, col).value)
      case _ =>
        val text = SQLiteOps.getString(stmt, col)
        try new java.math.BigDecimal(text)
        catch {
          case _: NumberFormatException =>
            throw SQLException(s"Bad value for type BigDecimal : $text")
        }
    }
  }

  override def getUnicodeStream(columnIndex: Int): InputStream =
    getAsciiStream(columnIndex)

  override def getUnicodeStream(columnLabel: String): InputStream =
    getAsciiStream(findColumn(columnLabel))

  override def refreshRow(): Unit = unsupported()

  override def unwrap[T](iface: Class[T]): T = SQLiteOps.unwrap(this, iface)

  override def isWrapperFor(iface: Class[?]): Boolean = iface.isInstance(this)

  private var _closed = false
  private var _lastWasNull = false
  private var _row = 0
  private var _isBeforeFirst = true
  private var _isAfterLast = false

  private var pendingStep = firstStep
  private var fetchSize = statement.fetchSizeHint
  private val maxRows = statement.maxRowsLimit

  override def next(): Boolean = {
    checkClosed()
    if (isAfterLast) return false
    if (maxRows != 0 && _row >= maxRows) {
      _isBeforeFirst = false
      _isAfterLast = true
      sqlite3_reset(stmt)
      return false
    }

    val result =
      if (pendingStep != SQLiteResultSet.NotStepped) {
        val step = pendingStep
        pendingStep = SQLiteResultSet.NotStepped
        step
      } else if (_row == 0) statement.withQueryTimeout(sqlite3_step(stmt))
      else sqlite3_step(stmt)
    result match {
      case SQLITE_ROW =>
        _isBeforeFirst = false
        _row += 1
        true
      case SQLITE_DONE =>
        _isBeforeFirst = false
        _isAfterLast = true
        // Release the read lock now.
        sqlite3_reset(stmt)
        false
      case _ =>
        throw SQLiteOps.sqliteException(db)
    }
  }

  override def close(): Unit = {
    if (!_closed) {
      release()
      if (statement.closesOnCompletion && !statement.isClosed()) {
        statement.close()
      }
    }
  }

  // The statement owns the handle.
  private[sqlite] def release(): Unit = {
    _closed = true
    sqlite3_reset(stmt)
  }

  override def isClosed(): Boolean = _closed

  override def isBeforeFirst(): Boolean = {
    checkClosed()
    _isBeforeFirst
  }

  override def isAfterLast(): Boolean = {
    checkClosed()
    _isAfterLast
  }

  override def isFirst(): Boolean = {
    checkClosed()
    _row == 1 && !_isBeforeFirst && !_isAfterLast
  }

  // Knowing would take a step, which loses the current row.
  override def isLast(): Boolean = unsupported()

  override def getRow(): Int = {
    checkClosed()
    if (_isBeforeFirst || _isAfterLast) 0 else _row
  }

  override def getString(columnIndex: Int): String = {
    checkClosed()
    checkColumnIndex(columnIndex)
    val result = SQLiteOps.getString(stmt, columnIndex - 1)
    _lastWasNull = result == null
    result
  }

  override def getInt(columnIndex: Int): Int = {
    checkClosed()
    checkColumnIndex(columnIndex)
    val result = SQLiteOps.getInt(stmt, columnIndex - 1)
    _lastWasNull = sqlite3_column_type(stmt, columnIndex - 1) == SQLITE_NULL
    result
  }

  override def getLong(columnIndex: Int): Long = {
    checkClosed()
    checkColumnIndex(columnIndex)
    val result = SQLiteOps.getLong(stmt, columnIndex - 1)
    _lastWasNull = sqlite3_column_type(stmt, columnIndex - 1) == SQLITE_NULL
    result
  }

  override def getDouble(columnIndex: Int): Double = {
    checkClosed()
    checkColumnIndex(columnIndex)
    val result = SQLiteOps.getDouble(stmt, columnIndex - 1)
    _lastWasNull = sqlite3_column_type(stmt, columnIndex - 1) == SQLITE_NULL
    result
  }

  override def getFloat(columnIndex: Int): Float = {
    getDouble(columnIndex).toFloat
  }

  override def getBoolean(columnIndex: Int): Boolean = {
    getInt(columnIndex) != 0
  }

  override def getBytes(columnIndex: Int): scala.Array[Byte] = {
    checkClosed()
    checkColumnIndex(columnIndex)
    val result = SQLiteOps.getBytes(stmt, columnIndex - 1)
    _lastWasNull = result == null
    result
  }

  override def wasNull(): Boolean = {
    checkClosed()
    _lastWasNull
  }

  private def getColumnCount(): Int = {
    checkClosed()
    sqlite3_column_count(stmt)
  }

  private def getColumnName(column: Int): String = {
    checkClosed()
    checkColumnIndex(column)
    fromCString(sqlite3_column_name(stmt, column - 1))
  }

  private def getColumnType(column: Int): Int = {
    checkClosed()
    checkColumnIndex(column)
    sqlite3_column_type(stmt, column - 1)
  }

  private def readDate[A <: AnyRef](columnIndex: Int, error: String)(
      make: Long => A
  ): A = {
    checkClosed()
    checkColumnIndex(columnIndex)
    val col = columnIndex - 1
    val config = statement.sqliteConnection.config
    val columnType = sqlite3_column_type(stmt, col)
    _lastWasNull = columnType == SQLITE_NULL
    columnType match {
      case SQLITE_NULL => null.asInstanceOf[A]
      case SQLITE_TEXT =>
        val text = SQLiteOps.getString(stmt, col)
        if (text.isEmpty) null.asInstanceOf[A]
        else {
          val millis =
            try config.dateFormat.parse(text)
            catch {
              case e: DateTimeException => throw SQLException(error, e)
            }
          make(millis)
        }
      case SQLITE_FLOAT =>
        make(SQLiteOps.julianDayToMillis(sqlite3_column_double(stmt, col)))
      case _ =>
        make(sqlite3_column_int64(stmt, col).value * config.dateMultiplier)
    }
  }

  private def noCalendar(): Nothing =
    throw SQLFeatureNotSupportedException(
      "Calendar is not available on Scala Native"
    )

  private def checkClosed(): Unit = {
    if (_closed) {
      throw SQLException("ResultSet is closed")
    }
  }

  private def checkColumnIndex(columnIndex: Int): Unit = {
    val columnCount = getColumnCount()
    if (columnIndex < 1 || columnIndex > columnCount) {
      throw SQLException(s"column $columnIndex out of bounds [1,$columnCount]")
    }
  }

  override def findColumn(columnLabel: String): Int = {
    checkClosed()
    var i = 0
    val count = getColumnCount()
    while (i < count) {
      if (fromCString(sqlite3_column_name(stmt, i)) == columnLabel) {
        return i + 1
      }
      i += 1
    }
    throw SQLException(s"Column not found: $columnLabel")
  }
}

private[sqlite] object SQLiteResultSet {
  // firstStep when the caller has not stepped the statement yet.
  final val NotStepped = -1
}
