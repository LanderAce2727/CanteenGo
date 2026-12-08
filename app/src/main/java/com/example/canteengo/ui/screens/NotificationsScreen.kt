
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
    val id: Int,
    val title: String,
    val message: String,
    val time: String,
    val category: String,
    val unread: Boolean
)

@Composable
fun NotificationsScreen(
    onBack: () -> Unit = {}
) {
    var selectedFilter by remember { mutableStateOf("All") }

    val notifications = remember {
        mutableStateListOf(
            NotificationData(
                1,
                "Your order is ready!",
                "Please proceed to the canteen to pick up your order.",
                "5 minutes ago",
                "Orders",
                true
            ),
            NotificationData(
                2,
                "Order Confirmed",
                "Your order #1025 has been confirmed and is being prepared.",
                "20 minutes ago",
                "Orders",
                true
            ),
            NotificationData(
                3,
                "Order Completed",
                "Your previous order has been successfully completed. Thank you!",
                "Today, 10:30 AM",
                "Orders",
                false
            ),
            NotificationData(
                4,
                "Canteen Announcement",
                "New snacks and drinks are now available on the menu!",
                "Yesterday",
                "Updates",
                true
            ),
            NotificationData(
                5,
                "Menu Update",
                "Check out the newly added meals available today.",
                "Yesterday",
                "Updates",
                false
            )
        )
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
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = NotificationBrown
                )
            }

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

        // Mark all as read
        if (unreadCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = {  }
                ) {  }
            }
        }

        // Filter tabs (full width, with counts)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 0.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Orders", "Updates").forEach { filter ->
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
                    onClick = {
                        for (i in notifications.indices) {
                            notifications[i] =
                                notifications[i].copy(unread = false)
                        }
                    },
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
                            val index = notifications.indexOfFirst {
                                it.id == notification.id
                            }

                            if (index != -1) {
                                notifications[index] =
                                    notifications[index].copy(unread = false)
                            }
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
        NotificationsScreen()
    }
}
