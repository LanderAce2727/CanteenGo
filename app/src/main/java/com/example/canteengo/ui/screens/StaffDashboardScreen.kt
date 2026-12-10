
package com.example.canteengo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.canteengo.data.CartItem
import com.example.canteengo.data.DemoMenu
import com.example.canteengo.data.Order
import com.example.canteengo.data.OrderStatus
import com.example.canteengo.data.php
import com.example.canteengo.ui.theme.CanteenGoTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Icon
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.ui.graphics.vector.ImageVector

private val StaffPeach = Color(0xFFFFF0DC)
private val StaffOrange = Color(0xFFE87524)
private val StaffDarkOrange = Color(0xFFB95319)
private val StaffBrown = Color(0xFF60391F)
private val StaffMutedBrown = Color(0xFF8A674F)
private val StaffCream = Color(0xFFFFFAF4)
private val StaffLightPeach = Color(0xFFFFE2C2)

@Composable
fun StaffDashboardScreen(
    orders: List<Order>,
    onAdvance: (String) -> Unit,
    securePickupEnabled: Boolean = false,
    onCollect: (String, String, Boolean) -> Unit = { _, _, _ -> },
    ordersOnly: Boolean = false
) {
    var collecting by remember { mutableStateOf<Order?>(null) }
    collecting?.let { order ->
        PickupCollectionDialog(order, onDismiss = { collecting = null }, onConfirm = { pin, cash ->
            onCollect(order.number, pin, cash)
            collecting = null
        })
    }
    val advance: (String) -> Unit = { number ->
        val order = orders.find { it.number == number }
        if (securePickupEnabled && order?.status == OrderStatus.READY) collecting = order
        else onAdvance(number)
    }
    var selectedTab by rememberSaveable {
        mutableStateOf(0)

    }

    val activeOrders = orders.filter {
        it.status != OrderStatus.COMPLETED
    }

    val completedOrders = orders.filter {
        it.status == OrderStatus.COMPLETED
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StaffPeach)
    ) {

        // MAIN CONTENT - SCROLLABLE
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {

            if (ordersOnly) StaffOrdersScreen(orders = orders, onAdvance = advance)
            else when (selectedTab) {

                // DASHBOARD
                0 -> StaffOverviewScreen(
                    orders = orders,
                    activeOrders = activeOrders,
                    completedOrders = completedOrders
                )

                // ACTIVE ORDERS
                1 -> StaffOrdersScreen(
                    orders = activeOrders,
                    onAdvance = advance
                )

                // HISTORY
                2 -> StaffHistoryScreen(
                    orders = completedOrders,
                    onAdvance = advance
                )
            }
        }

        // FIXED BOTTOM NAVIGATION
        if (!ordersOnly) NavigationBar(
            containerColor = StaffCream,
            tonalElevation = 0.dp
        ) {

            NavigationBarItem(
                selected = selectedTab == 0,
                onClick = {
                    selectedTab = 0
                },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Home,
                        contentDescription = "Dashboard"
                    )
                },
                label = {
                    Text("Dashboard")
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = StaffOrange,
                    selectedTextColor = StaffOrange,
                    indicatorColor = StaffLightPeach,
                    unselectedIconColor = StaffMutedBrown,
                    unselectedTextColor = StaffMutedBrown
                )
            )

            NavigationBarItem(
                selected = selectedTab == 1,
                onClick = {
                    selectedTab = 1
                },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.ReceiptLong,
                        contentDescription = "Orders"
                    )
                },
                label = {
                    Text("Orders")
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = StaffOrange,
                    selectedTextColor = StaffOrange,
                    indicatorColor = StaffLightPeach,
                    unselectedIconColor = StaffMutedBrown,
                    unselectedTextColor = StaffMutedBrown
                )
            )

            NavigationBarItem(
                selected = selectedTab == 2,
                onClick = {
                    selectedTab = 2
                },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = "History"
                    )
                },
                label = {
                    Text("History")
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = StaffOrange,
                    selectedTextColor = StaffOrange,
                    indicatorColor = StaffLightPeach,
                    unselectedIconColor = StaffMutedBrown,
                    unselectedTextColor = StaffMutedBrown
                )
            )
        }
    }
}

// =====================================================
// DASHBOARD OVERVIEW
// =====================================================

