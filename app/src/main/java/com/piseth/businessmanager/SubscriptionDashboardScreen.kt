package com.piseth.businessmanager

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piseth.businessmanager.subscription.SubscriptionManager

private val SubscriptionNavy = Color(0xFF101827)
private val SubscriptionGold = Color(0xFFD6AD55)
private val SubscriptionGreen = Color(0xFF16865B)

@Composable
fun SubscriptionDashboardScreen(
    onBack: () -> Unit,
    onUpgrade: () -> Unit
) {
    var refreshKey by remember {
        mutableIntStateOf(0)
    }

    val plan = remember(refreshKey) {
        SubscriptionManager.getCurrentPlan()
    }

    val active = remember(refreshKey) {
        SubscriptionManager.isActive()
    }

    val status = remember(refreshKey) {
        SubscriptionManager.getStatus().toString()
    }

    val remainingDays = remember(refreshKey) {
        SubscriptionManager.getRemainingDays()
    }

    val planName = plan.name

    val statusText = when {
        active -> "ACTIVE"
        status.contains("EXPIRED", ignoreCase = true) -> "EXPIRED"
        else -> "FREE / BASIC"
    }

    val statusColor = if (active) {
        SubscriptionGreen
    } else {
        Color(0xFFC44848)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("← Back")
        }

        Text(
            "Subscription Dashboard",
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold,
            color = SubscriptionNavy
        )

        Text(
            "PISETH AI BUSINESS MANAGER",
            color = Color.Gray
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = SubscriptionNavy
            )
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "CURRENT PLAN",
                    color = SubscriptionGold,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    planName,
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold
                )

                HorizontalDivider(
                    color = Color.Gray
                )

                Text(
                    "SUBSCRIPTION STATUS",
                    color = Color.LightGray
                )

                Text(
                    statusText,
                    color = if (active) Color(0xFF69D6A0)
                    else SubscriptionGold,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Subscription Information",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                HorizontalDivider()

                InfoRow("Current Plan", planName)

                InfoRow("Status", statusText)

                InfoRow(
                    "Remaining Days",
                    if (active) remainingDays.toString()
                    else "-"
                )
            }
        }

        Button(
            onClick = { refreshKey++ },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("REFRESH SUBSCRIPTION")
        }

        Button(
            onClick = onUpgrade,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = SubscriptionGold,
                contentColor = SubscriptionNavy
            )
        ) {
            Text(
                "UPGRADE PLAN",
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            color = Color.Gray
        )

        Text(
            value,
            fontWeight = FontWeight.Bold
        )
    }
}
