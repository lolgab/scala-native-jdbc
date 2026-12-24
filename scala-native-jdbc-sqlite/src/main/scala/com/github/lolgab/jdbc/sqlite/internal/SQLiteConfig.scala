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

import java.sql.SQLException
import java.{util => ju}

import constants.*

/** Connection settings from the URL and Properties, with xerial's names and
  * defaults.
  */
private[sqlite] final class SQLiteConfig private (
    val filename: String,
    props: ju.Properties
) {
  import SQLiteConfig.*

  val openFlags: Int = {
    val base = props.getProperty("open_mode") match {
      case null => SQLITE_OPEN_READWRITE | SQLITE_OPEN_CREATE
      case mode => parseInt("open_mode", mode)
    }
    val shared =
      if (java.lang.Boolean.parseBoolean(props.getProperty("shared_cache")))
        SQLITE_OPEN_SHAREDCACHE
      else 0
    base | shared | SQLITE_OPEN_URI
  }

  val busyTimeout: Int =
    parseInt("busy_timeout", props.getProperty("busy_timeout", "3000"))

  val beginStatement: String =
    props.getProperty("transaction_mode", "DEFERRED").toUpperCase match {
      case "DEFERRED"  => "BEGIN"
      case "IMMEDIATE" => "BEGIN IMMEDIATE"
      case "EXCLUSIVE" => "BEGIN EXCLUSIVE"
      case other => throw SQLException(s"Invalid transaction_mode: $other")
    }

  /** How dates are bound: "INTEGER", "TEXT" or "REAL". */
  val dateClass: String =
    props.getProperty("date_class", "INTEGER").toUpperCase match {
      case c @ ("INTEGER" | "TEXT" | "REAL") => c
      case other => throw SQLException(s"Invalid date_class: $other")
    }

  /** Milliseconds per unit of an INTEGER date. */
  val dateMultiplier: Long =
    props.getProperty("date_precision", "MILLISECONDS").toUpperCase match {
      case "MILLISECONDS" => 1L
      case "SECONDS"      => 1000L
      case other => throw SQLException(s"Invalid date_precision: $other")
    }

  val dateFormat: DateFormat = DateFormat(
    props.getProperty("date_string_format", "yyyy-MM-dd HH:mm:ss.SSS")
  )

  val limits: Seq[(Int, Int)] =
    limitIds.toSeq.flatMap { (name, id) =>
      Option(props.getProperty(name)).map(v => id -> parseInt(name, v))
    }

  val pragmas: Seq[(String, String)] = {
    val result = Seq.newBuilder[(String, String)]
    props.stringPropertyNames().forEach { key =>
      if (executablePragmas.contains(key))
        result += key -> props.getProperty(key)
    }
    result.result()
  }
}

private[sqlite] object SQLiteConfig {

  /** `address` is the URL without `jdbc:sqlite:`. Known pragmas in its query
    * string become properties unless `info` already sets them; other parameters
    * stay for SQLite's URI parser.
    */
  def apply(address: String, info: ju.Properties): SQLiteConfig = {
    val props = new ju.Properties()
    if (info != null) props.putAll(info)
    val delimiter = address.indexOf('?')
    if (delimiter == -1) new SQLiteConfig(address, props)
    else {
      val kept = Seq.newBuilder[String]
      // Reversed so that the last of a repeated pragma wins.
      address
        .substring(delimiter + 1)
        .split("&")
        .reverseIterator
        .map(_.trim)
        .filter(_.nonEmpty)
        .foreach { parameter =>
          val kv = parameter.split("=")
          val key = kv(0).trim.toLowerCase
          if (pragmaNames.contains(key)) {
            if (kv.length == 1)
              throw SQLException(
                s"Please specify a value for PRAGMA $key in URL jdbc:sqlite:$address"
              )
            val value = kv(1).trim
            if (value.nonEmpty && !props.containsKey(key))
              props.setProperty(key, value)
          } else kept += parameter
        }
      val query = kept.result().reverse
      val filename =
        if (query.isEmpty) address.substring(0, delimiter)
        else address.substring(0, delimiter) + query.mkString("?", "&", "")
      new SQLiteConfig(filename, props)
    }
  }

  private def parseInt(name: String, value: String): Int =
    try value.trim.toInt
    catch {
      case _: NumberFormatException =>
        throw SQLException(s"Invalid value for $name: $value")
    }

  private val limitIds = Map(
    "limit_length" -> 0,
    "limit_sql_length" -> 1,
    "limit_column" -> 2,
    "limit_expr_depth" -> 3,
    "limit_compound_select" -> 4,
    "limit_vdbe_op" -> 5,
    "limit_function_arg" -> 6,
    "limit_attached" -> 7,
    "limit_like_pattern_length" -> 8,
    "limit_variable_number" -> 9,
    "limit_trigger_depth" -> 10,
    "limit_worker_threads" -> 11
  )

  private val executablePragmas = Set(
    "cache_size",
    "mmap_size",
    "case_sensitive_like",
    "count_changes",
    "default_cache_size",
    "defer_foreign_keys",
    "empty_result_callback",
    "encoding",
    "foreign_keys",
    "full_column_names",
    "fullsync",
    "incremental_vacuum",
    "journal_mode",
    "journal_size_limit",
    "legacy_alter_table",
    "legacy_file_format",
    "locking_mode",
    "page_size",
    "max_page_count",
    "read_uncommitted",
    "recursive_triggers",
    "reverse_unordered_selects",
    "secure_delete",
    "short_column_names",
    "synchronous",
    "temp_store",
    "temp_store_directory",
    "user_version",
    "application_id"
  )

  // Keys taken out of the URL; only executablePragmas run as PRAGMA statements.
  private val pragmaNames = executablePragmas ++ limitIds.keySet ++ Set(
    "open_mode",
    "shared_cache",
    "enable_load_extension",
    "busy_timeout",
    "transaction_mode",
    "date_precision",
    "date_class",
    "date_string_format",
    "hexkey_mode",
    "password",
    "limit_page_count",
    "jdbc.explicit_readonly",
    "jdbc.get_generated_keys"
  )
}
