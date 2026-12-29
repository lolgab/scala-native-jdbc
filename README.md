# scala-native-jdbc

JDBC driver implementations for Scala Native

The libraries need Scala 3.9 or later.

## Implementations

### SQLite

Add the following dependency to your build:
```scala
"com.github.lolgab" %%% "scala-native-jdbc-sqlite" % "0.1.0"
```

Connection settings come from the URL
(`jdbc:sqlite:app.db?busy_timeout=1000&journal_mode=WAL`) or from
`Properties`: `busy_timeout`, `open_mode`, `shared_cache`,
`transaction_mode`, `limit_*`, `date_class`, `date_precision`,
`date_string_format`, and pragmas such as `journal_mode`, `foreign_keys`
and `synchronous`.

`date_string_format` is a `DateTimeFormatter` pattern. Local time comes from
the operating system, so `scala-java-time-tzdb` is not needed.

Not supported yet:
- `Connection.getMetaData` (`DatabaseMetaData`)
- `Calendar` overloads
- user-defined functions, hooks, backup and extension loading

### DuckDB

Add the following dependency to your build:
```scala
"com.github.lolgab" %%% "scala-native-jdbc-duckdb" % "0.1.0"
```

## Published libraries

Some Scala JDBC libraries were published under `com.github.lolgab` until
the official repositories start supporting Scala Native.

### [magnum](https://github.com/augustnagro/magnum)

Add the following dependency to your build:

```scala
"com.github.lolgab" %%% "magnum" % "1.3.1"
```

### [scalasql](https://github.com/com-lihaoyi/scalasql)

Add the following dependency to your build:

```scala
"com.github.lolgab" %%% "scalasql" % "0.1.20"
```
