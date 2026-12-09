
package com.example.canteengo.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.canteengo.R
import com.example.canteengo.data.FoodItem
import com.example.canteengo.data.DemoMenu
import com.example.canteengo.data.php

private val StallPeach = Color(0xFFFFF0DC)
private val StallOrange = Color(0xFFE87524)
private val StallBrown = Color(0xFF60391F)
private val StallMuted = Color(0xFF8A674F)
private val StallCream = Color(0xFFFFFAF4)
private val StallLightPeach = Color(0xFFFFE2C2)

private data class StallDetailProduct(
    val id: String,
    val name: String,
    val description: String,
    val price: Double,
    val imageRes: Int,
    val category: String
)

private val sampleStallProducts = listOf(
    StallDetailProduct(
        id = "chicken_meal",
        name = "Chicken Meal",
        description = "A delicious and satisfying rice meal.",
        price = 85.00,
        imageRes = R.drawable.chicken_meal,
        category = "Meals"
    ),
    StallDetailProduct(
        id = "special_pancit",
        name = "Special Pancit",
        description = "Tasty pancit perfect for snack time.",
        price = 60.00,
        imageRes = R.drawable.special_pancit,
        category = "Meals"
    ),
    StallDetailProduct(
        id = "iced_coffee",
        name = "Iced Coffee",
        description = "Refreshing iced coffee drink.",
        price = 45.00,
        imageRes = R.drawable.iced_coffee,
        category = "Drinks"
    ),
    StallDetailProduct(
        id = "siomai_rice",
        name = "Siomai Rice",
        description = "A tasty rice meal with siomai.",
        price = 45.00,
        imageRes = R.drawable.siomai,
        category = "Meals"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StallDetailsScreen(
    onBackClick: () -> Unit = {},
    onAddToCart: (String) -> Unit = {},
    onHomeClick: () -> Unit = {},
    onMenuClick: () -> Unit = {},
    onCartClick: () -> Unit = {},
    stallName: String = "",
    stallDescription: String = "",
    logoBase64: String = "",
    menu: List<FoodItem> = emptyList()
) {
    var selectedCategory by remember { mutableStateOf("All") }
    val categories = listOf("All") + menu.map { it.category }.distinct()

    val filteredProducts = menu.filter {
        selectedCategory == "All" || it.category == selectedCategory
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = StallPeach,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Stall Details",
                        fontWeight = FontWeight.Bold,
                        color = StallBrown
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            Icons.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = StallBrown
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = StallPeach
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = StallCream,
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
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = StallOrange,
                        selectedTextColor = StallOrange,
                        indicatorColor = StallLightPeach,
                        unselectedIconColor = StallMuted,
                        unselectedTextColor = StallMuted
                    )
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
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = StallOrange,
                        selectedTextColor = StallOrange,
                        indicatorColor = StallLightPeach,
                        unselectedIconColor = StallMuted,
                        unselectedTextColor = StallMuted
                    )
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
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = StallOrange,
                        selectedTextColor = StallOrange,
                        indicatorColor = StallLightPeach,
                        unselectedIconColor = StallMuted,
                        unselectedTextColor = StallMuted
                    )
                )
            }
        }
    ) { padding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 8.dp,
                bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // STALL PHOTO
            item {
                StallImage(
                    image = logoBase64,
                    contentDescription = stallName,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(20.dp)),
                )
            }

            // STALL INFORMATION
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            stallName,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            color = StallBrown,
                            modifier = Modifier.weight(1f)
                        )

                        Surface(
                            color = StallLightPeach,
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                "Registered Seller",
                                modifier = Modifier.padding(
                                    horizontal = 10.dp,
                                    vertical = 5.dp
                                ),
                                color = StallBrown,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }

                    Text(
                        stallDescription,
                        fontSize = 14.sp,
                        color = StallMuted
                    )
                }
            }

            // CATEGORY FILTER (full width, with counts)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { category ->
                        val count = if (category == "All") menu.size
                        else menu.count { it.category == category }
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            modifier = Modifier.weight(1f),
                            label = {
                                Text(
                                    "$category ($count)",
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StallOrange,
                                selectedLabelColor = Color.White,
                                containerColor = StallCream,
                                labelColor = StallBrown
                            )
                        )
                    }
                }
            }


            if (filteredProducts.isEmpty()) item { Text("No available menu items yet.", color = StallMuted) }
            // PRODUCTS
            items(filteredProducts, key = { it.id }) { product ->

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = StallCream
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {

                        StallImage(
                            image = product.imageBase64,
                            resource = product.imageRes,
                            contentDescription = product.name,
                            modifier = Modifier
                                .size(88.dp)
                                .clip(RoundedCornerShape(14.dp)),
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 88.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    product.name,
                                    fontWeight = FontWeight.Bold,
                                    color = StallBrown,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )

                                Text(
                                    product.description,
                                    color = StallMuted,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    minLines = 2,
                                    maxLines = 2,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    php(product.priceCentavos),
                                    color = StallOrange,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )

                                Button(
                                    onClick = { onAddToCart(product.id) },
                                    enabled = product.stock != 0,
                                    modifier = Modifier.height(34.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = StallOrange
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }


        }
    }
}
@androidx.compose.ui.tooling.preview.Preview(
    name = "Stall Details Preview",
    showBackground = true,
    showSystemUi = true,
    widthDp = 393,
    heightDp = 852
)
@Composable
private fun StallDetailsScreenPreview() {
    StallDetailsScreen(stallName = "Sample stall", stallDescription = "Preview menu", menu = DemoMenu.foods.take(3))
}