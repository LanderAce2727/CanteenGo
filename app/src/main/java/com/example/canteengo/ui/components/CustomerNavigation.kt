package com.example.canteengo.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.canteengo.ui.navigation.AppDestination
import androidx.compose.ui.tooling.preview.Preview
import com.example.canteengo.ui.theme.CanteenGoTheme

@Preview(name = "Customer navigation - Menu", showBackground = true, widthDp = 393)
@Composable
private fun CustomerNavigationPreview() {
    CanteenGoTheme { CustomerNavigation(AppDestination.MENU) {} }
}

@Composable
fun CustomerNavigation(selected: AppDestination, onNavigate: (AppDestination) -> Unit) {
    val tabs = listOf(
        Triple(AppDestination.HOME, "Home", Icons.Outlined.Home),
        Triple(AppDestination.MENU, "Menu", Icons.Outlined.Restaurant),
        Triple(AppDestination.CART, "Cart", Icons.Outlined.ShoppingCart),
        Triple(AppDestination.ORDERS, "Orders", Icons.Outlined.ReceiptLong),
        Triple(AppDestination.PROFILE, "Profile", Icons.Outlined.Person)
    )
    NavigationBar(containerColor = Color(0xFFFFFAF4), tonalElevation = androidx.compose.ui.unit.Dp(3f)) {
        tabs.forEach { (destination, label, image) ->
            NavigationBarItem(selected = selected == destination, onClick = { onNavigate(destination) },
                icon = { Icon(image, contentDescription = label) }, label = { Text(label, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color(0xFFB95319), selectedTextColor = Color(0xFFB95319),
                    indicatorColor = Color(0xFFFFE2C2), unselectedIconColor = Color(0xFF8A674F),
                    unselectedTextColor = Color(0xFF8A674F)))
        }
    }
}
