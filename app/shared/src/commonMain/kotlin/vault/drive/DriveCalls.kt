package vault.drive

import kotlin.random.Random

private const val FIRST_WAIT_MS = 1_000L

// Makes requests on behalf of one sending, with one token in memory only.
// Waits in here are few and short: beyond them the system runs it later.
internal class DriveCalls(
    private val access: DriveAccess,
    private val pause: suspend (Long) -> Unit,
    private val waits: Int = 3,
    private var token: String? = null,
    private val account: () -> String? = { null },
    // Looks at each new token before it is used, and throws to refuse it.
    private val accept: suspend (token: String) -> Unit = {},
) {
    private var accepted: String? = null

    suspend fun <T> make(request: suspend (token: String) -> T): T {
        var waited = 0
        var renewed = false
        while (true) {
            val current = token ?: newToken().also { token = it }
            try {
                if (accepted != current) accept(current)
                accepted = current
                return request(current)
            } catch (e: DriveException) {
                when {
                    e.fault == DriveFault.UNAUTHORIZED -> {
                        access.discard(current)
                        token = null
                        // Google refused a new one too: the user must connect.
                        if (renewed) throw e
                        renewed = true
                    }
                    e.fault.passes && waited < waits -> pause((FIRST_WAIT_MS shl waited++) + Random.nextLong(FIRST_WAIT_MS))
                    else -> throw e
                }
            }
        }
    }

    private suspend fun newToken(): String = when (val grant = access.token(account())) {
        is DriveGrant.Granted -> grant.token
        DriveGrant.NeedsUser, DriveGrant.Refused -> throw DriveException(DriveFault.UNAUTHORIZED)
        DriveGrant.NotEnabled -> throw DriveException(DriveFault.REFUSED)
        DriveGrant.Unreachable -> throw DriveException(DriveFault.PASSING)
    }
}
