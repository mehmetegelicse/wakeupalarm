package com.dailyapps.wakeupalarm.presentation

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun WakeUpSummaryScreen(
    onDismiss: () -> Unit
) {
    val currentTime = remember { Calendar.getInstance() }
    val hour = currentTime.get(Calendar.HOUR_OF_DAY)

    val greeting = when (hour) {
        in 0..11 -> "Günaydın!"
        in 12..17 -> "İyi Günler!"
        else -> "İyi Akşamlar!"
    }

    val emoji = when (hour) {
        in 0..11 -> "☀️"
        in 12..17 -> "🌤️"
        else -> "🌙"
    }

    val motivationalQuotes = listOf(
        "Bugün harika bir gün olacak!",
        "Her yeni gün yeni bir başlangıçtır.",
        "Hedeflerine bir adım daha yakınsın!",
        "Bugün kendine iyi davran.",
        "Başarı, her sabah yeniden başlamakla gelir.",
        "Bugün yapabileceğin en iyi şey, başlamak.",
        "Pozitif düşün, güzel şeyler olacak!",
        "Bugün kendini geliştirmek için bir fırsat.",
        "Her gün bir hediye, bu yüzden ona 'bugün' diyoruz.",
        "Yapabileceğine inan ve yolun yarısını almış olursun."
    )

    val randomQuote = remember { motivationalQuotes.random() }

    // Animation for emoji
    val infiniteTransition = rememberInfiniteTransition(label = "emoji animation")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale animation"
    )

    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    val dateFormat = SimpleDateFormat("d MMMM yyyy, EEEE", Locale.forLanguageTag("tr"))
    val timeString = timeFormat.format(currentTime.time)
    val dateString = dateFormat.format(currentTime.time)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF4A90E2),
                        Color(0xFF50C9C3)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Animated Emoji
            Text(
                text = emoji,
                fontSize = 100.sp,
                modifier = Modifier
                    .scale(scale)
                    .padding(bottom = 24.dp)
            )

            // Greeting
            Text(
                text = greeting,
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // Current Time
            Text(
                text = timeString,
                fontSize = 64.sp,
                fontWeight = FontWeight.Light,
                color = Color.White.copy(alpha = 0.95f),
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Current Date
            Text(
                text = dateString,
                fontSize = 18.sp,
                color = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.padding(bottom = 48.dp)
            )

            // Motivational Quote
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White.copy(alpha = 0.2f)
                )
            ) {
                Text(
                    text = "\"$randomQuote\"",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(24.dp)
                )
            }

            Spacer(modifier = Modifier.height(48.dp))

            // Start Day Button
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 32.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF4A90E2)
                )
            ) {
                Text(
                    text = "Güne Başla",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
