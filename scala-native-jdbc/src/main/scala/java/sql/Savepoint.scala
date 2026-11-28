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

/** The Savepoint interface contains methods for working with transaction
  * savepoints. A savepoint is a point within the current transaction that can
  * be referenced from the Connection.rollback method to undo all changes that
  * occurred after the savepoint.
  */
trait Savepoint {

  /** Retrieves the generated ID for the savepoint that this Savepoint object
    * represents.
    */
  def getSavepointId(): Int

  /** Retrieves the name of the savepoint that this Savepoint object represents.
    */
  def getSavepointName(): String
}
