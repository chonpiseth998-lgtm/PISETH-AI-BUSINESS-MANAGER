
package com.piseth.businessmanager

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import kotlinx.coroutines.launch

private val ChatGold = Color(0xFFD6AD55)
private val ChatBackground = Color(0xFF090B10)
private val ChatPanel = Color(0xFF151922)
private val ChatMuted = Color(0xFF9AA3B2)

private data class ChatMessage(
    val text: String,
    val isUser: Boolean
)

@Composable
fun AIChatScreen(
    onBack: () -> Unit = {},
    businessContext: String = ""
) {
    val messages = remember {
        mutableStateListOf<ChatMessage>()
    }

    var input by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ChatBackground)
    ) {

        // HEADER
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ChatPanel)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("‹ Back", color = ChatGold)
            }

            Spacer(Modifier.width(8.dp))

            Column {
                Text(
                    "PISETH AI CHAT",
                    color = ChatGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )

                Text(
                    "AI Business Assistant",
                    color = ChatMuted,
                    fontSize = 12.sp
                )
            }
        }

        // BUSINESS DATA STATUS
        Surface(
            color = ChatPanel,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                text = if (businessContext.isNotBlank()) {
                    "✓ Business data connected"
                } else {
                    "Business data not available"
                },
                color = if (businessContext.isNotBlank()) {
                    ChatGold
                } else {
                    ChatMuted
                },
                fontSize = 12.sp,
                modifier = Modifier.padding(10.dp)
            )
        }

        // CHAT MESSAGES
        if (messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("✦", color = ChatGold, fontSize = 42.sp)

                    Text(
                        "Welcome to PISETH AI",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        "សួរសំណួរអំពីអាជីវកម្មរបស់អ្នក",
                        color = ChatMuted
                    )

                    Text(
                        "AI អាចប្រើទិន្នន័យអាជីវកម្មរបស់អ្នក",
                        color = ChatMuted,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages) { message ->

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (message.isUser) {
                            Arrangement.End
                        } else {
                            Arrangement.Start
                        }
                    ) {
                        Surface(
                            color = if (message.isUser) {
                                Color(0xFF44371F)
                            } else {
                                ChatPanel
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.widthIn(max = 310.dp)
                        ) {
                            Text(
                                text = message.text,
                                color = Color.White,
                                fontSize = 14.sp,
                                lineHeight = 22.sp,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                if (isSending) {
                    item {
                        Text(
                            "PISETH AI កំពុងឆ្លើយ...",
                            color = ChatGold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        if (errorMessage.isNotBlank()) {
            Text(
                text = errorMessage,
                color = Color(0xFFFF7777),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // INPUT
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ChatPanel)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        "សរសេរសំណួររបស់អ្នក...",
                        color = ChatMuted
                    )
                },
                enabled = !isSending,
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = ChatGold,
                    unfocusedBorderColor = ChatMuted,
                    cursorColor = ChatGold,
                    focusedContainerColor = ChatBackground,
                    unfocusedContainerColor = ChatBackground
                ),
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Send
                )
            )

            Spacer(Modifier.width(8.dp))

            Button(
                onClick = {
                    val question = input.trim()

                    if (question.isNotEmpty() && !isSending) {
                        input = ""
                        errorMessage = ""

                        messages.add(
                            ChatMessage(question, true)
                        )

                        isSending = true
                        keyboard?.hide()

                        scope.launch {
                            try {
                                val answer = AIChatApi.sendMessage(
                                    message = question,
                                    language = "km",
                                    businessContext = businessContext
                                )

                                messages.add(
                                    ChatMessage(answer, false)
                                )
                            } catch (e: Exception) {
                                errorMessage = e.message
                                    ?: "Unable to connect to AI."

                                messages.add(
                                    ChatMessage(
                                        "សូមអភ័យទោស។ មិនអាចទទួលចម្លើយពី AI បានទេ។ សូមព្យាយាមម្ដងទៀត។",
                                        false
                                    )
                                )
                            } finally {
                                isSending = false
                            }
                        }
                    }
                },
                enabled = input.isNotBlank() && !isSending,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChatGold,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Send", fontWeight = FontWeight.Bold)
            }
        }
    }
}
