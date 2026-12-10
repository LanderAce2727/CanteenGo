package com.example.canteengo.ui.screens

import androidx.compose.runtime.Composable
import com.example.canteengo.data.Order

/** Staff can prepare and collect canteen orders without administrator screens. */
@Composable
fun StaffPreparationScreen(
    orders: List<Order>,
    onAdvance: (String) -> Unit,
    securePickupEnabled: Boolean,
    onCollect: (String, String, Boolean) -> Unit
) {
    StaffDashboardScreen(orders, onAdvance, securePickupEnabled, onCollect, ordersOnly = true)
}

@androidx.compose.ui.tooling.preview.Preview(name = "Staff preparation only", showBackground = true, widthDp = 393, heightDp = 852)
@Composable
private fun StaffPreparationPreview() {
    com.example.canteengo.ui.theme.CanteenGoTheme {
        StaffPreparationScreen(
            orders = listOf(com.example.canteengo.data.Order("CG-DEMO-001", "Preview customer",
                listOf(com.example.canteengo.data.CartItem(com.example.canteengo.data.DemoMenu.foods.first(), 1)))),
            onAdvance = {}, securePickupEnabled = true, onCollect = { _, _, _ -> })
    }
}

