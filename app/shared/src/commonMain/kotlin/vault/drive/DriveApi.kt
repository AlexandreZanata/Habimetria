package vault.drive

import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.header
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.URLBuilder
import io.ktor.http.URLProtocol
import io.ktor.http.Url
import io.ktor.http.appendPathSegments
import io.ktor.http.content.TextContent
import io.ktor.http.takeFrom
import io.ktor.http.withCharset
import io.ktor.utils.io.charsets.Charsets
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val GOOGLE = "https://www.googleapis.com"
private const val FOLDER_MIME = "application/vnd.google-apps.folder"
private const val IDS_PER_REQUEST = 50

// 16 bytes per millisecond: slower than a poor mobile connection.
private const val SLOWEST_BYTES_PER_MS = 16

private val FILE_ID = Regex("[A-Za-z0-9_-]{1,128}")

// The six requests the export needs. Every one is a call to Google on
// behalf of the user, who owns whatever it creates.
// https://developers.google.com/workspace/drive/api/reference/rest/v3
internal class DriveApi(private val http: DriveHttp) {
    private val json = Json { ignoreUnknownKeys = true }

    // A missing e-mail is fine. No upload may rely on an unknown identity.
    suspend fun account(token: String): DriveUser {
        val about = ask<AboutAnswer>(token, HttpMethod.Get, "drive/v3/about", "fields" to "user(permissionId,emailAddress)")
        val id = about.user?.permissionId?.takeIf { it.isNotBlank() } ?: throw DriveException(DriveFault.OTHER_ACCOUNT)
        return DriveUser(id, about.user.emailAddress?.takeIf { it.isNotBlank() })
    }

    suspend fun newIds(token: String): List<String> {
        val ids = ask<IdsAnswer>(token, HttpMethod.Get, "drive/v3/files/generateIds", "count" to "$IDS_PER_REQUEST").ids
        if (ids.isEmpty() || !ids.all(FILE_ID::matches)) throw DriveException(DriveFault.REFUSED)
        return ids
    }

    // Without a parent it goes to the top of the user's Drive.
    suspend fun createFolder(token: String, id: String, name: String, parentId: String?): DriveItem =
        ask(token, HttpMethod.Post, "drive/v3/files", "fields" to ITEM_FIELDS) {
            setBody(jsonBody(NewItem(id, name, FOLDER_MIME, parentId?.let(::listOf))))
        }

    suspend fun read(token: String, id: String): DriveItem =
        ask(token, HttpMethod.Get, "drive/v3/files/$id", "fields" to ITEM_FIELDS)

    // Google first gives an address for this one file, then receives it in a
    // single request. The address already carries the permission: the token
    // stays out of it, and the address is used once and never stored.
    suspend fun upload(token: String, id: String, name: String, parentId: String, file: DriveUpload): DriveItem {
        val address = http.send(fill = {
            request(token, HttpMethod.Post, "upload/drive/v3/files", "uploadType" to "resumable", "fields" to ITEM_FIELDS)
            header("X-Upload-Content-Type", file.mime)
            header("X-Upload-Content-Length", file.size)
            setBody(jsonBody(NewItem(id, name, file.mime, listOf(parentId))))
        }) { uploadAddress(it.headers[HttpHeaders.Location]) }
        return try {
            http.send(extraMs = file.size / SLOWEST_BYTES_PER_MS, fill = {
                method = HttpMethod.Put
                url.takeFrom(address)
                setBody(DriveUploadBody(file))
            }) { json.decodeFromString(it.text()) }
        } catch (e: DriveException) {
            // Here it is the address that ended, not a file that is missing.
            throw if (e.fault == DriveFault.NOT_FOUND) DriveException(DriveFault.PASSING) else e
        }
    }

    private suspend inline fun <reified T> ask(
        token: String,
        method: HttpMethod,
        path: String,
        vararg query: Pair<String, String>,
        noinline fill: HttpRequestBuilder.() -> Unit = {},
    ): T = http.send(fill = { request(token, method, path, *query); fill() }) { json.decodeFromString<T>(it.text()) }

    private fun HttpRequestBuilder.request(token: String, method: HttpMethod, path: String, vararg query: Pair<String, String>) {
        this.method = method
        url.takeFrom(GOOGLE).appendPathSegments(path.split('/'))
        query.forEach { (name, value) -> url.parameters.append(name, value) }
        bearerAuth(token)
    }

    private fun jsonBody(item: NewItem) =
        TextContent(json.encodeToString(NewItem.serializer(), item), ContentType.Application.Json.withCharset(Charsets.UTF_8))

    @Serializable private class NewItem(val id: String, val name: String, val mimeType: String, val parents: List<String>? = null)
    @Serializable private class AboutAnswer(val user: AboutUser? = null)
    @Serializable private class AboutUser(val permissionId: String? = null, val emailAddress: String? = null)
    @Serializable private class IdsAnswer(val ids: List<String> = emptyList())
}

// The photo or PDF goes wherever this says, so it must be Google itself.
internal fun uploadAddress(raw: String?): Url {
    val address = try { raw?.let { URLBuilder(it).build() } } catch (_: Exception) { null }
    val google = address != null && address.protocol == URLProtocol.HTTPS && address.port == URLProtocol.HTTPS.defaultPort &&
        address.user.isNullOrEmpty() && address.password.isNullOrEmpty() && address.host.lowercase().endsWith(".googleapis.com")
    if (address == null || !google) throw DriveException(DriveFault.REFUSED)
    return address
}
