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

import java.io.{InputStream, OutputStream, Reader, Writer}

trait Clob {
  def length(): Long
  def getSubString(pos: Long, length: Int): String
  def getCharacterStream(): Reader
  def getCharacterStream(pos: Long, length: Long): Reader
  def getAsciiStream(): InputStream
  def position(searchstr: String, start: Long): Long
  def position(searchstr: Clob, start: Long): Long
  def setString(pos: Long, str: String): Int
  def setString(pos: Long, str: String, offset: Int, len: Int): Int
  def setAsciiStream(pos: Long): OutputStream
  def setCharacterStream(pos: Long): Writer
  def truncate(len: Long): Unit
  def free(): Unit
}
