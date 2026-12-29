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

import com.github.lolgab.jdbc.sqlite.internal.SQLiteOps
import java.sql.{ParameterMetaData, SQLException, Types}

/** Types come from the values bound so far. */
class SQLiteParameterMetaData(
    params: Array[AnyRef],
    checkClosed: () => Unit
) extends ParameterMetaData {

  override def getParameterCount(): Int = {
    checkClosed()
    params.length
  }

  override def getParameterType(param: Int): Int = {
    checkIndex(param)
    params(param - 1) match {
      case null                 => Types.NULL
      case _: java.lang.Integer => Types.INTEGER
      case _: java.lang.Long    => Types.BIGINT
      case _: java.lang.Double  => Types.REAL
      case _                    => Types.VARCHAR
    }
  }

  override def getParameterTypeName(param: Int): String =
    getParameterType(param) match {
      case Types.NULL    => "NULL"
      case Types.INTEGER => "INTEGER"
      case Types.BIGINT  => "BIGINT"
      case Types.REAL    => "REAL"
      case _             => "VARCHAR"
    }

  override def getParameterClassName(param: Int): String = {
    checkClosed()
    "java.lang.String"
  }

  override def getParameterMode(param: Int): Int =
    ParameterMetaData.parameterModeIn

  override def getPrecision(param: Int): Int = 0

  override def getScale(param: Int): Int = 0

  override def isNullable(param: Int): Int = ParameterMetaData.parameterNullable

  override def isSigned(param: Int): Boolean = true

  override def unwrap[T](iface: Class[T]): T = SQLiteOps.unwrap(this, iface)

  override def isWrapperFor(iface: Class[?]): Boolean = iface.isInstance(this)

  private def checkIndex(param: Int): Unit = {
    checkClosed()
    if (param < 1 || param > params.length) {
      throw SQLException("Parameter index is invalid")
    }
  }
}
