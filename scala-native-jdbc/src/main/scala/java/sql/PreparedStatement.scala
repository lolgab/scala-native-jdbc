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

/** An object that represents a precompiled SQL statement. A SQL statement is
  * precompiled and stored in a PreparedStatement object. This object can then
  * be used to efficiently execute this statement multiple times.
  */
trait PreparedStatement extends Statement {

  /** Executes the SQL query in this PreparedStatement object and returns the
    * ResultSet object.
    */
  def executeQuery(): ResultSet

  /** Executes the SQL statement in this PreparedStatement object, which must be
    * an SQL INSERT, UPDATE or DELETE statement; or an SQL statement that
    * returns nothing.
    */
  def executeUpdate(): Int

  /** Sets the designated parameter to the given String value.
    */
  def setString(parameterIndex: Int, x: String): Unit

  /** Sets the designated parameter to the given Int value.
    */
  def setInt(parameterIndex: Int, x: Int): Unit

  /** Sets the designated parameter to the given Long value.
    */
  def setLong(parameterIndex: Int, x: Long): Unit

  /** Sets the designated parameter to the given Double value.
    */
  def setDouble(parameterIndex: Int, x: Double): Unit

  /** Sets the designated parameter to the given Float value.
    */
  def setFloat(parameterIndex: Int, x: Float): Unit

  /** Sets the designated parameter to the given Boolean value.
    */
  def setBoolean(parameterIndex: Int, x: Boolean): Unit

  /** Sets the designated parameter to SQL NULL.
    */
  def setNull(parameterIndex: Int, sqlType: Int): Unit

  /** Sets the designated parameter to the given byte array.
    */
  def setBytes(parameterIndex: Int, x: scala.Array[Byte]): Unit

  /** Clears the current parameter values immediately.
    */
  def clearParameters(): Unit

  /** Adds the current set of parameters to this object's batch of commands.
    */
  def addBatch(): Unit

  def setShort(parameterIndex: Int, x: Short): Unit
  def setByte(parameterIndex: Int, x: Byte): Unit
  def setBigDecimal(parameterIndex: Int, x: java.math.BigDecimal): Unit
  def setDate(parameterIndex: Int, x: Date): Unit
  def setTime(parameterIndex: Int, x: Time): Unit
  def setTimestamp(parameterIndex: Int, x: Timestamp): Unit
  def setObject(parameterIndex: Int, x: Object): Unit
  def setObject(parameterIndex: Int, x: Object, targetSqlType: Int): Unit
  def setObject(
      parameterIndex: Int,
      x: Object,
      targetSqlType: Int,
      scaleOrLength: Int
  ): Unit

  /** Executes the SQL statement in this PreparedStatement object, which may be
    * any kind of SQL statement.
    */
  def execute(): Boolean

  /** Retrieves a ResultSetMetaData object that describes the columns of the
    * ResultSet object returned when this statement is executed.
    */
  def getMetaData(): ResultSetMetaData

  def setNull(parameterIndex: Int, sqlType: Int, typeName: String): Unit

  def getParameterMetaData(): ParameterMetaData
  def setBinaryStream(parameterIndex: Int, x: java.io.InputStream): Unit
  def setBinaryStream(
      parameterIndex: Int,
      x: java.io.InputStream,
      length: Int
  ): Unit
  def setBinaryStream(
      parameterIndex: Int,
      x: java.io.InputStream,
      length: Long
  ): Unit
  def setAsciiStream(parameterIndex: Int, x: java.io.InputStream): Unit
  def setAsciiStream(
      parameterIndex: Int,
      x: java.io.InputStream,
      length: Int
  ): Unit
  def setAsciiStream(
      parameterIndex: Int,
      x: java.io.InputStream,
      length: Long
  ): Unit
  def setUnicodeStream(
      parameterIndex: Int,
      x: java.io.InputStream,
      length: Int
  ): Unit
  def setCharacterStream(parameterIndex: Int, reader: java.io.Reader): Unit
  def setCharacterStream(
      parameterIndex: Int,
      reader: java.io.Reader,
      length: Int
  ): Unit
  def setCharacterStream(
      parameterIndex: Int,
      reader: java.io.Reader,
      length: Long
  ): Unit
  def setClob(parameterIndex: Int, reader: java.io.Reader): Unit
  def setClob(parameterIndex: Int, reader: java.io.Reader, length: Long): Unit
  def setBlob(parameterIndex: Int, inputStream: java.io.InputStream): Unit
  def setBlob(
      parameterIndex: Int,
      inputStream: java.io.InputStream,
      length: Long
  ): Unit
}
