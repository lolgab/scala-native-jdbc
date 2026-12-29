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

/** The subclass of SQLException thrown when an instance where a retry of the
  * same operation would fail unless the cause of the SQLException is corrected.
  */
class SQLNonTransientException(
    message: String = null,
    sqlState: String = null,
    vendorCode: Int = 0,
    cause: Throwable = null
) extends SQLException(message, sqlState, vendorCode, cause) {
  def this(message: String) = this(message, null, 0, null)
}
