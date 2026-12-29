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

trait ParameterMetaData extends Wrapper {
  def getParameterCount(): Int
  def isNullable(param: Int): Int
  def isSigned(param: Int): Boolean
  def getPrecision(param: Int): Int
  def getScale(param: Int): Int
  def getParameterType(param: Int): Int
  def getParameterTypeName(param: Int): String
  def getParameterClassName(param: Int): String
  def getParameterMode(param: Int): Int
}

object ParameterMetaData {
  final val parameterNoNulls = 0
  final val parameterNullable = 1
  final val parameterNullableUnknown = 2
  final val parameterModeUnknown = 0
  final val parameterModeIn = 1
  final val parameterModeInOut = 2
  final val parameterModeOut = 4
}
