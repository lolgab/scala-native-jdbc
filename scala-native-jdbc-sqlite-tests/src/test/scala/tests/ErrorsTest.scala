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

package tests

import java.sql.*

/** Failures must reach the caller as SQLException, not read as success. */
class ErrorsTest extends munit.FunSuite {

  private def connection(): Connection = {
    val c = DriverManager.getConnection("jdbc:sqlite::memory:")
    c.createStatement()
      .executeUpdate(
        "CREATE TABLE test (id INTEGER PRIMARY KEY, name TEXT NOT NULL UNIQUE)"
      )
    c
  }

  test("Statement.executeUpdate with invalid SQL throws") {
    val c = connection()
    intercept[SQLException](
      c.createStatement().executeUpdate("INSERT INTO nowhere VALUES (1)")
    )
  }

  test("Statement.executeUpdate violating a constraint throws") {
    val c = connection()
    val s = c.createStatement()
    s.executeUpdate("INSERT INTO test (name) VALUES ('John')")
    intercept[SQLException](
      s.executeUpdate("INSERT INTO test (name) VALUES ('John')")
    )
  }

  test("prepareStatement with invalid SQL throws") {
    val c = connection()
    intercept[SQLException](c.prepareStatement("SELEC nothing"))
  }

  test("binding a parameter index that does not exist throws") {
    val c = connection()
    val p = c.prepareStatement("INSERT INTO test (name) VALUES (?)")
    // xerial, the reference, throws ArrayIndexOutOfBoundsException here; any exception will do.
    intercept[Exception](p.setString(2, "no such parameter"))
  }
}
