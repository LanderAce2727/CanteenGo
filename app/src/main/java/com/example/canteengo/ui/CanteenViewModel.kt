package com.example.canteengo.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.canteengo.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.UUID

class CanteenViewModel : ViewModel() {
    var cart by mutableStateOf<List<CartItem>>(emptyList())
        private set
    var orders by mutableStateOf<List<Order>>(emptyList())
        private set
    var foods by mutableStateOf(DemoMenu.foods)
        private set
    var isOnline by mutableStateOf(false)
        private set
    var role by mutableStateOf("student")
        private set
    var username by mutableStateOf("")
        private set
    var authError by mutableStateOf<String?>(null)
        private set
    var stalls by mutableStateOf<List<Stall>>(emptyList())
        private set
    var stallMenu by mutableStateOf<List<FoodItem>>(emptyList())
        private set
    var sellerOrders by mutableStateOf<List<Order>>(emptyList())
        private set
    var tabuanEnabled by mutableStateOf(false)
        private set
    val myStall: Stall? get() = stalls.firstOrNull { it.isOwner }
    var displayName by mutableStateOf("")
        private set
    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set
    var report by mutableStateOf("")
        private set
    var integrationOutput by mutableStateOf("")
        private set
    var securePickupEnabled by mutableStateOf(false)
        private set
    var pickupPin by mutableStateOf<PickupPin?>(null)
        private set
    private var api: CanteenApi? = null
    private var session: ServerSession? = null
    private var nextOrderNumber = 1
    private var pendingSignature = ""
    private var pendingRequestId = ""
    val totalCentavos: Int get() = cart.sumOf { it.totalCentavos }
    val itemCount: Int get() = cart.sumOf { it.quantity }

    fun clearMessage() { message = null }
    fun clearAuthError() { authError = null }
    fun showAuthError(text: String) { authError = text; message = text }

    private fun clearServerSession() {
        report = ""
        pickupPin = null
        integrationOutput = ""
        securePickupEnabled = false
        session = null
        api = null
        isOnline = false
        role = "student"
        username = ""
        displayName = ""
        stalls = emptyList()
        stallMenu = emptyList()
        sellerOrders = emptyList()
        tabuanEnabled = false
        activeStallId = null
        authError = null
        cart = emptyList()
        orders = emptyList()
        foods = DemoMenu.foods
        pendingSignature = ""
        pendingRequestId = ""
    }

