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

// Codes and messages from sqlite-jdbc's SQLiteErrorCode.java,
// Copyright 2009 Taro L. Saito, Apache License 2.0.

package org.sqlite

enum SQLiteErrorCode(val code: Int, val message: String)
    extends java.lang.Enum[SQLiteErrorCode] {
  case UNKNOWN_ERROR extends SQLiteErrorCode(-1, "unknown error")
  case SQLITE_OK extends SQLiteErrorCode(0, "Successful result")
  case SQLITE_ERROR extends SQLiteErrorCode(1, "SQL error or missing database")
  case SQLITE_INTERNAL
      extends SQLiteErrorCode(2, "Internal logic error in SQLite")
  case SQLITE_PERM extends SQLiteErrorCode(3, "Access permission denied")
  case SQLITE_ABORT
      extends SQLiteErrorCode(4, "Callback routine requested an abort")
  case SQLITE_BUSY extends SQLiteErrorCode(5, "The database file is locked")
  case SQLITE_LOCKED
      extends SQLiteErrorCode(6, "A table in the database is locked")
  case SQLITE_NOMEM extends SQLiteErrorCode(7, "A malloc() failed")
  case SQLITE_READONLY
      extends SQLiteErrorCode(8, "Attempt to write a readonly database")
  case SQLITE_INTERRUPT
      extends SQLiteErrorCode(9, "Operation terminated by sqlite3_interrupt()")
  case SQLITE_IOERR
      extends SQLiteErrorCode(10, "Some kind of disk I/O error occurred")
  case SQLITE_CORRUPT
      extends SQLiteErrorCode(11, "The database disk image is malformed")
  case SQLITE_NOTFOUND
      extends SQLiteErrorCode(12, "NOT USED. Table or record not found")
  case SQLITE_FULL
      extends SQLiteErrorCode(13, "Insertion failed because database is full")
  case SQLITE_CANTOPEN
      extends SQLiteErrorCode(14, "Unable to open the database file")
  case SQLITE_PROTOCOL
      extends SQLiteErrorCode(15, "NOT USED. Database lock protocol error")
  case SQLITE_EMPTY extends SQLiteErrorCode(16, "Database is empty")
  case SQLITE_SCHEMA extends SQLiteErrorCode(17, "The database schema changed")
  case SQLITE_TOOBIG
      extends SQLiteErrorCode(18, "String or BLOB exceeds size limit")
  case SQLITE_CONSTRAINT
      extends SQLiteErrorCode(19, "Abort due to constraint violation")
  case SQLITE_MISMATCH extends SQLiteErrorCode(20, "Data type mismatch")
  case SQLITE_MISUSE extends SQLiteErrorCode(21, "Library used incorrectly")
  case SQLITE_NOLFS
      extends SQLiteErrorCode(22, "Uses OS features not supported on host")
  case SQLITE_AUTH extends SQLiteErrorCode(23, "Authorization denied")
  case SQLITE_FORMAT
      extends SQLiteErrorCode(24, "Auxiliary database format error")
  case SQLITE_RANGE
      extends SQLiteErrorCode(25, "2nd parameter to sqlite3_bind out of range")
  case SQLITE_NOTADB
      extends SQLiteErrorCode(26, "File opened that is not a database file")
  case SQLITE_NOTICE
      extends SQLiteErrorCode(27, "Notifications from sqlite3_log()")
  case SQLITE_WARNING extends SQLiteErrorCode(28, "Warnings from sqlite3_log()")
  case SQLITE_ROW
      extends SQLiteErrorCode(100, "sqlite3_step() has another row ready")
  case SQLITE_DONE
      extends SQLiteErrorCode(101, "sqlite3_step() has finished executing")
  case SQLITE_ABORT_ROLLBACK
      extends SQLiteErrorCode(
        516,
        "The transaction that was active when the SQL statement first started was rolled back"
      )
  case SQLITE_AUTH_USER
      extends SQLiteErrorCode(
        279,
        "An operation was attempted on a database for which the logged in user lacks sufficient authorization"
      )
  case SQLITE_BUSY_RECOVERY
      extends SQLiteErrorCode(
        261,
        "Another process is busy recovering a WAL mode database file following a crash"
      )
  case SQLITE_BUSY_SNAPSHOT
      extends SQLiteErrorCode(
        517,
        "Another database connection has already written to the database"
      )
  case SQLITE_BUSY_TIMEOUT
      extends SQLiteErrorCode(
        773,
        "A blocking Posix advisory file lock request in the VFS layer failed due to a timeout"
      )
  case SQLITE_CANTOPEN_CONVPATH
      extends SQLiteErrorCode(
        1038,
        "cygwin_conv_path() system call failed while trying to open a file"
      )
  case SQLITE_CANTOPEN_DIRTYWAL extends SQLiteErrorCode(1294, "Not used")
  case SQLITE_CANTOPEN_FULLPATH
      extends SQLiteErrorCode(
        782,
        "The operating system was unable to convert the filename into a full pathname"
      )
  case SQLITE_CANTOPEN_ISDIR
      extends SQLiteErrorCode(526, "The file is really a directory")
  case SQLITE_CANTOPEN_NOTEMPDIR extends SQLiteErrorCode(270, "No longer used")
  case SQLITE_CANTOPEN_SYMLINK
      extends SQLiteErrorCode(
        1550,
        "The file is a symbolic link but SQLITE_OPEN_NOFOLLOW flag is used"
      )
  case SQLITE_CONSTRAINT_CHECK
      extends SQLiteErrorCode(275, "A CHECK constraint failed")
  case SQLITE_CONSTRAINT_COMMITHOOK
      extends SQLiteErrorCode(531, "A commit hook callback returned non-zero")
  case SQLITE_CONSTRAINT_DATATYPE
      extends SQLiteErrorCode(
        3091,
        "An insert or update attempted to store a value inconsistent with the column's declared type in a table defined as STRICT"
      )
  case SQLITE_CONSTRAINT_FOREIGNKEY
      extends SQLiteErrorCode(787, "A foreign key constraint failed")
  case SQLITE_CONSTRAINT_FUNCTION
      extends SQLiteErrorCode(1043, "Error reported by extension function")
  case SQLITE_CONSTRAINT_NOTNULL
      extends SQLiteErrorCode(1299, "A NOT NULL constraint failed")
  case SQLITE_CONSTRAINT_PINNED
      extends SQLiteErrorCode(
        2835,
        "An UPDATE trigger attempted to delete the row that was being updated in the middle of the update"
      )
  case SQLITE_CONSTRAINT_PRIMARYKEY
      extends SQLiteErrorCode(1555, "A PRIMARY KEY constraint failed")
  case SQLITE_CONSTRAINT_ROWID
      extends SQLiteErrorCode(2579, "rowid is not unique")
  case SQLITE_CONSTRAINT_TRIGGER
      extends SQLiteErrorCode(
        1811,
        "A RAISE function within a trigger fired, causing the SQL statement to abort"
      )
  case SQLITE_CONSTRAINT_UNIQUE
      extends SQLiteErrorCode(2067, "A UNIQUE constraint failed")
  case SQLITE_CONSTRAINT_VTAB
      extends SQLiteErrorCode(
        2323,
        "Error reported by application-defined virtual table"
      )
  case SQLITE_CORRUPT_INDEX
      extends SQLiteErrorCode(
        779,
        "SQLite detected an entry is or was missing from an index"
      )
  case SQLITE_CORRUPT_SEQUENCE
      extends SQLiteErrorCode(
        523,
        "the schema of the sqlite_sequence table is corrupt"
      )
  case SQLITE_CORRUPT_VTAB
      extends SQLiteErrorCode(267, "Content in the virtual table is corrupt")
  case SQLITE_ERROR_MISSING_COLLSEQ
      extends SQLiteErrorCode(
        257,
        "An SQL statement could not be prepared because a collating sequence named in that SQL statement could not be located"
      )
  case SQLITE_ERROR_RETRY extends SQLiteErrorCode(513, "used internally")
  case SQLITE_ERROR_SNAPSHOT
      extends SQLiteErrorCode(
        769,
        "the historical snapshot is no longer available"
      )
  case SQLITE_IOERR_ACCESS
      extends SQLiteErrorCode(3338, "I/O error within the xAccess")
  case SQLITE_IOERR_AUTH
      extends SQLiteErrorCode(7178, "reserved for use by extensions")
  case SQLITE_IOERR_BEGIN_ATOMIC
      extends SQLiteErrorCode(
        7434,
        "the underlying operating system reported and error on the SQLITE_FCNTL_BEGIN_ATOMIC_WRITE file-control"
      )
  case SQLITE_IOERR_BLOCKED extends SQLiteErrorCode(2826, "no longer used")
  case SQLITE_IOERR_CHECKRESERVEDLOCK
      extends SQLiteErrorCode(3594, "I/O error within xCheckReservedLock")
  case SQLITE_IOERR_CLOSE
      extends SQLiteErrorCode(4106, "I/O error within xClose")
  case SQLITE_IOERR_COMMIT_ATOMIC
      extends SQLiteErrorCode(
        7690,
        "the underlying operating system reported and error on the SQLITE_FCNTL_COMMIT_ATOMIC_WRITE file-control"
      )
  case SQLITE_IOERR_CONVPATH
      extends SQLiteErrorCode(6666, "cygwin_conv_path() system call failed")
  case SQLITE_IOERR_CORRUPTFS
      extends SQLiteErrorCode(
        8458,
        "I/O error in the VFS layer, a seek or read failure was due to the request not falling within the file's boundary rather than an ordinary device failure"
      )
  case SQLITE_IOERR_DATA
      extends SQLiteErrorCode(
        8202,
        "I/O error in the VFS shim, the checksum on a page of the database file is incorrect"
      )
  case SQLITE_IOERR_DELETE
      extends SQLiteErrorCode(2570, "I/O error within xDelete")
  case SQLITE_IOERR_DELETE_NOENT
      extends SQLiteErrorCode(5898, "The file being deleted does not exist")
  case SQLITE_IOERR_DIR_CLOSE extends SQLiteErrorCode(4362, "no longer used")
  case SQLITE_IOERR_DIR_FSYNC
      extends SQLiteErrorCode(
        1290,
        "I/O error in the VFS layer while trying to invoke fsync() on a directory"
      )
  case SQLITE_IOERR_FSTAT
      extends SQLiteErrorCode(
        1802,
        "I/O error in the VFS layer while trying to invoke fstat()"
      )
  case SQLITE_IOERR_FSYNC
      extends SQLiteErrorCode(
        1034,
        "I/O error in the VFS layer while trying to flush previously written content"
      )
  case SQLITE_IOERR_GETTEMPPATH
      extends SQLiteErrorCode(
        6410,
        "Unable to determine a suitable directory in which to place temporary files"
      )
  case SQLITE_IOERR_LOCK
      extends SQLiteErrorCode(
        3850,
        "I/O error in the advisory file locking logic"
      )
  case SQLITE_IOERR_MMAP
      extends SQLiteErrorCode(
        6154,
        "I/O error while trying to map or unmap part of the database file"
      )
  case SQLITE_IOERR_NOMEM
      extends SQLiteErrorCode(3082, "Unable to allocate sufficient memory")
  case SQLITE_IOERR_RDLOCK
      extends SQLiteErrorCode(2314, "I/O error within xLock")
  case SQLITE_IOERR_READ
      extends SQLiteErrorCode(
        266,
        "I/O error in the VFS layer while trying to read from a file on disk"
      )
  case SQLITE_IOERR_ROLLBACK_ATOMIC
      extends SQLiteErrorCode(
        7946,
        "the underlying operating system reported and error on the SQLITE_FCNTL_ROLLBACK_ATOMIC_WRITE file-control"
      )
  case SQLITE_IOERR_SEEK
      extends SQLiteErrorCode(
        5642,
        "I/O error while trying to seek a file descriptor"
      )
  case SQLITE_IOERR_SHMLOCK extends SQLiteErrorCode(5130, "no longer used")
  case SQLITE_IOERR_SHMMAP
      extends SQLiteErrorCode(
        5386,
        "I/O error within xShmMap while trying to map a shared memory segment"
      )
  case SQLITE_IOERR_SHMOPEN
      extends SQLiteErrorCode(
        4618,
        "I/O error within xShmMap while trying to open a new shared memory segment"
      )
  case SQLITE_IOERR_SHMSIZE
      extends SQLiteErrorCode(
        4874,
        "I/O error within xShmMap while trying to resize an existing shared memory segment"
      )
  case SQLITE_IOERR_SHORT_READ
      extends SQLiteErrorCode(
        522,
        "The VFS layer was unable to obtain as many bytes as was requested"
      )
  case SQLITE_IOERR_TRUNCATE
      extends SQLiteErrorCode(
        1546,
        "I/O error in the VFS layer while trying to truncate a file to a smaller size"
      )
  case SQLITE_IOERR_UNLOCK
      extends SQLiteErrorCode(2058, "I/O error within xUnlock")
  case SQLITE_IOERR_VNODE
      extends SQLiteErrorCode(6922, "reserved for use by extensions")
  case SQLITE_IOERR_WRITE
      extends SQLiteErrorCode(
        778,
        "I/O error in the VFS layer while trying to write to a file on disk"
      )
  case SQLITE_LOCKED_SHAREDCACHE
      extends SQLiteErrorCode(
        262,
        "Contention with a different database connection that shares the cache"
      )
  case SQLITE_LOCKED_VTAB
      extends SQLiteErrorCode(518, "reserved for use by extensions")
  case SQLITE_NOTICE_RECOVER_ROLLBACK
      extends SQLiteErrorCode(539, "a hot journal is rolled back")
  case SQLITE_NOTICE_RECOVER_WAL
      extends SQLiteErrorCode(283, "a WAL mode database file is recovered")
  case SQLITE_OK_LOAD_PERMANENTLY
      extends SQLiteErrorCode(
        256,
        "the extension remains loaded into the process address space after the database connection closes"
      )
  case SQLITE_READONLY_CANTINIT
      extends SQLiteErrorCode(
        1288,
        "the current process does not have write permission on the shared memory region"
      )
  case SQLITE_READONLY_CANTLOCK
      extends SQLiteErrorCode(
        520,
        "The shared-memory file associated with that database is read-only"
      )
  case SQLITE_READONLY_DBMOVED
      extends SQLiteErrorCode(
        1032,
        "The database file has been moved since it was opened"
      )
  case SQLITE_READONLY_DIRECTORY
      extends SQLiteErrorCode(
        1544,
        "Process does not have permission to create a journal file in the same directory as the database and the creation of a journal file is a prerequisite for writing"
      )
  case SQLITE_READONLY_RECOVERY
      extends SQLiteErrorCode(264, "The database file needs to be recovered")
  case SQLITE_READONLY_ROLLBACK
      extends SQLiteErrorCode(776, "Hot journal needs to be rolled back")
  case SQLITE_WARNING_AUTOINDEX
      extends SQLiteErrorCode(284, "automatic indexing is used")

  override def toString(): String = s"[${name()}] $message"
}

object SQLiteErrorCode {
  private val byCode = values.map(e => e.code -> e).toMap

  def getErrorCode(errorCode: Int): SQLiteErrorCode =
    byCode.getOrElse(errorCode, UNKNOWN_ERROR)
}
