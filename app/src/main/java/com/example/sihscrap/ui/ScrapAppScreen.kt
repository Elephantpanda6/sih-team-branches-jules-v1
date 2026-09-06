package com.example.sihscrap.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun ScrapAppScreen(
    weight: Float,
    category: String,
    rustProgress: Float,
    onConfirm: () -> Unit,
    triggerHaptic: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .padding(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.Black, RoundedCornerShape(16.dp))
                .border(2.dp, Color(0xFF00E676), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = category,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                LinearProgressIndicator(
                    progress = rustProgress,
                    modifier = Modifier
                        .padding(top = 16.dp)
                        .fillMaxWidth(0.6f)
                        .height(8.dp),
                    color = Color.Red,
                    trackColor = Color.DarkGray
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            val categories = listOf("PCB", "Mobile", "Brass", "Copper", "Battery", "Li-Ion")
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.height(160.dp),
                contentPadding = PaddingValues(4.dp)
            ) {
                items(categories.size) { index ->
                    Card(
                        modifier = Modifier
                            .padding(4.dp)
                            .height(70.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.DarkGray)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Text(text = categories[index], color = Color.White)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "${"%.2f".format(weight)} KG",
            color = Color(0xFF00E676),
            fontSize = 48.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        Spacer(modifier = Modifier.height(16.dp))

        HoldToConfirmButton(onConfirm = onConfirm, triggerHaptic = triggerHaptic)
    }
}

@Composable
fun HoldToConfirmButton(onConfirm: () -> Unit, triggerHaptic: () -> Unit) {
    var isPressed by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            progress = 0f
            while (progress < 1f) {
                delay(20)
                progress += 0.01f
            }
            triggerHaptic()
            onConfirm()
            isPressed = false
            progress = 0f
        } else {
            progress = 0f
        }
    }

    val animatedProgress by animateFloatAsState(targetValue = progress)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .background(Color.DarkGray, RoundedCornerShape(40.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        LinearProgressIndicator(
            progress = animatedProgress,
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent, RoundedCornerShape(40.dp)),
            color = Color(0xFF00E676).copy(alpha = 0.5f),
            trackColor = Color.Transparent
        )
        Text(
            text = "Hold 2s to Confirm",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
