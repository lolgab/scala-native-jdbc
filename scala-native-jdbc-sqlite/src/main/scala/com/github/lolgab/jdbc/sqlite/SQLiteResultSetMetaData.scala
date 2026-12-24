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

import java.sql.{ResultSetMetaData, SQLException, Types}
import java.util.regex.Pattern
import com.github.lolgab.jdbc.sqlite.internal.constants.*
import com.github.lolgab.jdbc.sqlite.internal.structs.*
import com.github.lolgab.jdbc.sqlite.internal.functions.*
import scala.scalanative.unsafe.*

/** Column information, as xerial reports it. Value-dependent answers use the
  * current row.
  */
private[sqlite] final class SQLiteResultSetMetaData(
    stmt: Ptr[sqlite3_stmt],
    checkOpen: () => Unit
) extends ResultSetMetaData {
  import SQLiteResultSetMetaData.*

  override def getColumnCount(): Int = {
    checkOpen()
    sqlite3_column_count(stmt)
  }

  override def getColumnName(column: Int): String =
    fromCString(sqlite3_column_name(stmt, checkColumn(column)))

  override def getColumnLabel(column: Int): String = getColumnName(column)

  override def getColumnTypeName(column: Int): String =
    declaredType(column) match {
      case null =>
        valueType(column) match {
          case SQLITE_INTEGER => "INTEGER"
          case SQLITE_FLOAT   => "FLOAT"
          case SQLITE_BLOB    => "BLOB"
          case SQLITE_TEXT    => "TEXT"
          case _              => "NUMERIC"
        }
      case declared => declared.takeWhile(_ != '(').toUpperCase
    }

  override def getColumnType(column: Int): Int = {
    val name = getColumnTypeName(column)
    val value = valueType(column)
    val isNull = value == SQLITE_NULL
    def intOrBigInt = {
      val v = sqlite3_column_int64(stmt, column - 1).value
      if (v.isValidInt) Types.INTEGER else Types.BIGINT
    }
    if ((value == SQLITE_INTEGER || isNull) && integerTypes.contains(name))
      integerTypes(name)
    else if (value == SQLITE_INTEGER || (isNull && genericIntegers(name)))
      intOrBigInt
    else if ((value == SQLITE_FLOAT || isNull) && floatTypes.contains(name))
      floatTypes(name)
    else if (value == SQLITE_FLOAT || (isNull && name == "FLOAT"))
      Types.FLOAT
    else if ((value == SQLITE_TEXT || isNull) && textTypes.contains(name))
      textTypes(name)
    else if (value == SQLITE_TEXT || (isNull && varchars(name)))
      Types.VARCHAR
    else if ((value == SQLITE_BLOB || isNull) && name == "BINARY")
      Types.BINARY
    else if (value == SQLITE_BLOB || (isNull && name == "BLOB"))
      Types.BLOB
    else Types.NUMERIC
  }

  override def getColumnClassName(column: Int): String =
    valueType(column) match {
      case SQLITE_INTEGER =>
        if (sqlite3_column_int64(stmt, column - 1).value.isValidInt)
          "java.lang.Integer"
        else "java.lang.Long"
      case SQLITE_FLOAT              => "java.lang.Double"
      case SQLITE_BLOB | SQLITE_NULL => "java.lang.Object"
      case _                         => "java.lang.String"
    }

  override def getPrecision(column: Int): Int =
    precisionAndScale(column) match {
      case null  => 0
      case parts => parts(0).trim.toInt
    }

  override def getScale(column: Int): Int =
    precisionAndScale(column) match {
      case null                       => 0
      case parts if parts.length == 2 => parts(1).trim.toInt
      case _                          => 0
    }

  override def isSigned(column: Int): Boolean =
    getColumnTypeName(column) match {
      case "NUMERIC" | "INTEGER" | "REAL" => true
      case _                              => false
    }

  // Origin table, NOT NULL and AUTOINCREMENT need sqlite3_column_table_name,
  // which this SQLite build leaves out (no SQLITE_ENABLE_COLUMN_METADATA).
  override def getTableName(column: Int): String = {
    checkColumn(column)
    ""
  }

  override def isNullable(column: Int): Int = {
    checkColumn(column)
    ResultSetMetaData.columnNullableUnknown
  }

  override def isAutoIncrement(column: Int): Boolean = {
    checkColumn(column)
    false
  }

  override def getCatalogName(column: Int): String = ""
  override def getSchemaName(column: Int): String = ""
  override def getColumnDisplaySize(column: Int): Int = Int.MaxValue
  override def isCaseSensitive(column: Int): Boolean = true
  override def isCurrency(column: Int): Boolean = false
  override def isSearchable(column: Int): Boolean = true
  override def isReadOnly(column: Int): Boolean = false
  override def isWritable(column: Int): Boolean = true
  override def isDefinitelyWritable(column: Int): Boolean = true

  override def unwrap[T](iface: Class[T]): T =
    if (iface.isInstance(this)) this.asInstanceOf[T]
    else throw SQLException(s"Does not wrap ${iface.getName}")

  override def isWrapperFor(iface: Class[?]): Boolean = iface.isInstance(this)

  private def checkColumn(column: Int): Int = {
    val count = getColumnCount()
    if (column < 1 || column > count)
      throw SQLException(s"column $column out of bounds [1,$count]")
    column - 1
  }

  private def valueType(column: Int): Int =
    sqlite3_column_type(stmt, checkColumn(column))

  // The declared type, else the type of a CAST(... AS type) column.
  private def declaredType(column: Int): String =
    sqlite3_column_decltype(stmt, checkColumn(column)) match {
      case null =>
        val m = typeCast.matcher(getColumnName(column))
        if (m.find()) m.group(1) else null
      case declared => fromCString(declared)
    }

  private def precisionAndScale(column: Int): Array[String] =
    declaredType(column) match {
      case null     => null
      case declared =>
        val m = precision.matcher(declared)
        if (m.find()) m.group(1).split(",") else null
    }
}

