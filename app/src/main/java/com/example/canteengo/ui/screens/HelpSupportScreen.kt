
package com.example.canteengo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.canteengo.ui.theme.CanteenGoTheme
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString

private val HelpPeach = Color(0xFFFFF0DC)
private val HelpLightPeach = Color(0xFFFFE2C2)
private val HelpOrange = Color(0xFFE87524)
private val HelpDarkOrange = Color(0xFFB95319)
private val HelpBrown = Color(0xFF60391F)
private val HelpMutedBrown = Color(0xFF8A674F)
private val HelpCream = Color(0xFFFFFAF4)

private data class FAQItem(
    val question: String,
    val answer: String
)

@Composable
fun HelpSupportScreen(
    onBack: () -> Unit = {},
    onContactEmail: () -> Unit = {},
    onContactPhone: () -> Unit = {},
    onReportProblem: () -> Unit = {}
) {
    val faqItems = listOf(
        FAQItem(
            "How do I place an order?",
            "Browse the Menu, select your meals, add them to your cart, " +
                    "and proceed to Checkout. Review your order and " +
                    "payment method before placing your order."
        ),
        FAQItem(
            "How can I check my order status?",
            "Go to Orders on the HomeScreen to view your active orders. " +
                    "You can see whether your order is pending, confirmed, " +
                    "being prepared, or ready for pickup."
        ),
        FAQItem(
            "Where can I pick up my order?",
            "Once your order status is Ready for Pickup, proceed to " +
                    "the designated canteen pickup area and present " +
                    "your order details to the staff."
        ),
        FAQItem(
            "What payment methods are available?",
            "Available payment methods depend on the options enabled " +
                    "by the canteen. You may choose Cash or Online " +
                    "Payment when checking out, if available."
        ),
        FAQItem(
            "What if my order is incorrect?",
            "Please approach the canteen staff and provide your " +
                    "order number so they can assist you."
        ),
        FAQItem(
            "Can I cancel my order?",
            "Cancellation depends on your order's current status " +
                    "and the canteen's cancellation policy. " +
                    "Please contact the canteen staff for assistance."
        )
    )

    var expandedFAQ by remember { mutableStateOf(-1) }

    var showEmailDialog by remember { mutableStateOf(false) }
    var showPhoneDialog by remember { mutableStateOf(false) }

    val clipboardManager = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HelpPeach)
    ) {

        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = HelpBrown
                )
            }

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Help & Support",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = HelpBrown
                )

                Text(
                    text = "We're here to help you",
                    color = HelpMutedBrown,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Icon(
                imageVector = Icons.Outlined.HelpOutline,
                contentDescription = null,
                tint = HelpOrange,
                modifier = Modifier.size(28.dp)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // Welcome card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = HelpOrange
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Need assistance?",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Text(
                        text = "Find answers to common questions " +
                                "or contact the canteen staff.",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            // FAQs
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Frequently Asked Questions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = HelpBrown
                )

                faqItems.forEachIndexed { index, faq ->

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = HelpCream
                        ),
                        elevation = CardDefaults.cardElevation(
                            defaultElevation = 1.dp
                        )
                    ) {
                        Column {

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        expandedFAQ =
                                            if (expandedFAQ == index)
                                                -1
                                            else
                                                index
                                    }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.HelpOutline,
                                    contentDescription = null,
                                    tint = HelpOrange,
                                    modifier = Modifier.size(22.dp)
                                )

                                Spacer(
                                    modifier = Modifier.width(10.dp)
                                )

                                Text(
                                    text = faq.question,
                                    modifier = Modifier.weight(1f),
                                    color = HelpBrown,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodyMedium
                                )

                                Icon(
                                    imageVector = Icons.Outlined.ExpandMore,
                                    contentDescription = "Expand",
                                    tint = HelpMutedBrown
                                )
                            }

                            if (expandedFAQ == index) {
                                HorizontalDivider(
                                    color = HelpLightPeach
                                )

                                Text(
                                    text = faq.answer,
                                    modifier = Modifier.padding(14.dp),
                                    color = HelpMutedBrown,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }

            // Contact support
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Contact Support",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = HelpBrown
                )

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = HelpCream
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .background(
                                        HelpLightPeach,
                                        RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Email,
                                    contentDescription = null,
                                    tint = HelpOrange
                                )
                            }

                            Spacer(
                                modifier = Modifier.width(12.dp)
                            )

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Email Support",
                                    color = HelpBrown,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Text(
                                    text = "Send us your concern",
                                    color = HelpMutedBrown,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            TextButton(
                                onClick = onContactEmail
                            ) {
                                Text(
                                    text = "Contact",
                                    color = HelpOrange
                                )
                            }
                        }

                        HorizontalDivider(
                            color = HelpLightPeach
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .background(
                                        HelpLightPeach,
                                        RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Phone,
                                    contentDescription = null,
                                    tint = HelpOrange
                                )
                            }

                            Spacer(
                                modifier = Modifier.width(12.dp)
                            )

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Canteen Staff",
                                    color = HelpBrown,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Text(
                                    text = "Ask for assistance",
                                    color = HelpMutedBrown,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            TextButton(
                                onClick = onContactPhone
                            ) {
                                Text(
                                    text = "Contact",
                                    color = HelpOrange
                                )
                            }
                        }
                    }
                }
            }

            // Report a problem
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onReportProblem),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = HelpCream
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ReportProblem,
                        contentDescription = null,
                        tint = HelpOrange,
                        modifier = Modifier.size(26.dp)
                    )

                    Spacer(
                        modifier = Modifier.width(12.dp)
                    )

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Report a Problem",
                            color = HelpBrown,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            text = "Let us know if something isn't working.",
                            color = HelpMutedBrown,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // Footer
            Text(
                text = "CanteenGo • Help Center",
                modifier = Modifier.fillMaxWidth(),
                color = HelpMutedBrown,
                style = MaterialTheme.typography.bodySmall,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HelpSupportScreenPreview() {
    CanteenGoTheme {
        HelpSupportScreen()
    }
}
