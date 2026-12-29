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

import com.github.lolgab.jdbc.sqlite.internal.SQLiteOps.unsupported
import java.sql.{Driver, DriverPropertyInfo, Connection}
import scala.collection.mutable
import java.{util => ju}
import java.util.logging.Logger

class SQLiteDriver extends Driver {
  private val urlPrefix = "jdbc:sqlite:"

  override def getParentLogger(): Logger = unsupported()

  override def getPropertyInfo(
      url: String,
      info: ju.Properties
  ): scala.Array[DriverPropertyInfo] = unsupported()

  override def connect(url: String, info: ju.Properties): Connection = {
    // JDBC: null tells DriverManager to try the next driver.
    if (!acceptsURL(url)) return null

    SQLiteConnection(url.substring(urlPrefix.length), info)
  }

  override def acceptsURL(url: String): Boolean = {
    url != null && url.startsWith(urlPrefix)
  }

  override def getMajorVersion(): Int = 3 // SQLite3

  override def getMinorVersion(): Int = 0

  override def jdbcCompliant(): Boolean =
    false // SQLite doesn't support all JDBC features
}
