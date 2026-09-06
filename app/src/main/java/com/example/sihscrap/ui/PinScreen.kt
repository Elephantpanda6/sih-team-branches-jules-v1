package com.example.sihscrap.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PinScreen(
    onPinSuccess: () -> Unit,
    onDuressPin: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    val correctPin = "1234"
    val duressPin = "9999"

    LaunchedEffect(pin) {
        if (pin.length == 4) {
            when (pin) {
                correctPin -> onPinSuccess()
                duressPin -> onDuressPin()
                else -> pin = ""
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.padding(bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            repeat(4) { index ->
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(
                            if (index < pin.length) Color.White else Color.Gray,
                            shape = RoundedCornerShape(12.dp)
                        )
                )
            }
        }

        val pad = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("", "0", "")
        )

        pad.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                row.forEach { digit ->
                    if (digit.isNotEmpty()) {
                        Button(
                            onClick = { if (pin.length < 4) pin += digit },
                            modifier = Modifier.size(80.dp),
                            shape = RoundedCornerShape(40.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)
                        ) {
                            Text(text = digit, fontSize = 24.sp, color = Color.White)
                        }
                    } else {
                        Spacer(modifier = Modifier.size(80.dp))
                    }
                }
            }
        }
    }
}
