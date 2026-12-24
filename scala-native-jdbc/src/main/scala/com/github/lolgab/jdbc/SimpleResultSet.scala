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

package com.github.lolgab.jdbc

import java.sql.ResultSet

/** Helper trait for result sets, with some default implementations */
trait SimpleResultSet extends ResultSet {
  // Column value getters by column name
  override def getString(columnLabel: String): String = {
    getString(findColumn(columnLabel))
  }
  override def getShort(columnLabel: String): Short = {
    getShort(findColumn(columnLabel))
  }
  override def getInt(columnLabel: String): Int = {
    getInt(findColumn(columnLabel))
  }
  override def getLong(columnLabel: String): Long = {
    getLong(findColumn(columnLabel))
  }
  override def getDouble(columnLabel: String): Double = {
    getDouble(findColumn(columnLabel))
  }
  override def getFloat(columnLabel: String): Float = {
    getFloat(findColumn(columnLabel))
  }
  override def getBoolean(columnLabel: String): Boolean = {
    getBoolean(findColumn(columnLabel))
  }
  override def getBytes(columnLabel: String): scala.Array[Byte] = {
    getBytes(findColumn(columnLabel))
  }
  override def getByte(columnLabel: String): Byte = {
    getByte(findColumn(columnLabel))
  }
  override def getObject(columnLabel: String): Object = {
    getObject(findColumn(columnLabel))
  }
  override def getObject[T](columnLabel: String, `type`: Class[T]): T = {
    getObject(findColumn(columnLabel), `type`)
  }
  override def getBigDecimal(columnLabel: String): java.math.BigDecimal = {
    getBigDecimal(findColumn(columnLabel))
  }
  override def getDate(columnLabel: String): java.sql.Date = {
    getDate(findColumn(columnLabel))
  }
  override def getTime(columnLabel: String): java.sql.Time = {
    getTime(findColumn(columnLabel))
  }
  override def getTimestamp(columnLabel: String): java.sql.Timestamp = {
    getTimestamp(findColumn(columnLabel))
  }
}
