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

package org.sqlite

import java.sql.*
import java.io.PrintWriter
import java.util.logging.Logger

class SQLiteDataSource extends javax.sql.DataSource {

  private val driver = com.github.lolgab.jdbc.sqlite.SQLiteDriver()
  private var url: String = ""

  def setUrl(url: String): Unit = this.url = url

  def getUrl(): String = url

  def getConnection(): Connection = {
    driver.connect(url, java.util.Properties())
  }

  override def getParentLogger(): Logger = ???

  override def getConnection(username: String, password: String): Connection =
    ???

  override def getLogWriter(): PrintWriter = ???

  override def getLoginTimeout(): Int = ???

  override def setLoginTimeout(seconds: Int): Unit = ???

  override def setLogWriter(out: PrintWriter): Unit = ???

  override def unwrap[T](iface: Class[T]): T = ???

  override def isWrapperFor(iface: Class[?]): Boolean = ???
}
