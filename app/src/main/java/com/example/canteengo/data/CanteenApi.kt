package com.example.canteengo.data

import com.example.canteengo.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

class ApiException(val status: Int, message: String) : IOException(message)

data class ServerSession(val token: String, val username: String, val role: String, val displayName: String = "")

/** Runs requests off the UI thread. Tokens stay in memory and are never logged. */
class CanteenApi(address: String) {
    private val base: String

    init {
        val uri = try { URI(address.trim()) } catch (_: Exception) {
            throw IllegalArgumentException("Enter a valid server address")
        }
        require(uri.scheme == "https" || (BuildConfig.DEBUG && uri.scheme == "http")) {
            "Use an HTTPS server address"
        }
        require(!uri.host.isNullOrBlank() && uri.userInfo == null && uri.query == null &&
            uri.fragment == null && (uri.path.isNullOrEmpty() || uri.path == "/")) {
            "Use only the server address and port, for example http://10.0.2.2:8000"
        }
        base = uri.toString().trimEnd('/')
    }

    private suspend fun request(method: String, path: String, token: String? = null, body: JSONObject? = null): String =
        withContext(Dispatchers.IO) {
            val connection = URL(base + path).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = method
                connection.connectTimeout = 8000
                // Render Free may need roughly one minute to wake after inactivity.
                connection.readTimeout = 70000
                connection.instanceFollowRedirects = false
                connection.setRequestProperty("Accept", "application/json")
                token?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
                if (body != null) {
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val result = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                if (code !in 200..299) {
                    val detail = runCatching { JSONObject(result).opt("detail") }.getOrNull()
                    // Display backend validation messages without copying input values
                    // (which may include passwords) from the validation response.
                    val validation = if (detail is JSONArray) {
                        List(detail.length()) { index ->
                            detail.optJSONObject(index)?.optString("msg").orEmpty()
                        }.filter { it.isNotBlank() }.distinct().joinToString("\n")
                    } else ""
                    val message = when {
                        detail is String -> detail
                        validation.isNotBlank() -> validation
                        code == 422 -> "Check your details and try again."
                        code == 503 -> "The server is temporarily unavailable."
                        else -> "Server request failed ($code)"
                    }
                    throw ApiException(code, message)
                }
                result
            } finally {
                connection.disconnect()
            }
        }

    suspend fun register(username: String, password: String) {
        request("POST", "/api/auth/register", body = JSONObject().put("username", username).put("password", password))
    }

    suspend fun login(username: String, password: String): ServerSession {
        val json = JSONObject(request("POST", "/api/auth/login",
            body = JSONObject().put("username", username).put("password", password)))
        return ServerSession(json.getString("access_token"), json.getString("username"), json.getString("role"))
    }

    suspend fun capabilities(): ServerCapabilities {
        val health = JSONObject(request("GET", "/api/health"))
        return ServerCapabilities(health.optBoolean("secure_pickup", false), health.optBoolean("tabuan", false), health.optBoolean("accounts", false))
    }

    suspend fun securePickupEnabled(): Boolean =
        JSONObject(request("GET", "/api/health")).optBoolean("secure_pickup", false)

    suspend fun pickupPin(token: String, number: String): PickupPin {
        val json = JSONObject(request("POST", "/api/orders/$number/pickup-pin", token))
        return PickupPin(json.getString("number"), json.getString("pin"), json.getLong("expires_at"))
    }

    suspend fun collect(token: String, number: String, pin: String, cashConfirmed: Boolean): Order =
        order(JSONObject(request("POST", "/api/orders/$number/collect", token,
            JSONObject().put("pin", pin).put("cash_confirmed", cashConfirmed))))

    suspend fun googleLogin(idToken: String, portal: LoginPortal): ServerSession {
        val json = JSONObject(request("POST", "/api/auth/google",
            body = JSONObject().put("id_token", idToken)
                .put("portal", if (portal == LoginPortal.ADMIN) "admin" else "customer")))
        return ServerSession(json.getString("access_token"), json.getString("username"),
            json.getString("role"), json.optString("display_name", ""))
    }


    suspend fun logout(token: String) { request("POST", "/api/auth/logout", token) }

