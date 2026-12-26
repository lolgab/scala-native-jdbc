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

class ConnectionTest extends munit.FunSuite {

  test("an open connection is valid, a closed one is not") {
    val c = DriverManager.getConnection("jdbc:sqlite::memory:")
    assert(c.isValid(0))
    assert(c.isValid(5))
    c.close()
    assert(!c.isValid(0))
  }

  test("statements and result sets lead back to what made them") {
    val c = DriverManager.getConnection("jdbc:sqlite::memory:")
    try {
      val s = c.createStatement()
      assert(s.getConnection() eq c)
      val rs = s.executeQuery("SELECT 1")
      assert(rs.getStatement() eq s)
      val p = c.prepareStatement("SELECT ?")
      assert(p.getConnection() eq c)
      p.setInt(1, 1)
      assert(p.executeQuery().getStatement() eq p)
    } finally c.close()
  }

  test("type map, client info and network timeout") {
    val c = DriverManager.getConnection("jdbc:sqlite::memory:")
    try {
      assert(c.getTypeMap().isEmpty())
      val map = new java.util.HashMap[String, Class[?]]()
      c.setTypeMap(map)
      assert(c.getTypeMap() eq map)
      c.setClientInfo("ApplicationName", "test")
      c.setClientInfo(new java.util.Properties())
      assertEquals(c.getClientInfo("ApplicationName"), null)
      assertEquals(c.getClientInfo(), null)
      c.setNetworkTimeout(null, 1000)
      assertEquals(c.getNetworkTimeout(), 0)
    } finally c.close()
  }
}
