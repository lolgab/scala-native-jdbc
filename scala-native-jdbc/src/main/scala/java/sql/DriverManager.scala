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

import scala.collection.mutable
import scala.util.Try

import scala.jdk.CollectionConverters.*
import java.{util => ju}

/** The basic service for managing a set of JDBC drivers.
  */
object DriverManager {
  private val drivers = mutable.ArrayBuffer.from(
    ju.ServiceLoader.load(classOf[Driver]).iterator().asScala
  )

  /** Registers the given driver with the DriverManager.
    */
  def registerDriver(driver: Driver): Unit = {
    if (!drivers.contains(driver)) {
      drivers.append(driver)
    }
  }

  /** Removes the specified driver from the DriverManager's list of registered
    * drivers.
    */
  def deregisterDriver(driver: Driver): Unit = {
    drivers.filterInPlace(_ != driver)
  }

  /** Attempts to establish a connection to the given database URL.
    */
  def getConnection(url: String): Connection = {
    getConnection(url, null, null)
  }

  /** Attempts to establish a connection to the given database URL with the
    * given user and password.
    */
  def getConnection(url: String, user: String, password: String): Connection = {
    val properties = java.util.Properties()
    if (user != null) properties.setProperty("user", user)
    if (password != null) properties.setProperty("password", password)
    getConnection(url, properties)
  }

  /** Attempts to establish a connection to the given database URL with the
    * given connection properties.
    */
  def getConnection(url: String, info: ju.Properties): Connection = {
    // As in the JDK: the first driver error beats "No suitable driver".
    var reason: SQLException = null
    val connection = drivers.view
      .flatMap(driver =>
        try { Option(driver.connect(url, info)) }
        catch {
          case e: SQLException =>
            if (reason == null) reason = e
            None
        }
      )
      .headOption
    connection.getOrElse {
      if (reason != null) throw reason
      throw SQLException(s"No suitable driver found for $url")
    }
  }

  /** Retrieves an Enumeration of all of the currently loaded JDBC drivers.
    */
  def getDrivers(): ju.Enumeration[Driver] =
    drivers.iterator.asJavaEnumeration
}