    suspend fun menu(token: String): List<FoodItem> {
        val array = JSONArray(request("GET", "/api/menu", token))
        return List(array.length()) { food(array.getJSONObject(it)) }
    }

    suspend fun orders(token: String): List<Order> {
        val array = JSONArray(request("GET", "/api/orders", token))
        return List(array.length()) { order(array.getJSONObject(it)) }
    }

    suspend fun place(token: String, customer: String, items: List<CartItem>, requestId: String): Order {
        val lines = JSONArray()
        items.forEach { lines.put(JSONObject().put("food_id", it.food.id).put("quantity", it.quantity)) }
        val body = JSONObject().put("customer", customer).put("items", lines).put("request_id", requestId)
        return order(JSONObject(request("POST", "/api/orders", token, body)))
    }

    suspend fun advance(token: String, number: String, next: OrderStatus): Order =
        order(JSONObject(request("PATCH", "/api/orders/$number/status", token,
            JSONObject().put("status", next.name))))

    suspend fun report(token: String, format: String): String =
        request("GET", "/api/reports/orders?format=$format", token)

    suspend fun integrationRecords(token: String, view: String): String {
        val path = when (view) {
            "history" -> "/api/imports"
            "exceptions" -> "/api/import-events"
            "catalog" -> "/api/catalog/external"
            "jobs" -> "/api/automation"
            else -> throw IllegalArgumentException("Choose an integration view")
        }
        return JSONArray(request("GET", path, token)).toString(2)
    }

