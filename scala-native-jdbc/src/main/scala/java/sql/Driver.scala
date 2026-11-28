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

/** The interface that every driver class must implement.
  */
trait Driver {

  /** Attempts to make a database connection to the given URL.
    */
  def connect(url: String, info: java.util.Properties): Connection

  /** Retrieves whether the driver thinks that it can open a connection to the
    * given URL.
    */
  def acceptsURL(url: String): Boolean

  /** Retrieves information about the possible properties for this driver.
    */
  def getPropertyInfo(
      url: String,
      info: java.util.Properties
  ): scala.Array[DriverPropertyInfo]

  /** Gets information about the possible properties for this driver.
    */
  def getPropertyInfo(
      url: String,
      info: Map[String, String]
  ): scala.Array[DriverPropertyInfo]

  /** Retrieves the driver's major version number.
    */
  def getMajorVersion(): Int

  /** Retrieves the driver's minor version number.
    */
  def getMinorVersion(): Int

  /** Reports whether this driver is a genuine JDBC CompliantTM driver.
    */
  def jdbcCompliant(): Boolean
}

/** DriverPropertyInfo is used to provide information about the properties that
  * can be specified when connecting to a database.
  */
case class DriverPropertyInfo(
    name: String,
    value: String,
    description: String = "",
    required: Boolean = false,
    choices: scala.Array[String] = scala.Array.empty[String]
)
