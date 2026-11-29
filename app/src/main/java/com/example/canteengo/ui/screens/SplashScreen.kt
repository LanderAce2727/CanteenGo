
package com.example.canteengo.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.canteengo.R
import androidx.compose.ui.tooling.preview.Preview
import com.example.canteengo.ui.theme.CanteenGoTheme

private val SplashPeach = Color(0xFFFFF0DC)
private val SplashLightPeach = Color(0xFFFFE2C2)
private val SplashOrange = Color(0xFFE87524)
private val SplashBrown = Color(0xFF60391F)

@Composable
fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        SplashPeach,
                        SplashLightPeach,
                        Color(0xFFF6B77D)
                    )
                )
            )
    ) {
        // Logo exactly at the center
        Image(
            painter = painterResource(id = R.drawable.logo),
            contentDescription = "CanteenGo Logo",
            modifier = Modifier
                .size(140.dp)
                .align(Alignment.Center),
            contentScale = ContentScale.Fit
        )

        // Bottom text
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 35.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "CanteenGo",
                color = SplashBrown,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = "Version 1.0.0",
                color = SplashBrown,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
            Spacer(modifier = Modifier.height(16.dp))
        }



@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun SplashScreenPreview() {
    CanteenGoTheme {
        SplashScreen()
    }
}