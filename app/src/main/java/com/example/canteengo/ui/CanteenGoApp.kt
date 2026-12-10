package com.example.canteengo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.canteengo.ui.navigation.AppDestination
import com.example.canteengo.data.ServerConfig
import com.example.canteengo.data.LoginPortal
import com.example.canteengo.ui.navigation.AppDestination.*
import com.example.canteengo.ui.screens.*
import kotlinx.coroutines.launch
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.canteengo.R
import com.example.canteengo.ui.components.CustomerNavigation
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CanteenGoApp(model: CanteenViewModel) {
    var route by rememberSaveable { mutableStateOf(WELCOME.name) }
    var connecting by rememberSaveable { mutableStateOf(false) }
    var googleConnecting by remember { mutableStateOf(false) }
    var loginPortalName by rememberSaveable { mutableStateOf(LoginPortal.CUSTOMER.name) }
    val loginPortal = LoginPortal.valueOf(loginPortalName)
    var hadServerSession by rememberSaveable { mutableStateOf(false) }
    var category by rememberSaveable { mutableStateOf("All") }
    var selectedOrder by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedStallId by rememberSaveable { mutableStateOf<String?>(null) }
    val destination = AppDestination.valueOf(route)
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    fun accountHome(): String = when (model.role) {
        "admin" -> ADMIN.name
        "staff" -> STAFF.name
        else -> HOME.name
    }

    fun signOut() {
        if (model.isOnline) model.disconnect {
            selectedOrder = null
            route = WELCOME.name
        } else route = WELCOME.name
    }
    fun openTabuan() {
        if (model.myStall != null || model.manageableStalls.isNotEmpty()) model.openSeller { route = SELLER.name }
        else { route = TABUAN.name; model.refresh() }
    }
    fun contactSupport() {
        val intent = android.content.Intent(android.content.Intent.ACTION_SENDTO,
            android.net.Uri.parse("mailto:fellroseanquillano090@gmail.com"))
        try { context.startActivity(intent) }
        catch (_: android.content.ActivityNotFoundException) {
            scope.launch { snackbar.showSnackbar("No email app is installed. Contact your canteen staff for help.") }
        }
    }
    LaunchedEffect(model.isOnline, lifecycleOwner) {
        if (model.isOnline) lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                model.pollUpdates()
                delay(15_000)
            }
        }
    }
    LaunchedEffect(destination, model.managedStall, model.busy) {
        if (destination == SELLER && model.managedStall == null && !model.busy) route = TABUAN.name
    }
    val back: () -> Unit = {
        if (!model.busy) {
            if (connecting) connecting = false
            else route = when (destination) {
                CHECKOUT -> CART.name
                MENU, CART, ORDERS, TABUAN -> HOME.name
                STALL_MENU, STALL_REGISTER -> TABUAN.name
                SELLER, PROFILE, NOTIFICATIONS -> HOME.name
                EDIT_PROFILE, HELP, ABOUT -> PROFILE.name
                STAFF -> if (model.isOnline) accountHome() else WELCOME.name
                else -> if (model.isOnline) accountHome() else WELCOME.name
            }
        }
    }
    // Back stays inside the authenticated flow; only sign-out/session expiry opens login.
    BackHandler(enabled = model.isOnline || connecting || destination != WELCOME || model.busy, onBack = back)
    // Do not restore a server screen with local demo data after process death.
    LaunchedEffect(model.isOnline) {
        if (hadServerSession && !model.isOnline) {
            route = WELCOME.name
            selectedOrder = null
        }
        hadServerSession = model.isOnline
    }
    LaunchedEffect(model.message) {
        model.message?.let {
            snackbar.showSnackbar(it, duration = SnackbarDuration.Long)
            model.clearMessage()
        }
    }
    val browse: () -> Unit = { category = "All"; route = MENU.name }
    val add: (String) -> Unit = { foodId ->
        val before = model.itemCount
        model.add(foodId)
        if (model.itemCount > before) scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar("Added to cart")
        }
    }
    Scaffold(
        topBar = {
            if (destination != WELCOME && !connecting) TopAppBar(
                title = {
                    Image(
                        painter = painterResource(id = R.drawable.canteengo_wordmark),
                        contentDescription = "CanteenGo",
                        modifier = Modifier.height(34.dp),
                        contentScale = ContentScale.Fit
                    )
                },

                actions = {
                    if (model.isOnline && model.role == "student") IconButton(
                        enabled = !model.busy, onClick = { route = NOTIFICATIONS.name; model.refresh() }) {
                        BadgedBox(badge = { if (model.unreadNotifications > 0) Badge { Text(model.unreadNotifications.coerceAtMost(99).toString()) } }) {
                            Icon(Icons.Outlined.Notifications, contentDescription = "Order notifications")
                        }
                    }
                    if (model.isOnline) TextButton(
                        onClick = model::refresh,
                        enabled = !model.busy
                    ) { Text("Refresh") }
                    TextButton(enabled = !model.busy, onClick = ::signOut) { Text(if (model.isOnline) "Sign out" else "Switch role") }
                }
            )
        },
        bottomBar = {
            if (model.isOnline && model.role == "student" && !connecting) {
                val selected = when (destination) {
                    MENU, STALL_MENU -> MENU
                    CART, CHECKOUT -> CART
                    ORDERS -> ORDERS
                    PROFILE, EDIT_PROFILE, NOTIFICATIONS, HELP, ABOUT -> PROFILE
                    else -> HOME
                }
                CustomerNavigation(selected) { target ->
                    if (!model.busy) {
                        if (target == MENU) category = "All"
                        if (target == ORDERS) selectedOrder = null
                        route = target.name
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.widthIn(max = 1100.dp).weight(1f).fillMaxWidth()) {
                if (connecting) ServerSignInScreen(model.busy || googleConnecting, onConnect = { name, password, register ->
                    model.connect(ServerConfig.BASE_URL, name, password, register, portal = loginPortal) {
                        selectedOrder = null
                        connecting = false
                        route = accountHome()
                    }
                }, onBack = { connecting = false }, portal = loginPortal, authError = model.authError, onGoogle = {
                    if (!googleConnecting && !model.busy) scope.launch {
                        googleConnecting = true
                        try {
                            val token = com.example.canteengo.data.requestGoogleIdToken(context)
                            model.connectWithGoogle(token, loginPortal) {
                                selectedOrder = null
                                connecting = false
                                route = accountHome()
                            }
                        } catch (_: androidx.credentials.exceptions.GetCredentialCancellationException) {
                            model.showAuthError("Google sign-in did not complete. If you selected an account, ask the developer to check this APK's Android OAuth package and signing certificate.")
                        } catch (_: androidx.credentials.exceptions.GetCredentialProviderConfigurationException) {
                            model.showAuthError("Google sign-in provider is unavailable. Check that Google Play services is installed and enabled.")
                        } catch (_: androidx.credentials.exceptions.NoCredentialException) {
                            model.showAuthError("Google could not provide an account credential. Check your Google account and the app's OAuth configuration.")
                        } catch (_: androidx.credentials.exceptions.GetCredentialException) {
                            model.showAuthError("Google could not finish account verification. Check your connection, Google Play services and the app's OAuth configuration.")
                        } catch (cancelled: kotlinx.coroutines.CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            model.showAuthError("Could not read the Google sign-in result. Please try again.")
                        } finally {
                            googleConnecting = false
                        }
                    }
                })
                else when (destination) {
                    WELCOME -> WelcomeScreen(
                        onStudent = {
                            loginPortalName = LoginPortal.CUSTOMER.name
                            if (model.isOnline) route = accountHome() else connecting = true
                        },
                        onStaff = {
                            loginPortalName = LoginPortal.ADMIN.name
                            if (model.isOnline) route = accountHome() else connecting = true
                        }
                    )

                    HOME -> HomeScreen(
                        studentName = if (model.isOnline) model.displayName.ifBlank { model.username } else "Student",
                        foods = model.foods,
                        onCategory = { category = it; route = MENU.name },
                        onMenuClick = { route = MENU.name },
                        onCartClick = { route = CART.name },
                        onOrdersClick = { selectedOrder = null; route = ORDERS.name },
                        onFoodClick = { foodId -> add(foodId) },
                        onProfileClick = { route = PROFILE.name },
                        onTaboanClick = ::openTabuan, showBottomBar = false
                    )

                    MENU -> MenuScreen(
                        category,
                        onCategory = { category = it },
                        onAdd = add,
                        menu = model.foods,
                        onHomeClick = { route = HOME.name },
                        onCartClick = { route = CART.name },
                        onOrdersClick = { selectedOrder = null; route = ORDERS.name }, showBottomBar = false)

                    CART -> CartScreen(
                        model.cart,
                        model.totalCentavos,
                        model::changeQuantity,
                        model::remove,
                        browse,
                        onCheckout = { route = CHECKOUT.name },
                        onHomeClick = { route = HOME.name },
                        onMenuClick = browse,
                        onCartClick = { route = CART.name },
                        onOrdersClick = { selectedOrder = null; route = ORDERS.name }, showBottomBar = false)

                    CHECKOUT -> CheckoutScreen(
                        cart = model.cart,
                        total = model.totalCentavos,
                        onPlace = { name, _ ->
                            model.submitOrder(customer = name) { number ->
                                selectedOrder = number
                                route = ORDERS.name
                            }
                        },
                        onBrowse = browse,
                        isDemo = !model.isOnline,
                        onHomeClick = { route = HOME.name }, onMenuClick = browse,
                        onCartClick = { route = CART.name }, onOrdersClick = { selectedOrder = null; route = ORDERS.name }, showBottomBar = false
                    )
                    ORDERS -> OrdersScreen(model.orders, selectedOrder ?: model.orders.firstOrNull()?.number,
                        onSelect = { selectedOrder = it }, onBrowse = browse,
                        pickupPin = model.pickupPin, onRequestPickupPin = model::requestPickupPin,
                        securePickupEnabled = model.securePickupEnabled, openSelectedOrder = selectedOrder != null,
                        onHomeClick = { route = HOME.name }, onMenuClick = browse,
                        onCartClick = { route = CART.name }, onOrdersClick = { selectedOrder = null; route = ORDERS.name }, showBottomBar = false)
                    TABUAN -> TabuanScreen(
                        stalls = model.stalls.map { TabuanStall(it.id, it.name, it.description,
                            imageRes = null, isApproved = it.active || it.canManage, logoBase64 = it.logoBase64) },
                        available = model.tabuanEnabled, hasOwnStall = model.myStall != null,
                        onBackClick = { route = HOME.name },
                        onStallClick = { id ->
                            if (model.manageableStalls.any { it.id == id }) model.openSeller(id) { route = SELLER.name }
                            else model.openStall(id) { selectedStallId = id; route = STALL_MENU.name }
                        },
                        onRegisterStallClick = {
                            if (model.myStall == null) route = STALL_REGISTER.name
                            else model.openSeller { route = SELLER.name }
                        }
                    )
                    STALL_MENU -> {
                        val stall = model.stalls.find { it.id == selectedStallId }
                        if (stall != null) StallDetailsScreen(
                            stallName = stall.name, stallDescription = stall.description,
                            logoBase64 = stall.logoBase64, menu = model.stallMenu,
                            onBackClick = { route = TABUAN.name }, onAddToCart = add,
                            onHomeClick = { route = HOME.name }, onMenuClick = browse,
                            onCartClick = { route = CART.name }, showBottomBar = false
                        )
                    }
                    STALL_REGISTER -> StallRegistrationScreen(
                        onBackClick = { route = TABUAN.name }, busy = model.busy,
                        onRegister = { name, description, logo, menu ->
                            model.registerStall(name, description, logo, menu) { route = SELLER.name }
                        }
                    )
                    SELLER -> model.managedStall?.let { stall ->
                        StallManagementScreen(stall, model.stallMenu, model.sellerOrders, model.busy,
                            onSaveProfile = model::saveStallProfile, onSaveFood = model::saveStallMenu,
                            onAdvance = model::advanceOrder, onCollect = model::collectOrder,
                            accessEnabled = model.accountFeaturesEnabled, members = model.stallMembers,
                            onGrant = model::grantStallAccess, onRevoke = model::revokeStallAccess,
                            otherStalls = model.manageableStalls,
                            onSelectStall = { id -> model.openSeller(id) { route = SELLER.name } },
                            onBrowseStalls = { route = TABUAN.name })
                    }
                    PROFILE -> ProfileScreen(profile = model.profile, editingEnabled = model.accountFeaturesEnabled,
                        onOrders = { selectedOrder = null; route = ORDERS.name },
                        onEditProfile = { route = EDIT_PROFILE.name }, onNotifications = { route = NOTIFICATIONS.name },
                        onHelp = { route = HELP.name }, onAbout = { route = ABOUT.name }, onLogout = ::signOut)
                    EDIT_PROFILE -> EditProfileScreen(profile = model.profile, onBack = { route = PROFILE.name },
                        onSaveDetails = { value ->
                            model.saveCustomerProfile(value) { route = PROFILE.name }
                        })
                    NOTIFICATIONS -> NotificationsScreen(orderNotifications = model.notifications, available = model.accountFeaturesEnabled,
                        onMarkAllRead = model::readAllNotifications,
                        onOpenOrder = { value -> model.readNotification(value) { selectedOrder = value.number; route = ORDERS.name } })
                    HELP -> HelpSupportScreen(onContactEmail = ::contactSupport,
                        onContactPhone = ::contactSupport, onReportProblem = ::contactSupport)
                    ABOUT -> AboutScreen()
                    STAFF -> StaffPreparationScreen(model.orders.filter { it.items.firstOrNull()?.food?.stallId == null }, model::advanceOrder,
                        securePickupEnabled = model.securePickupEnabled, onCollect = model::collectOrder)
                    ADMIN -> AdminScreen(model.orders, model.report, model::loadReport, model::updateStock,
                        onStaff = { route = STAFF.name }, foods = model.foods, isDemo = !model.isOnline,
                        integrationsEnabled = model.securePickupEnabled, integrationOutput = model.integrationOutput,
                        onIntegration = model::loadIntegration, onDailyReport = model::loadDailyReport,
                        accountsEnabled = model.accountFeaturesEnabled, staffAccounts = model.staffAccounts,
                        onSaveStaff = model::saveStaff, onRemoveStaff = model::removeStaff,
                        onDeleteOrder = model::archiveOrder, reportOrders = model.reportOrders, stalls = model.stalls)
                }
            }
        }
    }

    if (model.busy) Dialog(onDismissRequest = {}) {
        Surface(shape = MaterialTheme.shapes.large) {
            Row(
                Modifier.padding(24.dp), horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(Modifier.size(24.dp))
                Text("Please wait…")
            }
        }
    }
}