@Composable
private fun StaffOverviewScreen(
    orders: List<Order>,
    activeOrders: List<Order>,
    completedOrders: List<Order>
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StaffPeach),
        contentPadding = PaddingValues(
            horizontal = 20.dp,
            vertical = 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // HEADER
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Spacer(
                    modifier = Modifier.height(8.dp)
                )

                Text(
                    "Staff Dashboard",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = StaffBrown
                )

                Text(
                    "Overview of today's orders.",
                    color = StaffMutedBrown,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        // OVERVIEW TILES
        item {
            val newOrders = orders.count { it.status == OrderStatus.PLACED }
            val preparing = orders.count { it.status == OrderStatus.PREPARING }
            val ready = orders.count { it.status == OrderStatus.READY }
            val completionRate =
                if (orders.isEmpty()) 0f else completedOrders.size / orders.size.toFloat()

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StaffStatTile(
                        "New", newOrders, Icons.Outlined.Schedule,
                        Color(0xFFE89B36), Modifier.weight(1f)
                    )
                    StaffStatTile(
                        "Preparing", preparing, Icons.Outlined.Restaurant,
                        Color(0xFF405A9C), Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StaffStatTile(
                        "Ready", ready, Icons.Outlined.NotificationsActive,
                        StaffOrange, Modifier.weight(1f)
                    )
                    StaffStatTile(
                        "Completed", completedOrders.size, Icons.Outlined.CheckCircle,
                        Color(0xFF548B58), Modifier.weight(1f)
                    )
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = StaffCream),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Orders completed",
                                color = StaffBrown,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "${(completionRate * 100).toInt()}%",
                                color = StaffDarkOrange,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { completionRate },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                            color = Color(0xFF548B58),
                            trackColor = StaffLightPeach,
                            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                        if (newOrders > 0) {
                            Text(
                                "$newOrders new order(s) waiting to be started",
                                color = Color(0xFF9A5B13),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }

        // RECENT ORDERS
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Recent Orders",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = StaffBrown
                )

                Text(
                    "Latest orders received",
                    color = StaffMutedBrown,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        if (orders.isEmpty()) {
            item {
                StaffEmptyCard(
                    title = "No orders yet",
                    message = "New student orders will appear here."
                )
            }
        } else {
            items(
                orders.take(3),
                key = { it.number }
            ) { order ->

                StaffRecentOrderCard(order)
            }
        }

        // BOTTOM SPACING
        item {
            Spacer(
                modifier = Modifier.height(12.dp)
            )
        }
    }
}

// =====================================================
// ACTIVE ORDERS
// =====================================================

@Composable
private fun StaffOrdersScreen(
    orders: List<Order>,
    onAdvance: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StaffPeach),
        contentPadding = PaddingValues(
            horizontal = 20.dp,
            vertical = 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Spacer(
                    modifier = Modifier.height(8.dp)
                )

                Text(
                    "Incoming Orders",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = StaffBrown
                )

                Text(
                    "Review and update current orders.",
                    color = StaffMutedBrown
                )
            }
        }

        if (orders.isEmpty()) {
            item {
                StaffEmptyCard(
                    title = "No active orders",
                    message = "Orders from students will appear here."
                )
            }
        } else {
            items(
                orders,
                key = { it.number }
            ) { order ->

                StaffOrderCard(
                    order = order,
                    onAdvance = onAdvance
                )
            }
        }


        item {
            Spacer(
                modifier = Modifier.height(12.dp)
            )
        }
    }
}

// =====================================================
// ORDER HISTORY
// =====================================================

@Composable
private fun StaffHistoryScreen(
    orders: List<Order>,
    onAdvance: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StaffPeach),
        contentPadding = PaddingValues(
            horizontal = 20.dp,
            vertical = 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Spacer(
                    modifier = Modifier.height(8.dp)
                )

                Text(
                    "Order History",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = StaffBrown
                )

                Text(
                    "Previously completed orders.",
                    color = StaffMutedBrown
                )
            }
        }

        if (orders.isEmpty()) {
            item {
                StaffEmptyCard(
                    title = "No completed orders",
                    message = "Completed orders will appear here."
                )
            }
        } else {
            items(
                orders,
                key = { it.number }
            ) { order ->

                StaffOrderCard(
                    order = order,
                    onAdvance = onAdvance
                )
            }
        }

        item {
            Spacer(
                modifier = Modifier.height(12.dp)
            )
        }
    }
}

// =====================================================
// SUMMARY CARD
// =====================================================

@Composable
private fun StaffSummaryCard(
    title: String,
    count: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = StaffCream
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    vertical = 16.dp,
                    horizontal = 10.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                count,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = StaffOrange
            )

            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                color = StaffMutedBrown
            )
        }
    }
}

// =====================================================
// RECENT ORDER CARD
// =====================================================

