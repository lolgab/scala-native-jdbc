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
import java.sql.*
import com.github.lolgab.jdbc.sqlite.internal.SQLiteConfig
import com.github.lolgab.jdbc.sqlite.internal.SQLiteOps
import com.github.lolgab.jdbc.sqlite.internal.constants.*
import com.github.lolgab.jdbc.sqlite.internal.structs.*
import com.github.lolgab.jdbc.sqlite.internal.functions.*
import scala.scalanative.unsafe.*
import java.util.concurrent.Executor
import java.{util => ju}

class SQLiteConnection(address: String, info: ju.Properties)
    extends Connection {

  def this(address: String) = this(address, new ju.Properties())

  override def createStruct(
      typeName: String,
      attributes: scala.Array[Object]
  ): Struct = unsupported()

  override def setTypeMap(map: ju.Map[String, Class[?]]): Unit = unsupported()

  override def getClientInfo(name: String): String = unsupported()

  override def getClientInfo(): ju.Properties = unsupported()

  override def prepareCall(sql: String): CallableStatement = unsupported()

  override def prepareCall(
      sql: String,
      resultSetType: Int,
      resultSetConcurrency: Int
  ): CallableStatement = unsupported()

  override def prepareCall(
      sql: String,
      resultSetType: Int,
      resultSetConcurrency: Int,
      resultSetHoldability: Int
  ): CallableStatement = unsupported()

  override def createClob(): Clob = unsupported()

  override def setHoldability(holdability: Int): Unit = {
    checkClosed()
    if (holdability != ResultSet.CLOSE_CURSORS_AT_COMMIT) {
      throw SQLException("SQLite only supports CLOSE_CURSORS_AT_COMMIT")
    }
  }

  override def createStatement(
      resultSetType: Int,
      resultSetConcurrency: Int
  ): Statement = createStatement(
    resultSetType,
    resultSetConcurrency,
    ResultSet.CLOSE_CURSORS_AT_COMMIT
  )

  override def createStatement(
      resultSetType: Int,
      resultSetConcurrency: Int,
      resultSetHoldability: Int
  ): Statement = {
    checkCursor(resultSetType, resultSetConcurrency, resultSetHoldability)
    createStatement()
  }

  override def getHoldability(): Int = {
    checkClosed()
    ResultSet.CLOSE_CURSORS_AT_COMMIT
  }

  override def getNetworkTimeout(): Int = unsupported()

  override def clearWarnings(): Unit = ()

  override def createNClob(): NClob = unsupported()

  override def setClientInfo(name: String, value: String): Unit = unsupported()

  override def setClientInfo(properties: ju.Properties): Unit = unsupported()

  override def abort(executor: Executor): Unit = unsupported()

  override def getCatalog(): String = {
    checkClosed()
    null
  }

  override def createArrayOf(
      typeName: String,
      elements: scala.Array[Object]
  ): Array = unsupported()

  override def getTypeMap(): ju.Map[String, Class[?]] = unsupported()

  override def rollback(savepoint: Savepoint): Unit = {
    checkClosed()
    if (autoCommit) {
      throw SQLException("Cannot roll back to a savepoint in auto-commit mode")
    }
    executeSimpleStatement(
      s"ROLLBACK TO SAVEPOINT ${savepoint.getSavepointName}"
    )
  }

  override def isValid(timeout: Int): Boolean = {
    if (timeout < 0) throw SQLException(s"Invalid timeout: $timeout")
    if (isClosed()) false
    else {
      val s = createStatement()
      try s.execute("SELECT 1")
      finally s.close()
    }
  }

  override def setReadOnly(readOnly: Boolean): Unit = {
    if (readOnly != isReadOnly()) {
      throw SQLException(
        "Cannot change the read-only flag of an open connection; use open_mode"
      )
    }
  }

  override def nativeSQL(sql: String): String = sql

  override def setCatalog(catalog: String): Unit = checkClosed()

  override def getMetaData(): DatabaseMetaData = unsupported()

  override def getSchema(): String = {
    checkClosed()
    null
  }

  override def createSQLXML(): SQLXML = unsupported()

  override def createBlob(): Blob = unsupported()

  override def getWarnings(): SQLWarning = null

  override def setNetworkTimeout(executor: Executor, milliseconds: Int): Unit =
    unsupported()

  override def setSchema(schema: String): Unit = checkClosed()

  override def prepareStatement(
      sql: String,
      resultSetType: Int,
      resultSetConcurrency: Int
  ): PreparedStatement = prepareStatement(
    sql,
    resultSetType,
    resultSetConcurrency,
    ResultSet.CLOSE_CURSORS_AT_COMMIT
  )

  override def prepareStatement(
      sql: String,
      resultSetType: Int,
      resultSetConcurrency: Int,
      resultSetHoldability: Int
  ): PreparedStatement = {
    checkCursor(resultSetType, resultSetConcurrency, resultSetHoldability)
    prepareStatement(sql)
  }

  override def prepareStatement(
      sql: String,
      autoGeneratedKeys: Int
  ): PreparedStatement = {
    checkClosed()
    SQLitePreparedStatement(
      this,
      db,
      sql,
      autoGeneratedKeys = autoGeneratedKeys
    )
  }

  override def prepareStatement(
      sql: String,
      columnIndexes: scala.Array[Int]
  ): PreparedStatement = prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)

  override def prepareStatement(
      sql: String,
      columnNames: scala.Array[String]
  ): PreparedStatement = prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)

  override def isReadOnly(): Boolean = {
    checkClosed()
    (config.openFlags & SQLITE_OPEN_READONLY) != 0
  }

  override def unwrap[T](iface: Class[T]): T = SQLiteOps.unwrap(this, iface)

  override def isWrapperFor(iface: Class[?]): Boolean = iface.isInstance(this)

  private[sqlite] val config = SQLiteConfig(address, info)
  private var db: Ptr[sqlite3] = null
  private var closed = false
  private var autoCommit = true

  private val openStatements = new ju.HashSet[SQLiteStatement]()

  private[sqlite] def registerStatement(s: SQLiteStatement): Unit =
    openStatements.add(s)

  private[sqlite] def unregisterStatement(s: SQLiteStatement): Unit =
    openStatements.remove(s)

  private[sqlite] def openStatementCount(): Int = {
    checkClosed()
    var count = 0
    var stmt = sqlite3_next_stmt(db, null)
    while (stmt != null) {
      count += 1
      stmt = sqlite3_next_stmt(db, stmt)
    }
    count
  }

  locally {
    val result = Zone {
      val dbPtr = alloc[Ptr[sqlite3]]()
      val result = sqlite3_open_v2(
        toCString(config.filename),
        dbPtr,
        config.openFlags,
        null
      )
      db = !dbPtr
      result
    }
    try {
      if (result != SQLITE_OK) {
        val message = s"Failed to open database: ${config.filename}"
        throw (
          if (db == null) SQLException(message)
          else SQLiteOps.sqliteException(db, message)
        )
      }
      sqlite3_busy_timeout(db, config.busyTimeout)
      config.limits.foreach((id, value) => sqlite3_limit(db, id, value))
      config.pragmas.foreach((key, value) =>
        executePragma(s"PRAGMA $key=$value")
      )
    } catch {
      case e: SQLException =>
        // SQLite returns a handle even when opening fails.
        sqlite3_close_v2(db)
        db = null
        throw e
    }
  }

  override def createStatement(): Statement = {
    checkClosed()
    SQLiteStatement(this, db)
  }

  override def prepareStatement(sql: String): PreparedStatement =
    prepareStatement(sql, autoGeneratedKeys = Statement.NO_GENERATED_KEYS)

  override def setAutoCommit(autoCommit: Boolean): Unit = {
    checkClosed()
    if (this.autoCommit != autoCommit) {
      executeSimpleStatement(
        if (autoCommit) "COMMIT" else config.beginStatement
      )
      this.autoCommit = autoCommit
    }
  }

  override def getAutoCommit(): Boolean = {
    checkClosed()
    autoCommit
  }

  override def commit(): Unit = {
    checkClosed()
    if (!autoCommit) {
      executeSimpleStatement("COMMIT")
      executeSimpleStatement(config.beginStatement)
    }
  }

  override def rollback(): Unit = {
    checkClosed()
    if (!autoCommit) {
      executeSimpleStatement("ROLLBACK")
      executeSimpleStatement(config.beginStatement)
    }
  }

  override def close(): Unit = {
    if (!closed) {
      if (!autoCommit) {
        try {
          rollback()
        } catch {
          case _: SQLException => // Ignore
        }
      }
      val statements = new ju.ArrayList[SQLiteStatement](openStatements)
      openStatements.clear()
      statements.forEach(_.close())
      // Stray handles would keep the connection and its file locks alive.
      var stmt = sqlite3_next_stmt(db, null)
      while (stmt != null) {
        sqlite3_finalize(stmt)
        stmt = sqlite3_next_stmt(db, null)
      }
      sqlite3_close_v2(db)
      closed = true
      db = null
    }
  }

  override def isClosed(): Boolean = closed

  override def setSavepoint(): Savepoint = {
    checkClosed()
    if (autoCommit) {
      throw SQLException("Cannot set savepoint in auto-commit mode")
    }
    val id = savepointCounter.getAndIncrement()
    val name = s"SAVEPOINT_$id"
    executeSimpleStatement(s"SAVEPOINT $name")
    SQLiteSavepoint(id, name)
  }

  override def setSavepoint(name: String): Savepoint = {
    checkClosed()
    if (autoCommit) {
      throw SQLException("Cannot set savepoint in auto-commit mode")
    }
    executeSimpleStatement(s"SAVEPOINT $name")
    SQLiteSavepoint(-1, name)
  }

  override def releaseSavepoint(savepoint: Savepoint): Unit = {
    checkClosed()
    if (autoCommit) {
      throw SQLException("Cannot release savepoint in auto-commit mode")
    }
    executeSimpleStatement(s"RELEASE SAVEPOINT ${savepoint.getSavepointName}")
  }

  override def getTransactionIsolation(): Int = {
    checkClosed()
    Connection.TRANSACTION_SERIALIZABLE // SQLite only supports serializable transactions
  }

  override def setTransactionIsolation(level: Int): Unit = {
    checkClosed()
    if (level != Connection.TRANSACTION_SERIALIZABLE) {
      throw SQLException("SQLite only supports TRANSACTION_SERIALIZABLE")
    }
  }

  private def checkCursor(
      resultSetType: Int,
      resultSetConcurrency: Int,
      resultSetHoldability: Int
  ): Unit = {
    checkClosed()
    if (resultSetType != ResultSet.TYPE_FORWARD_ONLY) {
      throw SQLException("SQLite only supports TYPE_FORWARD_ONLY result sets")
    }
    if (resultSetConcurrency != ResultSet.CONCUR_READ_ONLY) {
      throw SQLException("SQLite only supports CONCUR_READ_ONLY result sets")
    }
    if (resultSetHoldability != ResultSet.CLOSE_CURSORS_AT_COMMIT) {
      throw SQLException("SQLite only supports CLOSE_CURSORS_AT_COMMIT")
    }
  }

  private def checkClosed(): Unit = {
    if (closed) {
      throw SQLException("Connection is closed")
    }
  }

  private def executeSimpleStatement(sql: String): Unit = {
    Zone {
      SQLiteOps.withStatement(db, sql) { stmt =>
        val result = sqlite3_step(stmt)
        if (result != SQLITE_DONE) {
          throw SQLiteOps.sqliteException(
            db,
            s"Failed to execute statement: $sql"
          )
        }
      }
    }
  }

  // Some pragmas, like journal_mode, return a row.
  private def executePragma(sql: String): Unit = {
    Zone {
      SQLiteOps.withStatement(db, sql) { stmt =>
        var result = sqlite3_step(stmt)
        while (result == SQLITE_ROW) result = sqlite3_step(stmt)
        if (result != SQLITE_DONE) {
          throw SQLiteOps.sqliteException(db, s"Failed to execute: $sql")
        }
      }
    }
  }

  private object savepointCounter {
    private var counter = 0
    def getAndIncrement(): Int = {
      val current = counter
      counter += 1
      current
    }
  }
}

class SQLiteSavepoint(id: Int, name: String) extends Savepoint {
  override def getSavepointId(): Int = {
    if (id < 0) throw SQLException("Named savepoint does not have an ID")
    id
  }

  override def getSavepointName(): String = name
}
