package vault.drive

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import okio.ByteString.Companion.toByteString
import okio.FileSystem
import vault.local.newLocalId
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull

private const val ADDRESS = "https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable&upload_id=A%2Bb_c-1"

class DriveApiTest {
    private val fs = FileSystem.SYSTEM
    private val content = ByteArray(300_000) { (it % 251).toByte() }

    private fun api(handler: MockRequestHandler) = DriveApi(DriveHttp { HttpClient(MockEngine(handler)) { driveTransport() } })

    private suspend fun DriveApi.uploadPhoto(): DriveItem {
        val path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / newLocalId("drive-upload")
        fs.write(path) { write(content) }
        val digest = content.toByteString()
        try {
            val file = DriveUpload(fs, path, "image/jpeg", content.size.toLong(), digest.sha256().hex(), digest.md5().hex())
            return upload("secret", "id_1", "01 Sala.jpg", "folder_1", file)
        } finally {
            fs.delete(path)
        }
    }

    @Test fun theFileGoesInOnePieceToTheAddressGoogleGave() = runTest {
        var requests = 0
        val made = api { request ->
            requests++
            if (request.method == HttpMethod.Post) {
                assertEquals("Bearer secret", request.headers[HttpHeaders.Authorization])
                assertEquals("image/jpeg", request.headers["X-Upload-Content-Type"])
                assertEquals("300000", request.headers["X-Upload-Content-Length"])
                assertEquals("application/json; charset=UTF-8", request.body.contentType.toString())
                val asked = """{"id":"id_1","name":"01 Sala.jpg","mimeType":"image/jpeg","parents":["folder_1"]}"""
                assertEquals(asked, request.body.toByteArray().decodeToString())
                respond("", headers = headersOf(HttpHeaders.Location, ADDRESS))
            } else {
                assertEquals(HttpMethod.Put, request.method)
                assertEquals(ADDRESS, request.url.toString())
                assertNull(request.headers[HttpHeaders.Authorization], "the address is the permission")
                assertIs<OutgoingContent.WriteChannelContent>(request.body)
                assertEquals(300_000, request.body.contentLength)
                assertContentEquals(content, request.body.toByteArray())
                respond("""{"id":"id_1","size":"300000","kind":"drive#file"}""")
            }
        }.uploadPhoto()
        assertEquals(300_000, made.size)
        assertEquals(2, requests)
    }

    @Test fun noFileLeavesForAnotherAddress() = runTest {
        val elsewhere = listOf(
            null, "", "/upload?upload_id=1", "http://www.googleapis.com/upload", "https://example.test/upload",
            "https://googleapis.com.example.test/upload", "https://notgoogleapis.com/upload", "https://www.googleapis.com:8443/upload",
            "https://user@www.googleapis.com/upload", "https://example.test/https://www.googleapis.com/upload",
        )
        for (address in elsewhere) {
            var requests = 0
            val api = api {
                requests++
                respond("", headers = if (address == null) headersOf() else headersOf(HttpHeaders.Location, address))
            }
            assertEquals(DriveFault.REFUSED, assertFailsWith<DriveException> { api.uploadPhoto() }.fault, "$address")
            assertEquals(1, requests, "$address")
        }
    }

    @Test fun redirectsAreNotFollowed() = runTest {
        var requests = 0
        val api = api { requests++; respond("", HttpStatusCode.Found, headersOf(HttpHeaders.Location, "https://example.test/")) }
        assertEquals(DriveFault.REFUSED, assertFailsWith<DriveException> { api.read("secret", "id_1") }.fault)
        assertEquals(1, requests)
    }

    @Test fun anAnswerThatMakesNoSenseIsNotSuccess() = runTest {
        for (answer in listOf("", "<html>", "{}", """{"id":"id_1","name":"${"x".repeat(300_000)}"}""")) {
            assertEquals(DriveFault.PASSING, assertFailsWith<DriveException> { api { respond(answer) }.read("secret", "id_1") }.fault)
        }
        for (ids in listOf("[]", """["../about"]""")) {
            assertEquals(DriveFault.REFUSED, assertFailsWith<DriveException> { api { respond("""{"ids":$ids}""") }.newIds("secret") }.fault)
        }
    }

    @Test fun theReasonDecidesBeforeTheNumber() {
        fun fault(status: Int, reason: String) = driveFault(status, """{"error":{"code":$status,"errors":[{"reason":"$reason"}]}}""")
        assertEquals(DriveFault.STORAGE_FULL, fault(403, "storageQuotaExceeded"))
        assertEquals(DriveFault.RATE_LIMIT, fault(403, "rateLimitExceeded"))
        assertEquals(DriveFault.DOMAIN_POLICY, fault(403, "domainPolicy"))
        assertEquals(DriveFault.NOT_FOUND, fault(403, "appNotAuthorizedToFile"))
        assertEquals(DriveFault.ID_IN_USE, fault(409, "fileIdInUse"))
        assertEquals(DriveFault.REFUSED, fault(403, "somethingNew"))
        assertEquals(DriveFault.PASSING, fault(503, "somethingNew"))
        val scope = """{"error":{"status":"PERMISSION_DENIED","details":[{"@type":"x","reason":"ACCESS_TOKEN_SCOPE_INSUFFICIENT"}]}}"""
        assertEquals(DriveFault.MISSING_SCOPE, driveFault(403, scope))
        val numbers = mapOf(401 to DriveFault.UNAUTHORIZED, 404 to DriveFault.NOT_FOUND, 409 to DriveFault.ID_IN_USE,
            410 to DriveFault.PASSING, 429 to DriveFault.RATE_LIMIT, 500 to DriveFault.PASSING, 403 to DriveFault.REFUSED)
        for ((status, fault) in numbers) for (body in listOf("", "<html>", """{"error":"text"}""")) {
            assertEquals(fault, driveFault(status, body))
        }
    }
}
