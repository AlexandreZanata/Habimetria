package vault.drive

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import io.ktor.utils.io.readRemaining
import io.ktor.utils.io.writer
import kotlinx.coroutines.coroutineScope
import kotlinx.io.readByteArray
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okio.ByteString.Companion.toByteString
import okio.IOException

internal enum class CallKind { ABOUT, IDS, FOLDER, READ, START, BYTES }

// `name` is what is created, or the ID that is read.
internal data class FakeCall(val kind: CallKind, val name: String = "")

internal class FakeRefusal(val status: Int, val reason: String)

internal class FakeItem(val id: String, var name: String, val mime: String, var parent: String?, val bytes: ByteArray?) {
    var trashed = false
}

// Keeps what it receives and answers like Google Drive: IDs work once, a
// folder in the trash takes its contents along, and only a valid token opens
// anything. Tests refuse, delay or lose answers through the three hooks.
internal class FakeDrive {
    val items = linkedMapOf<String, FakeItem>()
    val calls = mutableListOf<FakeCall>()
    var account: String? = "ana@example.test"
    var permissionId: String? = "user-1"
    var acceptsToken: (String) -> Boolean = { true }
    var onCall: suspend (FakeCall) -> FakeRefusal? = { null }
    // The request worked, but the phone never learns it.
    var losesAnswer: (FakeCall) -> Boolean = { false }
    var describe: (JsonObject) -> JsonObject = { it }
    var uploadHost = "https://www.googleapis.com"
    private val issued = mutableSetOf<String>()
    private val sessions = mutableMapOf<String, JsonObject>()

    val engine = MockEngine { request ->
        val call = request.describe()
        calls += call
        val refusal = onCall(call)
        val token = request.headers[HttpHeaders.Authorization]?.removePrefix("Bearer ")
        val answer = when {
            refusal != null -> refuse(refusal)
            call.kind != CallKind.BYTES && (token == null || !acceptsToken(token)) -> refuse(FakeRefusal(401, "authError"))
            else -> answer(call, request)
        }
        if (losesAnswer(call)) throw IOException("connection lost")
        answer
    }

    fun sent(): List<String> = calls.filter { it.kind == CallKind.BYTES }.map { it.name }

    fun named(name: String): FakeItem = items.values.single { it.name == name }

    // Every path from the top, folders with a slash at the end.
    fun tree(): List<String> = items.values.filterNot(::inTrash).map(::path).sorted()

    private fun path(item: FakeItem): String =
        (item.parent?.let { path(items.getValue(it)) }.orEmpty()) + item.name + if (item.bytes == null) "/" else ""

    private fun inTrash(item: FakeItem): Boolean = item.trashed || item.parent?.let { inTrash(items.getValue(it)) } == true

    fun deleteForever(item: FakeItem) {
        items.values.filter { it.parent == item.id }.forEach(::deleteForever)
        items -= item.id
    }

    private suspend fun HttpRequestData.describe(): FakeCall {
        val path = url.encodedPath
        return when {
            path == "/drive/v3/about" -> FakeCall(CallKind.ABOUT)
            path == "/drive/v3/files/generateIds" -> FakeCall(CallKind.IDS)
            path == "/drive/v3/files" -> FakeCall(CallKind.FOLDER, json().text("name"))
            path.startsWith("/drive/v3/files/") -> FakeCall(CallKind.READ, path.substringAfterLast('/'))
            method == HttpMethod.Post -> FakeCall(CallKind.START, json().text("name"))
            else -> FakeCall(CallKind.BYTES, sessions.getValue(url.parameters["upload_id"]!!).text("name"))
        }
    }

    private suspend fun MockRequestHandleScope.answer(call: FakeCall, request: HttpRequestData): HttpResponseData = when (call.kind) {
        CallKind.ABOUT -> ok(buildJsonObject {
            put("user", buildJsonObject {
                val fields = request.url.parameters["fields"].orEmpty()
                if ("emailAddress" in fields) account?.let { put("emailAddress", it) }
                if ("permissionId" in fields) permissionId?.let { put("permissionId", it) }
            })
        }.toString())
        CallKind.IDS -> ok(List(request.url.parameters["count"]!!.toInt()) { "id_${issued.size}".also(issued::add) }
            .joinToString(",", """{"ids":[""", "]}") { "\"$it\"" })
        CallKind.READ -> items[call.name]?.let { ok(resource(it)) } ?: refuse(FakeRefusal(404, "notFound"))
        CallKind.FOLDER -> create(request.json(), null)
        CallKind.START -> request.json().let { asked ->
            refusalFor(asked)?.let { return refuse(it) }
            val session = "session_${sessions.size}"
            sessions[session] = asked
            respond("", HttpStatusCode.OK, headersOf(HttpHeaders.Location, "$uploadHost/upload/drive/v3/files?upload_id=$session"))
        }
        CallKind.BYTES -> create(sessions.getValue(request.url.parameters["upload_id"]!!), request.body.received())
    }

    private fun MockRequestHandleScope.create(asked: JsonObject, bytes: ByteArray?): HttpResponseData {
        refusalFor(asked)?.let { return refuse(it) }
        val item = FakeItem(asked.text("id"), asked.text("name"), asked.text("mimeType"), asked.parent(), bytes)
        items[item.id] = item
        return ok(resource(item))
    }

    private fun refusalFor(asked: JsonObject): FakeRefusal? = when {
        asked.text("id") !in issued -> FakeRefusal(400, "invalid")
        asked.text("id") in items -> FakeRefusal(409, "fileIdInUse")
        asked.parent()?.let { it !in items } == true -> FakeRefusal(404, "notFound")
        else -> null
    }

    private fun resource(item: FakeItem): String = describe(buildJsonObject {
        put("id", item.id)
        put("name", item.name)
        put("trashed", inTrash(item))
        put("webViewLink", "https://drive.google.com/${item.id}")
        item.bytes?.toByteString()?.let {
            put("size", it.size.toString())
            put("md5Checksum", it.md5().hex())
            put("sha256Checksum", it.sha256().hex())
        }
    }).toString()

    private fun MockRequestHandleScope.ok(body: String) = respond(body, HttpStatusCode.OK)

    private fun MockRequestHandleScope.refuse(refusal: FakeRefusal) = respond(
        """{"error":{"code":${refusal.status},"errors":[{"domain":"global","reason":"${refusal.reason}"}]}}""",
        HttpStatusCode.fromValue(refusal.status),
    )
}

// Like a real engine: a file that cannot be read breaks the request.
private suspend fun OutgoingContent.received(): ByteArray = if (this !is OutgoingContent.WriteChannelContent) toByteArray()
else coroutineScope { writer { writeTo(channel) }.channel.readRemaining().readByteArray() }

private suspend fun HttpRequestData.json(): JsonObject =
    Json.parseToJsonElement(body.toByteArray().decodeToString()).jsonObject

private fun JsonObject.text(name: String): String = getValue(name).jsonPrimitive.content

private fun JsonObject.parent(): String? = get("parents")?.jsonArray?.single()?.jsonPrimitive?.content
