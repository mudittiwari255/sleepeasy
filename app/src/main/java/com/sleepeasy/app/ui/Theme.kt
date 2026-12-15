package com.sleepeasy.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Night palette: pure black + dim red. No blue light anywhere. */
object Night {
    val Black = Color(0xFF000000)
    val Surface = Color(0xFF0E0403)
    val Red = Color(0xFFB5443A)
    val RedDim = Color(0xFF7A2E27)
    val RedFaint = Color(0xFF3A1512)
}

private val colors = darkColorScheme(
    primary = Night.Red,
    onPrimary = Night.Black,
    primaryContainer = Night.RedFaint,
    onPrimaryContainer = Night.Red,
    secondary = Night.RedDim,
    onSecondary = Night.Black,
    secondaryContainer = Night.RedFaint,
    onSecondaryContainer = Night.Red,
    tertiary = Night.RedDim,
    background = Night.Black,
    onBackground = Night.Red,
    surface = Night.Black,
    onSurface = Night.Red,
    surfaceVariant = Night.Surface,
    onSurfaceVariant = Night.RedDim,
    surfaceContainer = Night.Surface,
    surfaceContainerHigh = Night.Surface,
    surfaceContainerHighest = Night.Surface,
    surfaceContainerLow = Night.Surface,
    surfaceContainerLowest = Night.Black,
    outline = Night.RedDim,
    outlineVariant = Night.RedFaint,
    error = Night.Red,
)

@Composable
fun SleepTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, content = content)
}

/** Standard screen scaffold: title, back link, scrollable body. */
@Composable
fun Screen(
    title: String,
    onBack: (() -> Unit)?,
    scroll: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val base = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .imePadding()
        .padding(horizontal = 24.dp)
    Column(if (scroll) base.verticalScroll(rememberScrollState()) else base) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) {
                    Text("‹ Back", color = Night.RedDim, fontSize = 16.sp)
                }
            }
        }
        Text(
            title,
            fontSize = 28.sp,
            fontWeight = FontWeight.Light,
            color = Night.Red,
        )
        Spacer(Modifier.height(20.dp))
        content()
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
fun BigButton(
    label: String,
    sub: String? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Night.RedFaint),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Night.Surface,
            contentColor = Night.Red,
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.Center) {
            Text(label, fontSize = 18.sp, color = Night.Red)
            if (sub != null) {
                Text(sub, fontSize = 13.sp, color = Night.RedDim)
            }
        }
    }
}

@Composable
fun Body(text: String, modifier: Modifier = Modifier) {
    Text(text, color = Night.RedDim, fontSize = 15.sp, lineHeight = 22.sp, modifier = modifier)
}

@Composable
fun Label(text: String) {
    Text(text, color = Night.Red, fontSize = 16.sp, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
}
