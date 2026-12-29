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

class ParameterMetaDataTest extends munit.FunSuite {

  test("parameter types follow the bound values") {
    val c = DriverManager.getConnection("jdbc:sqlite::memory:")
    try {
      val p = c.prepareStatement("SELECT ?, ?, ?, ?, ?")
      p.setInt(1, 1)
      val md = p.getParameterMetaData()
      assertEquals(md.getParameterCount(), 5)
      assertEquals(md.getParameterType(1), Types.INTEGER)
      assertEquals(md.getParameterType(2), Types.NULL)
      assertEquals(md.getParameterTypeName(2), "NULL")
      p.setLong(2, 2L)
      p.setDouble(3, 3.0)
      p.setString(4, "4")
      p.setBoolean(5, true)
      val types =
        (1 to 5).map(i => (md.getParameterType(i), md.getParameterTypeName(i)))
      assertEquals(
        types.toList,
        List(
          (Types.INTEGER, "INTEGER"),
          (Types.BIGINT, "BIGINT"),
          (Types.REAL, "REAL"),
          (Types.VARCHAR, "VARCHAR"),
          (Types.INTEGER, "INTEGER")
        )
      )
      assertEquals(md.getParameterClassName(1), "java.lang.String")
      assertEquals(md.getParameterMode(1), ParameterMetaData.parameterModeIn)
      assertEquals(md.isNullable(1), ParameterMetaData.parameterNullable)
      assert(md.isSigned(1))
      assertEquals(md.getPrecision(1), 0)
      assertEquals(md.getScale(1), 0)
      intercept[SQLException](md.getParameterType(0))
      intercept[SQLException](md.getParameterType(6))
    } finally c.close()
  }
}
