package vault.local

import okio.IOException

// File cleanup that follows a committed removal. The rows are already
// gone, so one stubborn file must neither hide the remaining ones nor
// turn a finished removal into an error. False means something stayed
// behind for OrphanSweep to retry.
internal inline fun cleanAfterCommit(delete: () -> Unit): Boolean = try {
    delete()
    true
} catch (_: IOException) {
    false
}