    private fun request(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                val sessionExpired = error is ApiException && error.status == 401 && session != null
                if (sessionExpired) clearServerSession()
                message = when {
                    sessionExpired -> "Your session has expired. Please sign in again."
                    error is ApiException -> error.message
                    error is IllegalArgumentException -> error.message
                    error is IOException -> "Cannot reach the server. Check its address and your connection, then retry."
                    else -> "Could not read the server response. Please try again."
                }
                if (session == null) authError = message
            } finally {
                busy = false
            }
        }
    }

    private suspend fun completeSignIn(
        client: CanteenApi,
        signedIn: ServerSession,
        portal: LoginPortal?,
        onConnected: () -> Unit
    ) {
        try {
            if (portal != null && !portal.acceptsRole(signedIn.role)) {
                val appropriatePortal = if (signedIn.role == "student") "Customer Login" else "Admin Login"
                throw ApiException(403, "Use $appropriatePortal for this account.")
            }
            val capabilities = client.capabilities()
            val menu = client.menu(signedIn.token)
            val savedOrders = client.orders(signedIn.token)
            val savedStalls = if (capabilities.tabuan) client.stalls(signedIn.token) else emptyList()
            api = client
            pickupPin = null
            integrationOutput = ""
            securePickupEnabled = capabilities.securePickup
            tabuanEnabled = capabilities.tabuan
            stalls = savedStalls
            authError = null
            session = signedIn
            isOnline = true
            role = signedIn.role
            username = signedIn.username
            displayName = signedIn.displayName
            foods = menu
            orders = savedOrders
            cart = emptyList()
            pendingSignature = ""
            onConnected()
        } catch (error: Exception) {
            try { client.logout(signedIn.token) } catch (_: IOException) { /* session expires server-side */ }
            throw error
        }
    }

    fun connect(address: String, name: String, password: String, register: Boolean, portal: LoginPortal? = null, onConnected: () -> Unit) {
        clearAuthError()
        request {
            val client = CanteenApi(address)
            if (register && portal == LoginPortal.ADMIN) {
                throw IllegalArgumentException("Create customer accounts from Customer Login.")
            }
            if (register) client.register(name.trim(), password)
            val signedIn = client.login(name.trim(), password)
            completeSignIn(client, signedIn, portal, onConnected)
        }
    }

    fun connectWithGoogle(idToken: String, portal: LoginPortal, onConnected: () -> Unit) {
        if (portal != LoginPortal.CUSTOMER) { showAuthError("Use your username and password for Admin Login."); return }
        clearAuthError()
        request {
            val client = CanteenApi(ServerConfig.BASE_URL)
            completeSignIn(client, client.googleLogin(idToken, portal), portal, onConnected)

        }
    }

    fun disconnect(onDone: () -> Unit) {
        request {
            var revoked = true
            val client = api
            val signedIn = session
            try {
                if (client != null && signedIn != null) client.logout(signedIn.token)
            } catch (_: IOException) {
                revoked = false
            }
            clearServerSession()
            onDone()
            if (!revoked) message = "Signed out on this phone. The server session could not be revoked and will expire automatically."
        }
    }

    fun refresh() {
        val client = api ?: return
        val token = session?.token ?: return
        request {
            val menu = client.menu(token)
            val savedOrders = client.orders(token)
            foods = menu
            orders = savedOrders
            if (savedOrders.none { it.number == pickupPin?.number && it.status == OrderStatus.READY }) pickupPin = null
            if (tabuanEnabled) {
                stalls = client.stalls(token)
                myStall?.let { sellerOrders = client.stallOrders(token, it.id) }
                activeStallId?.let { stallMenu = client.stallMenu(token, it) }
            }
        }
    }

    fun loadReport(format: String) {
        val client = api ?: return
        val token = session?.token ?: return
        if (format !in listOf("json", "csv", "xml")) return
        request { report = client.report(token, format) }
    }

    fun loadIntegration(view: String) {
        val client = api ?: return
        val token = session?.token ?: return
        request { integrationOutput = client.integrationRecords(token, view) }
    }

    fun loadDailyReport(day: String, format: String) {
        val client = api ?: return
        val token = session?.token ?: return
        request { integrationOutput = client.dailyReport(token, day, format) }
    }

    fun updateStock(foodId: String, stock: Int) {
        val client = api ?: return
        val token = session?.token ?: return
        if (!foodId.matches(Regex("[a-z0-9_-]{1,40}")) || stock !in 0..10000) {
            message = "Enter a valid food ID and stock quantity (0–10000)."
            return
        }
        request {
            client.updateStock(token, foodId, stock)
            foods = client.menu(token)
            message = "Stock updated."
        }
    }

    fun add(foodId: String) {
        if (busy) return
        val food = (foods + stallMenu).find { it.id == foodId } ?: return
        if (food.stock == 0) { message = "This item is sold out."; return }
        if (cart.isNotEmpty() && cart.first().food.stallId != food.stallId) {
            message = "Checkout or clear your current cart before ordering from another stall."
            return
        }
        if (cart.none { it.food.id == foodId }) cart = cart + CartItem(food, 1)
        else changeQuantity(foodId, 1)
    }

    fun changeQuantity(foodId: String, delta: Int) {
        if (busy) return
        cart = cart.map { item ->
            if (item.food.id == foodId) item.copy(quantity = (item.quantity + delta).coerceIn(0, 99)) else item
        }.filter { it.quantity > 0 }
    }

    fun remove(foodId: String) {
        if (!busy) cart = cart.filterNot { it.food.id == foodId }
    }

    /** Local preview/demo flow only. Real orders go through submitOrder. */
    fun placeOrder(customer: String): String? {
        if (isOnline || cart.isEmpty() || customer.isBlank()) return null
        val number = "DEMO-%04d".format(nextOrderNumber++)
        orders = listOf(Order(number, customer.trim(), cart.toList())) + orders
        cart = emptyList()
        return number
    }

    fun submitOrder(customer: String, onPlaced: (String) -> Unit) {
        if (!isOnline) {
            placeOrder(customer)?.let(onPlaced)
            return
        }
        if (cart.isEmpty() || customer.isBlank()) return
        val client = api ?: return
        val token = session?.token ?: return
        val snapshot = cart.toList()
        // A retry after a timeout reuses the same key: one checkout cannot create two orders.
        val signature = customer.trim() + snapshot.joinToString { "${it.food.id}:${it.quantity}" }
        if (signature != pendingSignature) {
            pendingSignature = signature
            pendingRequestId = UUID.randomUUID().toString()
        }
        request {
            val saved = client.place(token, customer.trim(), snapshot, pendingRequestId)
            orders = listOf(saved) + orders.filterNot { it.number == saved.number }
            cart = emptyList()
            pendingSignature = ""
            onPlaced(saved.number)
        }
    }

    private var activeStallId: String? = null

    fun openStall(id: String, onLoaded: () -> Unit) {
        val client = api ?: return
        val token = session?.token ?: return
        if (!tabuanEnabled) { message = "Tabuan is not currently available."; return }
        request {
            val menu = client.stallMenu(token, id)
            activeStallId = id
            stallMenu = menu
            onLoaded()
        }
    }

    fun openSeller(onLoaded: () -> Unit) {
        val seller = myStall ?: return
        val client = api ?: return
        val token = session?.token ?: return
        request {
            activeStallId = seller.id
            stallMenu = client.stallMenu(token, seller.id)
            sellerOrders = client.stallOrders(token, seller.id)
            onLoaded()
        }
    }

    fun registerStall(name: String, description: String, logo: String, menu: List<StallMenuDraft>, onDone: () -> Unit) {
        val client = api ?: return
        val token = session?.token ?: return
        request {
            val created = try {
                client.registerStall(token, name, description, logo, menu)
            } catch (error: ApiException) {
                if (error.status != 409) throw error
                client.stalls(token).firstOrNull { it.isOwner } ?: throw error
            }
            stalls = client.stalls(token)
            activeStallId = created.id
            stallMenu = client.stallMenu(token, created.id)
            sellerOrders = client.stallOrders(token, created.id)
            onDone()
        }
    }

    fun saveStallProfile(name: String, description: String, logo: String, active: Boolean) {
        val client = api ?: return
        val token = session?.token ?: return
        val seller = myStall ?: return
        request {
            val saved = client.saveStall(token, seller.id, name, description, logo, active)
            stalls = stalls.map { if (it.id == saved.id) saved else it }
            message = "Stall profile saved."
        }
    }

    fun saveStallMenu(foodId: String?, item: StallMenuDraft, onDone: () -> Unit) {
        val client = api ?: return
        val token = session?.token ?: return
        val seller = myStall ?: return
        request {
            client.saveStallFood(token, seller.id, foodId, item)
            activeStallId = seller.id
            stallMenu = client.stallMenu(token, seller.id)
            message = "Menu saved."
            onDone()
        }
    }

    fun requestPickupPin(number: String) {
        val client = api ?: return
        val token = session?.token ?: return
        if (!securePickupEnabled) return
        request { pickupPin = client.pickupPin(token, number) }
    }

    fun collectOrder(number: String, pin: String, cashConfirmed: Boolean) {
        val client = api ?: return
        val token = session?.token ?: return
        if (!securePickupEnabled) return
        request {
            val updated = client.collect(token, number, pin, cashConfirmed)
            orders = orders.map { if (it.number == number) updated else it }
            sellerOrders = sellerOrders.map { if (it.number == number) updated else it }
        }
    }

    fun advanceOrder(number: String) {
        if (!isOnline) {
            orders = orders.map { order ->
                if (order.number == number) order.copy(status = order.status.next() ?: order.status) else order
            }
            return
        }
        val client = api ?: return
        val token = session?.token ?: return
        val next = (orders + sellerOrders).find { it.number == number }?.status?.next() ?: return
        if (securePickupEnabled && next == OrderStatus.COMPLETED) {
            message = "Enter the customer pickup PIN and confirm cash payment."
            return
        }
        request {
            val updated = client.advance(token, number, next)
            orders = orders.map { if (it.number == number) updated else it }
            sellerOrders = sellerOrders.map { if (it.number == number) updated else it }
        }
    }
}
