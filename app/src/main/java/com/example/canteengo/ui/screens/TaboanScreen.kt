
package com.example.canteengo.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.canteengo.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val TaboanPeachBackground = Color(0xFFFFF0DC)
private val TaboanOrange = Color(0xFFE87524)
private val TaboanBrown = Color(0xFF60391F)
private val TaboanMutedBrown = Color(0xFF8A674F)
private val TaboanWhiteCream = Color(0xFFFFFAF4)
private val TaboanLightPeach = Color(0xFFFFE2C2)

data class TaboanStall(
    val id: String,
    val name: String,
    val description: String,
    val imageRes: Int,
    val isApproved: Boolean = true
)

private val demoStalls get() = listOf(
    TaboanStall(
        id = "stall_1",
        name = "Yoki Bake",
        description = "Delicious meals and snacks",
        imageRes = R.drawable.sample_stall
    )
)

@Composable
fun TaboanScreen(
    stalls: List<TaboanStall> = demoStalls,
    onBackClick: () -> Unit = {},
    onStallClick: (String) -> Unit = {},
    onRegisterStallClick: () -> Unit = {}
) {
    val approvedStalls = stalls.filter { it.isApproved }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TaboanPeachBackground)
    ) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.Outlined.ArrowBack,
                    contentDescription = "Go back",
                    tint = TaboanBrown
                )
            }

            Text(
                text = "TABOAN",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TaboanBrown
            )
        }

        // Scrollable content
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                ) {
                    Text(
                        text = "Discover Taboan Stalls",
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold,
                        color = TaboanBrown
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Explore food and drinks from other registered sellers.",
                        fontSize = 14.sp,
                        color = TaboanMutedBrown,
                        lineHeight = 20.sp
                    )
                }
            }

            if (approvedStalls.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = TaboanWhiteCream
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No Available Stalls Yet",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = TaboanBrown
                            )

                            Spacer(modifier = Modifier.height(5.dp))

                            Text(
                                text = "Approved seller stalls will appear here.",
                                fontSize = 13.sp,
                                color = TaboanMutedBrown
                            )
                        }
                    }
                }
            } else {
                items(
                    items = approvedStalls,
                    key = { it.id }
                ) { stall ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onStallClick(stall.id)
                            },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = TaboanWhiteCream
                        ),
                        elevation = CardDefaults.cardElevation(
                            defaultElevation = 2.dp
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Seller's uploaded stall photo
                            Image(
                                painter = painterResource(id = stall.imageRes),
                                contentDescription = "${stall.name} photo",
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Crop
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 13.dp)
                            ) {
                                Text(
                                    text = stall.name,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TaboanBrown
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = stall.description,
                                    fontSize = 12.sp,
                                    color = TaboanMutedBrown
                                )

                                Spacer(modifier = Modifier.height(7.dp))

                                Text(
                                    text = "View Menu",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TaboanOrange
                                )
                            }

                            Icon(
                                imageVector = Icons.Outlined.ArrowForward,
                                contentDescription = "View stall",
                                tint = TaboanOrange
                            )
                        }
                    }
                }
            }

            // Seller registration section
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 24.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = TaboanLightPeach
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "Want to Sell on CanteenGo?",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = TaboanBrown
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Have your own food stall? Register your stall and start showcasing your products to customers.",
                            fontSize = 13.sp,
                            color = TaboanMutedBrown,
                            lineHeight = 19.sp
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = onRegisterStallClick,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TaboanOrange
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "Register Your Stall",
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )

                                Spacer(modifier = Modifier.size(8.dp))

                                Icon(
                                    imageVector = Icons.Outlined.ArrowForward,
                                    contentDescription = null,
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun TaboanScreenPreview() {
    MaterialTheme {
        TaboanScreen()
    }
}
