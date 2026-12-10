
package com.example.canteengo.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.canteengo.data.Order
import com.example.canteengo.data.PickupPin
import com.example.canteengo.data.OrderStatus
import com.example.canteengo.data.CartItem
import com.example.canteengo.data.DemoMenu
import com.example.canteengo.data.php
import com.example.canteengo.data.OrderStatus.READY
import com.example.canteengo.ui.components.EmptyState
import com.example.canteengo.ui.theme.CanteenGoTheme

private val PeachBackground = Color(0xFFFFF0DC)
private val Orange = Color(0xFFE87524)
private val BrownText = Color(0xFF60391F)
private val MutedBrown = Color(0xFF8A674F)
private val WhiteCream = Color(0xFFFFFAF4)
private val LightPeach = Color(0xFFFFE2C2)

@Composable
fun OrdersScreen(
    orders: List<Order>,
    selectedNumber: String? = null,
    onSelect: (String) -> Unit = {},
    onBrowse: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onMenuClick: () -> Unit = {},
    onCartClick: () -> Unit = {},
    onOrdersClick: () -> Unit = {},
    pickupPin: PickupPin? = null,
    onRequestPickupPin: (String) -> Unit = {},
    securePickupEnabled: Boolean = false,
    showBottomBar: Boolean = true,
    openSelectedOrder: Boolean = false
) {
    var showDetails by remember { mutableStateOf(false) }
    LaunchedEffect(selectedNumber, openSelectedOrder) {
        if (openSelectedOrder && selectedNumber != null) showDetails = true
    }

    val active = orders.filter { it.status != OrderStatus.COMPLETED }
    val past = orders.filter { it.status == OrderStatus.COMPLETED }

    val selectedOrder = orders.find {
        it.number == selectedNumber
    } ?: orders.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PeachBackground)
    ) {

        // SCROLLABLE CONTENT
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(25.dp))

            // HEADER
            Text(
                text = "My Orders",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = BrownText
            )

            Text(
                text = "Keep track of your current orders.",
                color = MutedBrown,
                style = MaterialTheme.typography.bodyMedium
            )

            if (orders.isEmpty()) {

                EmptyState(
                    "No active orders",
                    "Your placed orders will appear here.",
                    "Browse menu",
                    onBrowse
                )

            } else {

                if (active.isEmpty()) {
                    Text(
                        "No active orders right now.",
                        color = MutedBrown,
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Text(
                        text = "Active Orders (${active.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = BrownText
                    )
                    active.forEach { order ->
                        OrderCard(order) {
                            onSelect(order.number)
                            showDetails = true
                        }
                    }
                }

                if (past.isNotEmpty()) {
                    Text(
                        text = "Past Orders (${past.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = BrownText
                    )
                    past.forEach { order ->
                        OrderCard(order) {
                            onSelect(order.number)
                            showDetails = true

                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }

        // BOTTOM NAVIGATION
        if (showBottomBar) NavigationBar(
            containerColor = WhiteCream,
            tonalElevation = 4.dp
        ) {

            NavigationBarItem(
                selected = false,
                onClick = onHomeClick,
                icon = {
                    Icon(
                        Icons.Outlined.Home,
                        contentDescription = "Home"
                    )
                },
                label = { Text("Home") },
                colors = orderNavigationColors()
            )

            NavigationBarItem(
                selected = false,
                onClick = onMenuClick,
                icon = {
                    Icon(
                        Icons.Outlined.Restaurant,
                        contentDescription = "Menu"
                    )
                },
                label = { Text("Menu") },
                colors = orderNavigationColors()
            )

            NavigationBarItem(
                selected = false,
                onClick = onCartClick,
                icon = {
                    Icon(
                        Icons.Outlined.ShoppingCart,
                        contentDescription = "Cart"
                    )
                },
                label = { Text("Cart") },
                colors = orderNavigationColors()
            )

            NavigationBarItem(
                selected = true,
                onClick = onOrdersClick,
                icon = {
                    Icon(
                        Icons.Outlined.ReceiptLong,
                        contentDescription = "Orders"
                    )
                },
                label = { Text("Orders") },
                colors = orderNavigationColors()
            )
        }
    }

    // ORDER DETAILS MODAL
    if (showDetails && selectedOrder != null) {
        AlertDialog(
            onDismissRequest = {
                showDetails = false
            },
            containerColor = WhiteCream,
            shape = RoundedCornerShape(22.dp),
            title = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        "Order Details",
                        fontWeight = FontWeight.Bold,
                        color = BrownText
                    )

                    Text(
                        "Order #${selectedOrder.number}",
                        color = MutedBrown,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    if (securePickupEnabled && selectedOrder.status == OrderStatus.READY) {
                        PickupPinPanel(pickupPin?.takeIf { it.number == selectedOrder.number },
                            onRequest = { onRequestPickupPin(selectedOrder.number) })
                    }
                    Text(
                        "Pickup: ${selectedOrder.items.firstOrNull()?.food?.stallName ?: "Canteen counter"}\nName: ${selectedOrder.customer}",
                        color = MutedBrown
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Order Status",
                            fontWeight = FontWeight.SemiBold,
                            color = BrownText
                        )

                        OrderStatusLabel(selectedOrder.status)
                    }

                    HorizontalDivider(color = LightPeach)

                    Text(
                        "Items Ordered",
                        fontWeight = FontWeight.Bold,
                        color = BrownText
                    )

                    selectedOrder.items.forEach { item ->

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (item.food.imageRes != null) {
                                Image(
                                    painter = painterResource(item.food.imageRes),
                                    contentDescription = item.food.name,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(LightPeach),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(item.food.emoji)
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    item.food.name,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BrownText
                                )

                                Text(
                                    "Quantity: ${item.quantity}",
                                    color = MutedBrown,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            Text(
                                php(item.totalCentavos),
                                color = BrownText,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    HorizontalDivider(color = LightPeach)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Total Amount",
                            fontWeight = FontWeight.Bold,
                            color = BrownText
                        )

                        Text(
                            php(selectedOrder.totalCentavos),
                            fontWeight = FontWeight.Bold,
                            color = Orange
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDetails = false
                    }
                ) {
                    Text(
                        "Close",
                        color = Orange,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }
}

// NAVIGATION COLORS
@Composable
private fun orderNavigationColors() =
    NavigationBarItemDefaults.colors(
        selectedIconColor = Orange,
        selectedTextColor = Orange,
        indicatorColor = LightPeach,
        unselectedIconColor = MutedBrown,
        unselectedTextColor = MutedBrown
    )

// ORDER STATUS LABEL
@Composable
private fun OrderStatusLabel(status: OrderStatus) {
    val (background, text) = when (status) {
        OrderStatus.PLACED -> Color(0xFFFFE7C2) to Color(0xFF9A5B13)
        OrderStatus.PREPARING -> Color(0xFFE2E9FF) to Color(0xFF405A9C)
        OrderStatus.READY -> Color(0xFFDDF1E0) to Color(0xFF397449)
        OrderStatus.COMPLETED -> Color(0xFFE8E4DF) to Color(0xFF665B50)
    }
    Surface(
        shape = RoundedCornerShape(50.dp),
        color = background
    ) {
        Text(
            text = status.label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            color = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

// ORDER CARD
@Composable
private fun OrderCard(order: Order, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = WhiteCream),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Order #${order.number.takeLast(6)}",
                        fontWeight = FontWeight.Bold,
                        color = BrownText
                    )
                    Text(
                        text = "Pickup name: ${order.customer}",
                        color = MutedBrown,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                OrderStatusLabel(order.status)
            }

            order.items.take(2).forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.food.imageRes != null) {
                        Image(
                            painter = painterResource(item.food.imageRes),
                            contentDescription = item.food.name,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(LightPeach),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(item.food.emoji, style = MaterialTheme.typography.titleLarge)
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            item.food.name,
                            fontWeight = FontWeight.SemiBold,
                            color = BrownText,
                            maxLines = 1
                        )
                        Text(
                            "Qty: ${item.quantity}",
                            color = MutedBrown,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Text(
                        php(item.totalCentavos),
                        color = BrownText,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (order.items.size > 2) {
                Text(
                    text = "+ ${order.items.size - 2} more item(s)",
                    color = MutedBrown,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (order.status == OrderStatus.READY) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFDDF1E0)
                ) {
                    Text(
                        "Your order is ready! Show your order number at the counter and pay in cash.",
                        modifier = Modifier.padding(12.dp),
                        color = Color(0xFF397449),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            HorizontalDivider(color = LightPeach)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${order.items.sumOf { it.quantity }} item(s) · Tap for details",
                    color = MutedBrown,
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    php(order.totalCentavos),
                    color = Orange,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}


// PREVIEW
@Preview(
    name = "Orders screen",
    showBackground = true,
    showSystemUi = true,
    widthDp = 393,
    heightDp = 852
)
@Composable
private fun OrdersScreenPreview() {
    CanteenGoTheme {
        Surface {
            OrdersScreen(
                orders = listOf(
                    Order(
                        number = "1001",
                        customer = "Alex",
                        items = listOf(
                            CartItem(DemoMenu.foods[8], 2),
                            CartItem(DemoMenu.foods[10], 1)
                        ),
                        status = OrderStatus.PREPARING
                    ),
                    Order(
                        number = "1002",
                        customer = "Alex",
                        items = listOf(
                            CartItem(DemoMenu.foods[9], 1)
                        ),
                        status = OrderStatus.READY
                    )
                ),
                selectedNumber = "1001"
            )
        }
    }
}
