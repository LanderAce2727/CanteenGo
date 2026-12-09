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
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.canteengo.data.CartItem
import com.example.canteengo.data.DemoMenu
import com.example.canteengo.data.php
import com.example.canteengo.ui.components.EmptyState
import com.example.canteengo.ui.theme.CanteenGoTheme

private val PeachBackground = Color(0xFFFFF0DC)
private val Orange = Color(0xFFE87524)
private val BrownText = Color(0xFF60391F)
private val MutedBrown = Color(0xFF8A674F)
private val WhiteCream = Color(0xFFFFFAF4)
private val LightPeach = Color(0xFFFFE2C2)

@Composable
fun CheckoutScreen(
    cart: List<CartItem>,
    total: Int,
    onPlace: (String, String) -> Unit,
    onBrowse: () -> Unit,
    isDemo: Boolean = true,
    onHomeClick: () -> Unit = {},
    onMenuClick: () -> Unit = {},
    onCartClick: () -> Unit = {},
    onOrdersClick: () -> Unit = {}
) {
    var name by rememberSaveable { mutableStateOf("") }

    var fulfillmentMode by rememberSaveable {
        mutableStateOf("Pick Up")
    }

    var selectedLocation by rememberSaveable {
        mutableStateOf("")
    }

    var locationOther by rememberSaveable {
        mutableStateOf("")
    }

    var additionalInstructions by rememberSaveable {
        mutableStateOf("")
    }

    var paymentMethod by rememberSaveable {
        mutableStateOf("Cash")
    }

    var locationExpanded by remember {
        mutableStateOf(false)
    }

    val locations = listOf(
        "AB Building",
        "IC Building",
        "ILLEEG",
        "ITED",
        "Complex",
        "Other"
    )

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
                .imePadding()
                .padding(horizontal = 22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {

            Spacer(modifier = Modifier.height(25.dp))

            // HEADER
            Text(
                text = "Checkout",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = BrownText
            )

            Text(
                text = "Almost lunchtime! Review your order before placing it.",
                color = MutedBrown,
                style = MaterialTheme.typography.bodyMedium
            )

            if (cart.isEmpty()) {

                EmptyState(
                    "Nothing to checkout",
                    "Add food before placing an order.",
                    "Browse menu",
                    onBrowse
                )

            } else {

                // RECEIVER INFORMATION
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = WhiteCream
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Receiver Information",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = BrownText
                        )

                        OutlinedTextField(
                            value = name,
                            onValueChange = {
                                name = it.take(80)
                            },
                            label = {
                                Text("Name of Receiver")
                            },
                            placeholder = {
                                Text("Enter receiver's name")
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        // PICK UP OR DROP-OFF
                        Text(
                            "Mode of Receiving Order",
                            color = BrownText,
                            fontWeight = FontWeight.SemiBold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FulfillmentOption(
                                title = "Pick Up",
                                description = "At the canteen",
                                icon = Icons.Outlined.ShoppingCart,
                                selected = fulfillmentMode == "Pick Up",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    fulfillmentMode = "Pick Up"
                                    selectedLocation = ""
                                    locationOther = ""
                                    additionalInstructions = ""
                                }
                            )

                            FulfillmentOption(
                                title = "Drop-off",
                                description = "Deliver to location",
                                icon = Icons.Outlined.LocationOn,
                                selected = fulfillmentMode == "Drop-off",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    fulfillmentMode = "Drop-off"
                                }
                            )
                        }

                        // PICKUP INFORMATION
                        if (fulfillmentMode == "Pick Up") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = LightPeach
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocationOn,
                                        contentDescription = null,
                                        tint = Orange
                                    )

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Text(
                                        "Pickup location: Canteen counter",
                                        color = BrownText,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }

                        // DROP-OFF INFORMATION
                        if (fulfillmentMode == "Drop-off") {

                            Text(
                                "Drop-off Location",
                                color = BrownText,
                                fontWeight = FontWeight.SemiBold
                            )

                            Box(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        locationExpanded = true
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = BrownText
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Outlined.LocationOn,
                                            contentDescription = null,
                                            tint = Orange
                                        )

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Text(
                                            selectedLocation.ifBlank {
                                                "Select drop-off location"
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = locationExpanded,
                                    onDismissRequest = {
                                        locationExpanded = false
                                    },
                                    modifier = Modifier.background(WhiteCream)
                                ) {
                                    locations.forEach { location ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    location,
                                                    color = BrownText
                                                )
                                            },
                                            onClick = {
                                                selectedLocation = location
                                                locationExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            if (selectedLocation == "Other") {
                                OutlinedTextField(
                                    value = locationOther,
                                    onValueChange = {
                                        locationOther = it.take(150)
                                    },
                                    label = {
                                        Text("Specify Location")
                                    },
                                    placeholder = {
                                        Text("Enter your location")
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }

                            OutlinedTextField(
                                value = additionalInstructions,
                                onValueChange = {
                                    additionalInstructions = it.take(250)
                                },
                                label = {
                                    Text("Additional Instructions (Optional)")
                                },
                                placeholder = {
                                    Text("e.g. Near the entrance, beside the stairs...")
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                minLines = 2,
                                maxLines = 4
                            )

                            Text(
                                "Please provide details to help staff locate the receiver.",
                                color = MutedBrown,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                // ORDER SUMMARY
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = WhiteCream
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            "Order Summary",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = BrownText
                        )

                        cart.forEach { item ->

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {

                                if (item.food.imageRes != null) {
                                    Image(
                                        painter = painterResource(
                                            item.food.imageRes
                                        ),
                                        contentDescription = item.food.name,
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(
                                                RoundedCornerShape(12.dp)
                                            ),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(
                                                RoundedCornerShape(12.dp)
                                            )
                                            .background(LightPeach),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            item.food.emoji,
                                            style = MaterialTheme.typography.headlineMedium
                                        )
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
                                    fontWeight = FontWeight.SemiBold,
                                    color = BrownText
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
                                php(total),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Orange
                            )
                        }
                    }
                }

                // PAYMENT METHOD
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = WhiteCream
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Payment Method",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = BrownText
                        )

                        Text(
                            "Choose how you want to pay for your order.",
                            color = MutedBrown,
                            style = MaterialTheme.typography.bodySmall
                        )

                        // CASH OPTION
                        PaymentOption(
                            title = "Cash",
                            description = if (fulfillmentMode == "Pick Up") {
                                "Pay at the canteen counter when you collect your order."
                            } else {
                                "Pay in cash when your order is delivered."
                            },
                            selected = paymentMethod == "Cash",
                            onClick = {
                                paymentMethod = "Cash"
                            }
                        )

                        // GCASH OPTION
                        PaymentOption(
                            title = "GCash",
                            description = "Pay online using GCash.",
                            selected = paymentMethod == "GCash",
                            onClick = {
                                paymentMethod = "GCash"
                            }
                        )

                        // GCASH INFORMATION PLACEHOLDER
                        if (paymentMethod == "GCash") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = LightPeach
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AccountBalanceWallet,
                                        contentDescription = "GCash",
                                        tint = Orange,
                                        modifier = Modifier.size(36.dp)
                                    )

                                    Text(
                                        "GCash Payment",
                                        color = BrownText,
                                        fontWeight = FontWeight.Bold
                                    )

                                    Text(
                                        "GCash payment and QR code will be available once the payment API is connected.",
                                        color = MutedBrown,
                                        style = MaterialTheme.typography.bodySmall,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                // PLACE ORDER
                Button(
                    onClick = {
                        val selectedPayment = paymentMethod

                        onPlace(
                            name.trim(),
                            selectedPayment
                        )
                    },
                    enabled = name.isNotBlank() &&
                            (
                                    fulfillmentMode == "Pick Up" ||
                                            (
                                                    selectedLocation.isNotBlank() &&
                                                            (
                                                                    selectedLocation != "Other" ||
                                                                            locationOther.isNotBlank()
                                                                    )
                                                    )
                                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Orange
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        "${if (isDemo) "Place Demo Order" else "Place Order"} • ${php(total)}",
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }

        // BOTTOM NAVIGATION - SAME AS HOMESCREEN
        NavigationBar(
            containerColor = WhiteCream,
            tonalElevation = 4.dp
        ) {

            NavigationBarItem(
                selected = false,
                onClick = onHomeClick,
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Home,
                        contentDescription = "Home"
                    )
                },
                label = {
                    Text("Home")
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Orange,
                    selectedTextColor = Orange,
                    indicatorColor = LightPeach,
                    unselectedIconColor = MutedBrown,
                    unselectedTextColor = MutedBrown
                )
            )

            NavigationBarItem(
                selected = false,
                onClick = onMenuClick,
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Restaurant,
                        contentDescription = "Menu"
                    )
                },
                label = {
                    Text("Menu")
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Orange,
                    selectedTextColor = Orange,
                    indicatorColor = LightPeach,
                    unselectedIconColor = MutedBrown,
                    unselectedTextColor = MutedBrown
                )
            )

            NavigationBarItem(
                selected = true,
                onClick = onCartClick,
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.ShoppingCart,
                        contentDescription = "Cart"
                    )
                },
                label = {
                    Text("Cart")
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Orange,
                    selectedTextColor = Orange,
                    indicatorColor = LightPeach,
                    unselectedIconColor = MutedBrown,
                    unselectedTextColor = MutedBrown
                )
            )

            NavigationBarItem(
                selected = false,
                onClick = onOrdersClick,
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
                    selectedIconColor = Orange,
                    selectedTextColor = Orange,
                    indicatorColor = LightPeach,
                    unselectedIconColor = MutedBrown,
                    unselectedTextColor = MutedBrown
                )
            )

        }
    }
}

