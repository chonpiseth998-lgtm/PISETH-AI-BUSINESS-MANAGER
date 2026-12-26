package com.piseth.businessmanager.subscription

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val GateNavy = Color(0xFF101827)
private val GateGold = Color(0xFFD6AD55)

@Composable
fun FeatureGateScreen(
    feature: PlanFeature,
    onUpgrade: () -> Unit,
    content: @Composable () -> Unit
) {

    if (FeatureAccessManager.hasFeature(feature)) {

        content()

    } else {

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                ),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 4.dp
                )
            ) {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {

                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = GateGold,
                        modifier = Modifier.size(56.dp)
                    )

                    Text(
                        "Premium Feature",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = GateNavy
                    )

                    Text(
                        "មុខងារនេះមិនទាន់មានក្នុង Subscription Plan បច្ចុប្បន្នរបស់អ្នកទេ។",
                        textAlign = TextAlign.Center,
                        color = Color.DarkGray
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = GateGold
                        )

                        Spacer(Modifier.width(6.dp))

                        Text(
                            "Upgrade your plan to unlock this feature",
                            fontSize = 12.sp,
                            color = GateNavy
                        )
                    }

                    Button(
                        onClick = onUpgrade,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GateNavy
                        )
                    ) {
                        Text("UPGRADE PLAN")
                    }
                }
            }
        }
    }
}
