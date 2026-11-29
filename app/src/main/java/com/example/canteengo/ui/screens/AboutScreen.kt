
package com.example.canteengo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.canteengo.ui.theme.CanteenGoTheme
import androidx.compose.ui.res.painterResource
import com.example.canteengo.R
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale


private val AboutPeach = Color(0xFFFFF0DC)
private val AboutLightPeach = Color(0xFFFFE2C2)
private val AboutOrange = Color(0xFFE87524)
private val AboutBrown = Color(0xFF60391F)
private val AboutMutedBrown = Color(0xFF8A674F)
private val AboutCream = Color(0xFFFFFAF4)

@Composable
fun AboutScreen(
    onBack: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AboutPeach)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(AboutCream)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = AboutBrown
                )
            }

            Text(
                text = "About CanteenGo",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = AboutBrown
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // App Logo
            Image(
                painter = painterResource(id = R.drawable.logo),
                contentDescription = "CanteenGo Logo",
                modifier = Modifier.size(120.dp),
                contentScale = ContentScale.Fit
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "CanteenGo",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = AboutBrown
            )

            Text(
                text = "Your Campus Canteen, Made Easier!",
                style = MaterialTheme.typography.bodyMedium,
                color = AboutMutedBrown
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                color = AboutLightPeach,
                shape = RoundedCornerShape(50.dp)
            ) {
                Text(
                    text = "Version 1.0.0",
                    color = AboutOrange,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(
                        horizontal = 16.dp,
                        vertical = 8.dp
                    )
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // About the App
            AboutInfoCard(
                icon = {
                    Icon(
                        Icons.Outlined.Info,
                        contentDescription = null,
                        tint = AboutOrange
                    )
                },
                title = "About the App"
            ) {
                Text(
                    text = "Your school canteen, just a tap away!",
                    fontWeight = FontWeight.SemiBold,
                    color = AboutBrown
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "CanteenGo is a mobile-based canteen ordering application developed for Davao del Norte State College (DNSC). It allows students/Employee to conveniently browse available meals, place orders, and track their orders, making the campus canteen experience easier and more efficient.",
                    color = AboutMutedBrown,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // App Information
            AboutInfoCard(
                icon = {
                    Icon(
                        Icons.Outlined.Restaurant,
                        contentDescription = null,
                        tint = AboutOrange
                    )
                },
                title = "App Information"
            ) {
                AboutDetailRow("App Name", "CanteenGo")
                AboutDetailRow("Version", "1.0.0")
                AboutDetailRow("Platform", "Android")
                AboutDetailRow("Category", "Food & Ordering")
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Developers
            AboutInfoCard(
                icon = {
                    Icon(
                        Icons.Outlined.Groups,
                        contentDescription = null,
                        tint = AboutOrange
                    )
                },
                title = "Meet the Developers"
            ) {
                Text(
                    text = "Made with love ♡",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = AboutBrown
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "By the CanteenGo Development Team",
                    color = AboutMutedBrown,
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "A little app made with big dreams. ✨",
                    color = AboutOrange,
                    fontWeight = FontWeight.Medium,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            Icon(
                imageVector = Icons.Outlined.FavoriteBorder,
                contentDescription = null,
                tint = AboutOrange,
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Thank you for using CanteenGo!",
                color = AboutBrown,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "© 2026 CanteenGo. All rights reserved.",
                color = AboutMutedBrown,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun AboutInfoCard(
    icon: @Composable () -> Unit,
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = AboutCream
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                icon()

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = AboutBrown
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            content()
        }
    }
}

@Composable
private fun AboutDetailRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = AboutMutedBrown,
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = value,
            color = AboutBrown,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AboutScreenPreview() {
    CanteenGoTheme {
        AboutScreen()
    }
}
