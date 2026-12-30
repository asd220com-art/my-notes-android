package com.mynotes.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mynotes.app.data.prefs.PinHasher
import com.mynotes.app.ui.theme.LocalAppPalette
import com.mynotes.app.ui.theme.appStrings

enum class PinMode {
    UNLOCK,
    CHECK,
    CREATE
}

@Composable
fun PinLockScreen(
    mode: PinMode,
    storedHash: String,
    onSuccess: (newPin: String?) -> Unit,
    onDismiss: (() -> Unit)? = null
) {
    val palette = LocalAppPalette.current
    val s = appStrings()

    var entered by remember { mutableStateOf("") }
    var firstPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf("") }

    val title = when (mode) {
        PinMode.UNLOCK -> s.pinEnter
        PinMode.CHECK -> s.pinOld
        PinMode.CREATE -> if (firstPin.isEmpty()) s.pinNew else s.pinAgain
    }

    fun handleDigit(digit: String) {
        if (entered.length >= 4) return
        errorMsg = ""
        entered += digit
        if (entered.length == 4) {
            when (mode) {
                PinMode.UNLOCK, PinMode.CHECK -> {
                    if (PinHasher.verify(entered, storedHash)) {
                        entered = ""
                        onSuccess(null)
                    } else {
                        entered = ""
                        errorMsg = s.pinWrong
                    }
                }
                PinMode.CREATE -> {
                    if (firstPin.isEmpty()) {
                        firstPin = entered
                        entered = ""
                    } else if (entered == firstPin) {
                        val confirmed = entered
                        entered = ""
                        firstPin = ""
                        onSuccess(confirmed)
                    } else {
                        entered = ""
                        firstPin = ""
                        errorMsg = s.pinMis
                    }
                }
            }
        }
    }

    AmbientScaffoldBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(palette.surface)
                    .border(1.dp, palette.accent.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(30.dp)
                )
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = title,
                color = palette.ink,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(18.dp))

            // 4 dot indicators
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    repeat(4) { idx ->
                        val filled = idx < entered.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(if (filled) palette.accent else palette.bg)
                                .border(
                                    width = 2.dp,
                                    color = if (filled) palette.accent else palette.muted,
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = errorMsg,
                color = palette.danger,
                fontSize = 14.sp,
                modifier = Modifier.height(22.dp)
            )
            Spacer(Modifier.height(16.dp))

            // Keypad always LTR for natural numeric layout
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("c", "0", "b")
                )
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    rows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                            row.forEach { key ->
                                when (key) {
                                    "c" -> {
                                        if (mode != PinMode.UNLOCK && onDismiss != null) {
                                            KeypadButton(onClick = onDismiss) {
                                                Icon(Icons.Rounded.Close, contentDescription = s.cancel, tint = palette.muted)
                                            }
                                        } else {
                                            Spacer(Modifier.size(74.dp))
                                        }
                                    }
                                    "b" -> KeypadButton(onClick = {
                                        if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                    }) {
                                        Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = null, tint = palette.ink)
                                    }
                                    else -> KeypadButton(onClick = { handleDigit(key) }) {
                                        Text(
                                            text = key,
                                            color = palette.ink,
                                            fontSize = 26.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeypadButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val palette = LocalAppPalette.current
    Box(
        modifier = Modifier
            .size(74.dp)
            .clip(CircleShape)
            .background(palette.surface)
            .border(1.dp, palette.line, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