// PICK UP / DROP-OFF OPTION
@Composable
private fun FulfillmentOption(
    title: String,
    description: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) LightPeach else WhiteCream
        ),
        border = androidx.compose.foundation.BorderStroke(
            width = if (selected) 1.5.dp else 0.7.dp,
            color = if (selected) Orange else LightPeach
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = Orange,
                modifier = Modifier.size(26.dp)
            )

            Text(
                title,
                color = BrownText,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                description,
                color = MutedBrown,
                style = MaterialTheme.typography.bodySmall,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = Orange
                )
            )
        }
    }
}

// PAYMENT OPTION
@Composable
private fun PaymentOption(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = Orange
            )
        )

        Spacer(modifier = Modifier.width(8.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                title,
                fontWeight = FontWeight.SemiBold,
                color = BrownText
            )

            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MutedBrown
            )
        }
    }
}

// PREVIEW
@Preview(
    name = "Checkout screen",
    showBackground = true,
    showSystemUi = true,
    widthDp = 393,
    heightDp = 852
)
@Composable
private fun CheckoutScreenPreview() {
    CanteenGoTheme {
        Surface {
            CheckoutScreen(
                cart = listOf(
                    CartItem(DemoMenu.foods[8], 2),
                    CartItem(DemoMenu.foods[10], 1)
                ),
                total = 13500,
                onPlace = { _, _ -> },
                onBrowse = {}
            )
        }
    }
}