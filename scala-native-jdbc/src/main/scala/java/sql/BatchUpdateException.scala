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

/** The SQLException thrown when a batch fails; the update counts tell which
  * commands ran.
  */
class BatchUpdateException(
    reason: String,
    sqlState: String,
    vendorCode: Int,
    updateCounts: scala.Array[Long],
    cause: Throwable
) extends SQLException(reason, sqlState, vendorCode, cause) {

  def this(
      reason: String,
      sqlState: String,
      vendorCode: Int,
      updateCounts: scala.Array[Int],
      cause: Throwable
  ) = this(
    reason,
    sqlState,
    vendorCode,
    if (updateCounts == null) null else updateCounts.map(_.toLong),
    cause
  )

  def this(reason: String, updateCounts: scala.Array[Int]) =
    this(reason, null, 0, updateCounts, null)

  def this(updateCounts: scala.Array[Int]) =
    this(null, null, 0, updateCounts, null)

  def getUpdateCounts(): scala.Array[Int] =
    if (updateCounts == null) null else updateCounts.map(_.toInt)

  def getLargeUpdateCounts(): scala.Array[Long] =
    if (updateCounts == null) null else updateCounts.clone()
}
