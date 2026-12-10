
package com.example.canteengo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.canteengo.ui.theme.CanteenGoTheme
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp

private val NotificationPeach = Color(0xFFFFF0DC)
private val NotificationLightPeach = Color(0xFFFFE2C2)
private val NotificationOrange = Color(0xFFE87524)
private val NotificationDarkOrange = Color(0xFFB95319)
private val NotificationBrown = Color(0xFF60391F)
private val NotificationMutedBrown = Color(0xFF8A674F)
private val NotificationCream = Color(0xFFFFFAF4)

private data class NotificationData(
    val id: String,
    val title: String,
    val message: String,
    val time: String,
    val category: String,
    val unread: Boolean
)

@Composable
fun NotificationsScreen(
    onBack: () -> Unit = {},
    orderNotifications: List<com.example.canteengo.data.OrderNotification> = emptyList(),
    onMarkAllRead: () -> Unit = {},
    onOpenOrder: (com.example.canteengo.data.OrderNotification) -> Unit = {},
    available: Boolean = true
) {
    var selectedFilter by remember { mutableStateOf("All") }

    val notifications = orderNotifications.map { notice ->
        val time = notice.createdAt?.let {
            java.text.SimpleDateFormat("MMM d, h:mm a", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("Asia/Manila")
            }.format(java.util.Date(it * 1000))
        } ?: "Current order status"
        NotificationData(notice.id, notice.title, notice.message, time, "Orders", notice.unread)
    }

    val filteredNotifications = notifications.filter {
        selectedFilter == "All" || it.category == selectedFilter
    }

    val unreadCount = notifications.count { it.unread }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NotificationPeach)
    ) {

        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 20.dp, top = 8.dp, bottom = 0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Notifications",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = NotificationBrown
                )

                Text(
                    text = if (unreadCount > 0)
                        "$unreadCount unread notifications"
                    else
                        "You're all caught up!",
                    style = MaterialTheme.typography.bodySmall,
                    color = NotificationMutedBrown
                )
            }

            Icon(
                imageVector = Icons.Outlined.Notifications,
                contentDescription = null,
                tint = NotificationOrange,
                modifier = Modifier.size(28.dp)
            )
        }

        if (!available) Text("Order notifications are currently unavailable. You can track your orders in Orders.",
            modifier = Modifier.padding(20.dp), color = NotificationMutedBrown)

        // Filter tabs (full width, with counts)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 0.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Orders").forEach { filter ->
                val count = if (filter == "All") notifications.size
                else notifications.count { it.category == filter }
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    modifier = Modifier.weight(1f),
                    label = {
                        Text(
                            "$filter ($count)",
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            fontSize = 12.sp
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NotificationOrange,
                        selectedLabelColor = Color.White,
                        containerColor = NotificationCream,
                        labelColor = NotificationBrown
                    )
                )
            }
        }

        // Mark all as read (small, below filters)
        if (unreadCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (unreadCount > 0) "Stay up to date with your orders" else "You're all caught up!",
                    style = MaterialTheme.typography.bodySmall,
                    color = NotificationMutedBrown
                )

                TextButton(
                    onClick = onMarkAllRead,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DoneAll,
                        contentDescription = null,
                        tint = NotificationOrange,
                        modifier = Modifier.size(16.dp)
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    Text(
                        text = "Mark all as read",
                        color = NotificationOrange,
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        // Notification list
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            if (filteredNotifications.isEmpty()) {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = null,
                            tint = NotificationMutedBrown,
                            modifier = Modifier.size(60.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "No notifications yet",
                            fontWeight = FontWeight.SemiBold,
                            color = NotificationBrown
                        )

                        Text(
                            text = "We'll notify you when there's an update.",
                            color = NotificationMutedBrown,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

            } else {

                filteredNotifications.forEach { notification ->

                    NotificationCard(
                        notification = notification,
                        onClick = {
                            orderNotifications.find { it.id == notification.id }?.let(onOpenOrder)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(
    notification: NotificationData,
    onClick: () -> Unit
) {
    val icon = when (notification.category) {
        "Orders" -> Icons.Outlined.ShoppingBag
        else -> Icons.Outlined.Campaign
    }

    val iconColor = when (notification.category) {
        "Orders" -> NotificationOrange
        else -> NotificationDarkOrange
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (notification.unread)
                Color.White
            else
                NotificationCream
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {

            // Icon
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(
                        NotificationLightPeach,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(23.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Notification details
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = notification.title,
                    color = NotificationBrown,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = notification.message,
                    color = NotificationMutedBrown,
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = NotificationMutedBrown,
                        modifier = Modifier.size(14.dp)
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    Text(
                        text = notification.time,
                        color = NotificationMutedBrown,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            // Unread indicator
            if (notification.unread) {
                Box(
                    modifier = Modifier
                        .padding(start = 8.dp, top = 4.dp)
                        .size(9.dp)
                        .background(
                            NotificationOrange,
                            CircleShape
                        )
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun NotificationsScreenPreview() {
    CanteenGoTheme {
        NotificationsScreen(orderNotifications = listOf(
            com.example.canteengo.data.OrderNotification("CG-DEMO-001", "READY", "Your order is ready!",
                "Open your order for the pickup PIN. Pay cash when collecting.", null, true),
            com.example.canteengo.data.OrderNotification("CG-DEMO-002", "PREPARING", "Your order is being prepared",
                "The canteen is preparing your meal.", null, false)
        ))
    }
}
