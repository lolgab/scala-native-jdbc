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

/** An object that can be used to get information about the types and properties
  * of the columns in a ResultSet object.
  */
trait ResultSetMetaData extends Wrapper {
  def getColumnCount(): Int
  def isAutoIncrement(column: Int): Boolean
  def isCaseSensitive(column: Int): Boolean
  def isSearchable(column: Int): Boolean
  def isCurrency(column: Int): Boolean
  def isNullable(column: Int): Int
  def isSigned(column: Int): Boolean
  def getColumnDisplaySize(column: Int): Int
  def getColumnLabel(column: Int): String
  def getColumnName(column: Int): String
  def getSchemaName(column: Int): String
  def getPrecision(column: Int): Int
  def getScale(column: Int): Int
  def getTableName(column: Int): String
  def getCatalogName(column: Int): String
  def getColumnType(column: Int): Int
  def getColumnTypeName(column: Int): String
  def isReadOnly(column: Int): Boolean
  def isWritable(column: Int): Boolean
  def isDefinitelyWritable(column: Int): Boolean
  def getColumnClassName(column: Int): String
}

object ResultSetMetaData {
  final val columnNoNulls = 0
  final val columnNullable = 1
  final val columnNullableUnknown = 2
}