@Composable
private fun StaffRecentOrderCard(
    order: Order
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = StaffCream
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "ORDER #${order.number}",
                        fontWeight = FontWeight.Bold,
                        color = StaffBrown
                    )

                    Text(
                        order.customer,
                        color = StaffMutedBrown,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                StaffStatusBadge(order.status)
            }

            HorizontalDivider(
                color = StaffLightPeach
            )

            Text(
                "${order.items.sumOf { it.quantity }} item(s)",
                color = StaffMutedBrown,
                style = MaterialTheme.typography.bodySmall
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Total",
                    fontWeight = FontWeight.SemiBold,
                    color = StaffBrown
                )

                Text(
                    php(order.totalCentavos),
                    fontWeight = FontWeight.Bold,
                    color = StaffOrange
                )
            }
        }
    }
}

// =====================================================
// ORDER CARD
// =====================================================

@Composable
private fun StaffOrderCard(
    order: Order,
    onAdvance: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = StaffCream
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // ORDER HEADER
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        "ORDER #${order.number}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = StaffBrown
                    )

                    Text(
                        "Order for ${order.customer}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = StaffMutedBrown
                    )
                }

                StaffStatusBadge(order.status)
            }

            HorizontalDivider(
                color = StaffLightPeach
            )

            // ITEMS
            Text(
                "Order Items",
                fontWeight = FontWeight.SemiBold,
                color = StaffBrown
            )

            order.items.forEach { item ->

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${item.quantity} × ${item.food.name}",
                        modifier = Modifier.weight(1f),
                        color = StaffBrown,
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Text(
                        php(item.totalCentavos),
                        color = StaffMutedBrown,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            HorizontalDivider(
                color = StaffLightPeach
            )

            // TOTAL
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Order Total",
                    fontWeight = FontWeight.Bold,
                    color = StaffBrown
                )

                Text(
                    php(order.totalCentavos),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = StaffOrange
                )
            }

            // ACTION BUTTON
            val nextStatus = order.status.next()

            if (nextStatus != null) {
                Button(
                    onClick = {
                        onAdvance(order.number)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StaffOrange
                    )
                ) {
                    Text(
                        text = when (nextStatus) {
                            OrderStatus.PREPARING ->
                                "Start Preparing"

                            OrderStatus.READY ->
                                "Mark Ready"

                            OrderStatus.COMPLETED ->
                                "Confirm Completed"

                            OrderStatus.PLACED ->
                                "Order Placed"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Text(
                    "✓ Order completed",
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            StaffLightPeach,
                            RoundedCornerShape(12.dp)
                        )
                        .padding(12.dp),
                    color = StaffDarkOrange,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// =====================================================
// EMPTY STATE
// =====================================================

@Composable
private fun StaffEmptyCard(
    title: String,
    message: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = StaffCream
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "🍽️",
                style = MaterialTheme.typography.headlineLarge
            )

            Text(
                title,
                fontWeight = FontWeight.Bold,
                color = StaffBrown
            )

            Text(
                message,
                color = StaffMutedBrown,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

// =====================================================
// STATUS BADGE
// =====================================================

@Composable
private fun StaffStatusBadge(
    status: OrderStatus
) {
    Surface(
        shape = RoundedCornerShape(50.dp),
        color = StaffLightPeach
    ) {
        Text(
            text = status.label,
            modifier = Modifier.padding(
                horizontal = 10.dp,
                vertical = 6.dp
            ),
            color = StaffDarkOrange,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

// =====================================================
// PREVIEW
// =====================================================

@Preview(
    name = "Staff Dashboard",
    showBackground = true,
    showSystemUi = true,
    widthDp = 393,
    heightDp = 852
)
@Composable
private fun StaffDashboardScreenPreview() {

    val sampleOrders = listOf(
        Order(
            "1001",
            "Maria",
            listOf(
                CartItem(DemoMenu.foods[0], 2),
                CartItem(DemoMenu.foods[6], 1)
            ),
            OrderStatus.PLACED
        ),

        Order(
            "1002",
            "Juan",
            listOf(
                CartItem(DemoMenu.foods[1], 1)
            ),
            OrderStatus.PREPARING
        ),

        Order(
            "1003",
            "Alex",
            listOf(
                CartItem(DemoMenu.foods[8], 2)
            ),
            OrderStatus.READY
        ),

        Order(
            "1004",
            "Sam",
            listOf(
                CartItem(DemoMenu.foods[10], 1)
            ),
            OrderStatus.COMPLETED
        )
    )

    CanteenGoTheme {
        Surface {
            StaffDashboardScreen(
                orders = sampleOrders,
                onAdvance = {}
            )
        }
    }
}

@Composable
private fun StaffStatTile(
    label: String,
    value: Int,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = StaffCream),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(accent.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent)
            }
            Column {
                Text(
                    value.toString(),
                    color = StaffBrown,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    label,
                    color = StaffMutedBrown,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1
                )
            }
        }
    }
}
