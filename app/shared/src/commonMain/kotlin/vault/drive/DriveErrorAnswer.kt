package vault.drive

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private class ErrorAnswer(val error: ErrorBody = ErrorBody())

@Serializable
private class ErrorBody(val errors: List<ErrorReason> = emptyList(), val details: List<ErrorReason> = emptyList())

@Serializable
private class ErrorReason(val reason: String = "")

private val answers = Json { ignoreUnknownKeys = true }

// https://developers.google.com/workspace/drive/api/guides/handle-errors
private val FAULTS = mapOf(
    "storageQuotaExceeded" to DriveFault.STORAGE_FULL,
    "rateLimitExceeded" to DriveFault.RATE_LIMIT,
    "userRateLimitExceeded" to DriveFault.RATE_LIMIT,
    "dailyLimitExceeded" to DriveFault.RATE_LIMIT,
    "domainPolicy" to DriveFault.DOMAIN_POLICY,
    "insufficientPermissions" to DriveFault.MISSING_SCOPE,
    "ACCESS_TOKEN_SCOPE_INSUFFICIENT" to DriveFault.MISSING_SCOPE,
    "authError" to DriveFault.UNAUTHORIZED,
    "notFound" to DriveFault.NOT_FOUND,
    "appNotAuthorizedToFile" to DriveFault.NOT_FOUND,
    "insufficientFilePermissions" to DriveFault.NOT_FOUND,
    "fileIdInUse" to DriveFault.ID_IN_USE,
)

// The reason decides, because one 403 is a full Drive and another a busy
// minute. The number is used only when Google gives no reason we know.
internal fun driveFault(status: Int, body: String): DriveFault =
    reasonsIn(body).firstNotNullOfOrNull(FAULTS::get) ?: when (status) {
        401 -> DriveFault.UNAUTHORIZED
        404 -> DriveFault.NOT_FOUND
        409 -> DriveFault.ID_IN_USE
        429 -> DriveFault.RATE_LIMIT
        // Incomplete upload, slow request, upload session that ended.
        308, 408, 410, in 500..599 -> DriveFault.PASSING
        else -> DriveFault.REFUSED
    }

private fun reasonsIn(body: String): List<String> = try {
    answers.decodeFromString<ErrorAnswer>(body).error.run { errors + details }.map { it.reason }
} catch (_: IllegalArgumentException) {
    emptyList()
}