    suspend fun dailyReport(token: String, day: String, format: String): String {
        require(day.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")) && format in listOf("json", "csv", "xml"))
        return request("GET", "/api/reports/daily?day=$day&format=$format", token)
    }

    suspend fun stalls(token: String): List<Stall> {
        val array = JSONArray(request("GET", "/api/stalls", token))
        return List(array.length()) { stall(array.getJSONObject(it)) }
    }

    suspend fun stallMenu(token: String, id: String): List<FoodItem> {
        val array = JSONArray(request("GET", "/api/stalls/$id/menu", token))
        return List(array.length()) { food(array.getJSONObject(it)) }
    }

    suspend fun stallOrders(token: String, id: String): List<Order> {
        val array = JSONArray(request("GET", "/api/stalls/$id/orders", token))
        return List(array.length()) { order(array.getJSONObject(it)) }
    }

    private fun menuBody(item: StallMenuDraft) = JSONObject()
        .put("name", item.name).put("description", item.description).put("category", item.category)
        .put("price_centavos", item.priceCentavos).put("stock", item.stock).put("image_base64", item.imageBase64)

    suspend fun registerStall(token: String, name: String, description: String, logo: String, menu: List<StallMenuDraft>): Stall {
        val items = JSONArray()
        menu.forEach { items.put(menuBody(it)) }
        return stall(JSONObject(request("POST", "/api/stalls", token, JSONObject()
            .put("name", name).put("description", description).put("logo_base64", logo).put("menu", items))))
    }

    suspend fun saveStall(token: String, id: String, name: String, description: String, logo: String, active: Boolean): Stall =
        stall(JSONObject(request("PATCH", "/api/stalls/$id", token, JSONObject()
            .put("name", name).put("description", description).put("logo_base64", logo).put("active", active))))

    suspend fun saveStallFood(token: String, stallId: String, foodId: String?, item: StallMenuDraft): FoodItem =
        food(JSONObject(request(if (foodId == null) "POST" else "PATCH",
            "/api/stalls/$stallId/menu" + (foodId?.let { "/$it" } ?: ""), token, menuBody(item))))

    private fun stall(json: JSONObject) = Stall(json.getString("id"), json.getString("name"),
        json.getString("description"), json.optString("logo_base64", ""),
        json.optBoolean("active", true), json.optBoolean("is_owner", false), json.optBoolean("can_manage", json.optBoolean("is_owner", false)))

    suspend fun updateStock(token: String, foodId: String, stock: Int) {
        request("PATCH", "/api/menu/$foodId/stock", token, JSONObject().put("stock", stock))
    }

    suspend fun profile(token: String): CustomerProfile = parseProfile(JSONObject(request("GET", "/api/profile", token)))

    suspend fun saveProfile(token: String, value: CustomerProfile): CustomerProfile =
        parseProfile(JSONObject(request("PATCH", "/api/profile", token, JSONObject()
            .put("display_name", value.displayName).put("student_id", value.studentId)
            .put("contact_email", value.contactEmail).put("phone", value.phone).put("photo_base64", value.photoBase64))))

    private fun parseProfile(json: JSONObject) = CustomerProfile(json.getString("username"),
        json.getString("display_name"), json.optString("student_id"), json.optString("contact_email"),
        json.optString("phone"), json.optString("google_email"), json.optString("photo_base64"))

    suspend fun notifications(token: String): List<OrderNotification> {
        val array = JSONArray(request("GET", "/api/notifications", token))
        return List(array.length()) {
            val json = array.getJSONObject(it)
            OrderNotification(json.getString("number"), json.getString("status"), json.getString("title"),
                json.getString("message"), if (json.isNull("created_at")) null else json.getLong("created_at"),
                json.getBoolean("unread"))
        }
    }

    suspend fun readNotification(token: String, value: OrderNotification) {
        request("POST", "/api/notifications/${value.number}/read", token, JSONObject().put("status", value.status))
    }

    suspend fun readAllNotifications(token: String) { request("POST", "/api/notifications/read-all", token) }

    suspend fun reportOrders(token: String): List<Order> {
        val array = JSONArray(request("GET", "/api/admin/report-orders", token))
        return List(array.length()) { order(array.getJSONObject(it)) }
    }

    suspend fun staffAccounts(token: String): List<StaffAccount> {
        val array = JSONArray(request("GET", "/api/admin/staff", token))
        return List(array.length()) {
            val json = array.getJSONObject(it)
            StaffAccount(json.getLong("id"), json.getString("username"), json.getString("name"),
                json.getString("job_title"), json.getString("email"), json.getString("phone"), json.getBoolean("active"))
        }
    }

    suspend fun saveStaff(token: String, id: Long?, value: StaffDraft) {
        val body = JSONObject().put("name", value.name).put("job_title", value.jobTitle)
            .put("email", value.email).put("phone", value.phone).put("active", value.active)
        if (id == null) body.put("username", value.username).put("password", value.password)
        request(if (id == null) "POST" else "PATCH", "/api/admin/staff" + (id?.let { "/$it" } ?: ""), token, body)
    }

    suspend fun removeStaff(token: String, id: Long) { request("DELETE", "/api/admin/staff/$id", token) }
    suspend fun archiveOrder(token: String, number: String) { request("DELETE", "/api/admin/orders/$number", token) }

    suspend fun stallMembers(token: String, id: String): List<StallMember> {
        val array = JSONArray(request("GET", "/api/stalls/$id/members", token))
        return List(array.length()) { val json = array.getJSONObject(it); StallMember(json.getLong("id"), json.getString("username")) }
    }

    suspend fun grantStallAccess(token: String, id: String, account: String) {
        request("POST", "/api/stalls/$id/members", token, JSONObject().put("account", account))
    }

    suspend fun revokeStallAccess(token: String, id: String, member: Long) {
        request("DELETE", "/api/stalls/$id/members/$member", token)
    }

    private fun food(json: JSONObject) = FoodItem(
        json.getString("id"), json.getString("name"), json.getString("description"),
        json.getString("category"), json.getInt("price_centavos"), json.getString("emoji"),
        stock = if (json.has("stock")) json.getInt("stock") else null,
        stallId = json.optString("stall_id").takeIf { it.isNotBlank() && it != "null" },
        stallName = json.optString("stall_name").takeIf { it.isNotBlank() && it != "null" },
        imageBase64 = json.optString("image_base64", "").let { if (it == "null") "" else it }
    )

    private fun order(json: JSONObject): Order {
        val lines = json.getJSONArray("items")
        return Order(json.getString("number"), json.getString("customer"),
            List(lines.length()) {
                val line = lines.getJSONObject(it)
                CartItem(food(line.getJSONObject("food")), line.getInt("quantity"))
            }, OrderStatus.valueOf(json.getString("status")),
            createdAt = if (json.has("created_at")) json.getLong("created_at") else null)
    }
}