private object SQLiteResultSetMetaData {
  private val typeCast = Pattern.compile("cast\\(.*?\\s+as\\s+(.*?)\\s*\\)")
  private val precision = Pattern.compile(".*?\\((.*?)\\)")

  private val integerTypes = Map(
    "BOOLEAN" -> Types.BOOLEAN,
    "TINYINT" -> Types.TINYINT,
    "SMALLINT" -> Types.SMALLINT,
    "INT2" -> Types.SMALLINT,
    "BIGINT" -> Types.BIGINT,
    "INT8" -> Types.BIGINT,
    "UNSIGNED BIG INT" -> Types.BIGINT,
    "DATE" -> Types.DATE,
    "DATETIME" -> Types.DATE,
    "TIMESTAMP" -> Types.TIMESTAMP
  )
  private val genericIntegers = Set("INT", "INTEGER", "MEDIUMINT")
  private val floatTypes = Map(
    "DECIMAL" -> Types.DECIMAL,
    "DOUBLE" -> Types.DOUBLE,
    "DOUBLE PRECISION" -> Types.DOUBLE,
    "NUMERIC" -> Types.NUMERIC,
    "REAL" -> Types.REAL
  )
  private val textTypes = Map(
    "CHARACTER" -> Types.CHAR,
    "NCHAR" -> Types.CHAR,
    "NATIVE CHARACTER" -> Types.CHAR,
    "CHAR" -> Types.CHAR,
    "CLOB" -> Types.CLOB,
    "DATE" -> Types.DATE,
    "DATETIME" -> Types.DATE,
    "TIMESTAMP" -> Types.TIMESTAMP
  )
  private val varchars =
    Set("VARCHAR", "VARYING CHARACTER", "NVARCHAR", "TEXT")
}
