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

package com.github.lolgab.jdbc.sqlite.internal

import scala.scalanative.unsafe.*

/** UTF-8 by hand: the charset encoder and decoder are several times slower on
  * Scala Native, and strings go through here for every bind and every read.
  */
private[sqlite] object Utf8 {

  /** `s` as UTF-8. An unpaired surrogate becomes '?', as with
    * `s.getBytes(UTF_8)`.
    */
  def encode(s: String): Array[Byte] = {
    val n = s.length
    // First pass: the exact length, so that the array is allocated once.
    var length = 0
    var ascii = true
    var i = 0
    while (i < n) {
      val c = s.charAt(i)
      if (c >= 0x80) ascii = false
      if (c < 0x80) length += 1
      else if (c < 0x800) length += 2
      else if (Character.isHighSurrogate(c)) {
        if (i + 1 < n && Character.isLowSurrogate(s.charAt(i + 1))) {
          length += 4
          i += 1
        } else length += 1
      } else if (Character.isLowSurrogate(c)) length += 1
      else length += 3
      i += 1
    }

    val out = new Array[Byte](length)
    if (ascii) {
      i = 0
      while (i < n) {
        out(i) = s.charAt(i).toByte
        i += 1
      }
    } else {
      i = 0
      var j = 0
      while (i < n) {
        val c = s.charAt(i)
        if (c < 0x80) {
          out(j) = c.toByte
          j += 1
        } else if (c < 0x800) {
          out(j) = (0xc0 | (c >> 6)).toByte
          out(j + 1) = (0x80 | (c & 0x3f)).toByte
          j += 2
        } else if (Character.isSurrogate(c)) {
          if (
            Character.isHighSurrogate(c) && i + 1 < n &&
            Character.isLowSurrogate(s.charAt(i + 1))
          ) {
            val cp = Character.toCodePoint(c, s.charAt(i + 1))
            out(j) = (0xf0 | (cp >> 18)).toByte
            out(j + 1) = (0x80 | ((cp >> 12) & 0x3f)).toByte
            out(j + 2) = (0x80 | ((cp >> 6) & 0x3f)).toByte
            out(j + 3) = (0x80 | (cp & 0x3f)).toByte
            j += 4
            i += 1
          } else {
            out(j) = '?'.toByte
            j += 1
          }
        } else {
          out(j) = (0xe0 | (c >> 12)).toByte
          out(j + 1) = (0x80 | ((c >> 6) & 0x3f)).toByte
          out(j + 2) = (0x80 | (c & 0x3f)).toByte
          j += 3
        }
        i += 1
      }
    }
    out
  }

  /** The `length` bytes at `p`, decoded as UTF-8. A byte that does not start a
    * well-formed sequence becomes U+FFFD.
    */
  def decode(p: Ptr[Byte], length: Int): String = {
    if (length == 0) return ""
    // Never more chars than bytes: 1 byte gives 1 char, 4 bytes give 2.
    val out = new Array[Char](length)
    var i = 0
    var j = 0
    // ASCII prefix.
    while (i < length && p(i) >= 0) {
      out(i) = p(i).toChar
      i += 1
    }
    j = i
    while (i < length) {
      val b0 = p(i) & 0xff
      if (b0 < 0x80) {
        out(j) = b0.toChar
        j += 1
        i += 1
      } else if (b0 < 0xe0) {
        if (b0 >= 0xc2 && i + 1 < length && isContinuation(p(i + 1))) {
          out(j) = (((b0 & 0x1f) << 6) | (p(i + 1) & 0x3f)).toChar
          j += 1
          i += 2
        } else {
          out(j) = '\uFFFD'
          j += 1
          i += 1
        }
      } else if (b0 < 0xf0) {
        val cp =
          if (
            i + 2 < length && isContinuation(p(i + 1)) &&
            isContinuation(p(i + 2))
          )
            ((b0 & 0x0f) << 12) | ((p(i + 1) & 0x3f) << 6) | (p(i + 2) & 0x3f)
          else -1
        // Not overlong, not a surrogate.
        if (cp >= 0x800 && (cp < 0xd800 || cp > 0xdfff)) {
          out(j) = cp.toChar
          j += 1
          i += 3
        } else {
          out(j) = '\uFFFD'
          j += 1
          i += 1
        }
      } else {
        val cp =
          if (
            b0 < 0xf5 && i + 3 < length && isContinuation(p(i + 1)) &&
            isContinuation(p(i + 2)) && isContinuation(p(i + 3))
          )
            ((b0 & 0x07) << 18) | ((p(i + 1) & 0x3f) << 12) |
              ((p(i + 2) & 0x3f) << 6) | (p(i + 3) & 0x3f)
          else -1
        if (cp >= 0x10000 && cp <= 0x10ffff) {
          out(j) = Character.highSurrogate(cp)
          out(j + 1) = Character.lowSurrogate(cp)
          j += 2
          i += 4
        } else {
          out(j) = '\uFFFD'
          j += 1
          i += 1
        }
      }
    }
    new String(out, 0, j)
  }

  private inline def isContinuation(b: Byte): Boolean = (b & 0xc0) == 0x80
}
