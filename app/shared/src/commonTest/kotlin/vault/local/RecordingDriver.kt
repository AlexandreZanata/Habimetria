package vault.local

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.SQLiteStatement

// Real driver that records each executed SQL text, so a test can prove how
// many queries a list needs and which tables it reads. Room looks for changed
// tables in the background, at any moment after a write: that is not recorded.
internal class RecordingDriver(private val inner: SQLiteDriver) : SQLiteDriver by inner {
    val executed = mutableListOf<String>()

    override fun open(fileName: String): SQLiteConnection {
        val connection = inner.open(fileName)
        return object : SQLiteConnection by connection {
            override fun prepare(sql: String): SQLiteStatement = recorded(sql, connection.prepare(sql))
        }
    }

    // Room reuses prepared statements: count runs, not preparations.
    private fun recorded(sql: String, statement: SQLiteStatement) = object : SQLiteStatement by statement {
        private var running = false

        override fun step(): Boolean {
            if (!running && ROOM_CHANGES !in sql) executed += sql
            running = true
            return statement.step()
        }

        override fun reset() {
            running = false
            statement.reset()
        }
    }
}

private const val ROOM_CHANGES = "room_table_modification_log"
