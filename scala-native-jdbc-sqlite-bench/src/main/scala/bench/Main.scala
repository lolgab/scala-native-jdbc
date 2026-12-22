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

package bench

import java.sql.*
import scala.Array

/** Usage: `run [benchmark...]`, with the benchmarks among reuse, prepare,
  * setString and getString; all of them by default.
  */
object Main {
  val Rows = 1000000
  val Executions = 100000
  val Rounds = 5

  def main(args: Array[String]): Unit = {
    val all = List("reuse", "prepare", "setString", "getString")
    val selected = if (args.isEmpty) all else args.toList
    val c = DriverManager.getConnection("jdbc:sqlite::memory:")
    val s = c.createStatement()
    s.executeUpdate("CREATE TABLE t (id INTEGER PRIMARY KEY)")
    s.executeUpdate(
      s"WITH RECURSIVE n(id) AS (SELECT 1 UNION ALL SELECT id + 1 FROM n WHERE id < $Rows) INSERT INTO t SELECT id FROM n"
    )
    s.executeUpdate("CREATE TABLE s (v TEXT)")
    s.close()
    val ids = randomIds(Executions)
    val strings =
      Array.tabulate(Executions)(i => s"row $i: ascii, é, 日本, 😀 " * 3)

    for (name <- selected) {
      val run: () => Long = name match {
        case "reuse"     => () => reuse(c, ids)
        case "prepare"   => () => prepareEachTime(c, ids)
        case "setString" => () => setStrings(c, strings)
        case "getString" => () => getStrings(c)
        case other       => throw IllegalArgumentException(other)
      }
      val times = (1 to Rounds).map { _ =>
        val start = System.nanoTime()
        val check = run()
        val elapsed = System.nanoTime() - start
        if (check == 0) println("unexpected result")
        elapsed
      }.sorted
      val median = times(Rounds / 2)
      println(
        f"$name%-10s median ${median / 1e6}%8.1f ms  ${median / 1e3 / Executions}%6.2f µs/op  (min ${times.head / 1e6}%.1f ms, max ${times.last / 1e6}%.1f ms, $Executions%d ops, $Rounds%d rounds)"
      )
    }
    c.close()
  }

  private def randomIds(n: Int): Array[Int] = {
    var x = 42L
    Array.fill(n) {
      x = (x * 6364136223846793005L + 1442695040888963407L)
      ((x >>> 33) % Rows).toInt + 1
    }
  }

  /** SELECT id FROM t WHERE id = ?, one prepared statement for all. */
  def reuse(c: Connection, ids: Array[Int]): Long = {
    val p = c.prepareStatement("SELECT id FROM t WHERE id = ?")
    var sum = 0L
    var i = 0
    while (i < ids.length) {
      p.setInt(1, ids(i))
      val rs = p.executeQuery()
      if (rs.next()) sum += rs.getInt(1)
      rs.close()
      i += 1
    }
    p.close()
    sum
  }

  /** The same, preparing a new statement for every execution. */
  def prepareEachTime(c: Connection, ids: Array[Int]): Long = {
    var sum = 0L
    var i = 0
    while (i < ids.length) {
      val p = c.prepareStatement("SELECT id FROM t WHERE id = ?")
      p.setInt(1, ids(i))
      val rs = p.executeQuery()
      if (rs.next()) sum += rs.getInt(1)
      rs.close()
      p.close()
      i += 1
    }
    sum
  }

  /** INSERT of a non-ASCII string, one prepared statement for all. */
  def setStrings(c: Connection, strings: Array[String]): Long = {
    c.createStatement().executeUpdate("DELETE FROM s")
    c.setAutoCommit(false)
    val p = c.prepareStatement("INSERT INTO s VALUES (?)")
    var n = 0L
    var i = 0
    while (i < strings.length) {
      p.setString(1, strings(i))
      n += p.executeUpdate()
      i += 1
    }
    p.close()
    c.commit()
    c.setAutoCommit(true)
    n
  }

  /** Reads back the strings that setString wrote. */
  def getStrings(c: Connection): Long = {
    val s = c.createStatement()
    val count = s.executeQuery("SELECT count(*) FROM s")
    count.next()
    if (count.getInt(1) == 0) {
      s.close()
      setStrings(
        c,
        Array.tabulate(Executions)(i => s"row $i: ascii, é, 日本, 😀 " * 3)
      )
    }
    val s2 = c.createStatement()
    val rs = s2.executeQuery("SELECT v FROM s")
    var length = 0L
    while (rs.next()) length += rs.getString(1).length
    rs.close()
    s2.close()
    s.close()
    length
  }
}
