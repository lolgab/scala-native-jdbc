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

/** An exception that provides information about a database access error or
  * other errors.
  */
class SQLException(
    message: String = null,
    sqlState: String = null,
    vendorCode: Int = 0,
    cause: Throwable = null
) extends Exception(message, cause) {

  private var _sqlState: String = sqlState
  private var _vendorCode: Int = vendorCode
  private var _nextException: SQLException = null

  def this(message: String) = this(message, null, 0, null)

  def this(message: String, sqlState: String, vendorCode: Int) =
    this(message, sqlState, vendorCode, null)

  def this(message: String, cause: Throwable) = this(message, null, 0, cause)

  /** Retrieves the SQLState for this SQLException object.
    */
  def getSQLState(): String = _sqlState

  /** Retrieves the vendor-specific exception code for this SQLException object.
    */
  def getErrorCode(): Int = _vendorCode

  /** Retrieves the exception chained to this SQLException object.
    */
  def getNextException(): SQLException = _nextException

  /** Adds an SQLException to the end of the chain.
    */
  def setNextException(ex: SQLException): Unit = {
    var last = this
    while (last.getNextException() != null) {
      last = last.getNextException()
    }
    last._nextException = ex
  }

  /** Retrieves the exception that caused this SQLException.
    */
  override def getCause(): Throwable = super.getCause
}
