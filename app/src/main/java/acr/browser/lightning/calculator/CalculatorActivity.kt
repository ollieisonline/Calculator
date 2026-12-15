/*
 * Copyright 2014 A.C.R. Development
 */
package acr.browser.lightning.calculator

import acr.browser.lightning.DefaultBrowserActivity
import acr.browser.lightning.di.injector
import acr.browser.lightning.preference.UserPreferencesDataStore
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import javax.inject.Inject

/**
 * A functional calculator that disguises the browser. Entering the secret PIN
 * code and pressing the equals key unlocks the browser.
 */
class CalculatorActivity : ComponentActivity() {

    @Inject
    internal lateinit var userPreferencesDataStore: UserPreferencesDataStore

    override fun onCreate(savedInstanceState: Bundle?) {
        injector.settingsComponentBuilder()
            .incognitoMode(false)
            .activity(this)
            .build()
            .inject(this)

        super.onCreate(savedInstanceState)

        setContent {
            val darkTheme = isSystemInDarkTheme()
            val context = LocalContext.current
            val colorScheme = when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> if (darkTheme) {
                    dynamicDarkColorScheme(context)
                } else {
                    dynamicLightColorScheme(context)
                }

                darkTheme -> darkColorScheme()
                else -> lightColorScheme()
            }

            MaterialTheme(colorScheme = colorScheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val pinHash by produceState(initialValue = "") {
                        value = userPreferencesDataStore.disguisePinHash.get()
                    }
                    CalculatorScreen(
                        isPinValid = { pin -> PinLock.isPinValid(pin, pinHash) },
                        onUnlock = ::unlock
                    )
                }
            }
        }
    }

    private fun unlock() {
        startActivity(Intent(this, DefaultBrowserActivity::class.java))
        finish()
    }
}

private val OPERATOR_KEYS = listOf("+", "-", "×", "÷")

private val WIDE_LAYOUT_MIN_WIDTH = 600.dp

private val KEY_MAX_SIZE = 84.dp

private val DISPLAY_MIN_HEIGHT = 124.dp

private val KEY_ROWS = listOf(
    listOf("AC", "⌫", "%", "÷"),
    listOf("7", "8", "9", "×"),
    listOf("4", "5", "6", "-"),
    listOf("1", "2", "3", "+"),
    listOf("±", "0", ".", "=")
)

@Composable
private fun CalculatorScreen(
    isPinValid: (String) -> Boolean,
    onUnlock: () -> Unit
) {
    var input by remember { mutableStateOf("") }

    fun append(key: String) {
        when (key) {
            in OPERATOR_KEYS -> {
                input = when {
                    input.isEmpty() -> if (key == "-") key else input
                    input.last() in "+-×÷" -> input.dropLast(1) + key
                    else -> input + key
                }
            }

            "." -> {
                val currentNumber = input.takeLastWhile { it !in "+-×÷%" }
                if (currentNumber.isEmpty()) {
                    input += "0."
                } else if (!currentNumber.contains('.')) {
                    input += key
                }
            }

            else -> input += key
        }
    }

    fun negate() {
        val start = input.length - input.takeLastWhile { it.isDigit() || it == '.' }.length
        input = when {
            input.isEmpty() -> "-"

            start == 0 -> if (input.startsWith("-")) input.drop(1) else "-$input"

            else -> {
                val prev = input[start - 1]
                when {
                    prev == '-' && (start == 1 || input[start - 2] in "+-×÷") -> {
                        val withoutUnary = input.removeRange(start - 1, start)
                        val numberLength = withoutUnary.takeLastWhile { it.isDigit() || it == '.' }.length
                        val operatorIndex = withoutUnary.length - numberLength - 1
                        if (operatorIndex >= 0 && withoutUnary[operatorIndex] == '+') {
                            withoutUnary.removeRange(operatorIndex, operatorIndex + 1)
                        } else {
                            withoutUnary
                        }
                    }

                    prev == '-' -> input.substring(0, start - 1) + "+" + input.substring(start)

                    prev == '+' -> input.substring(0, start - 1) + "-" + input.substring(start)

                    else -> input.substring(0, start) + "-" + input.substring(start)
                }
            }
        }
    }

    fun onEquals() {
        if (input.isNotEmpty() && isPinValid(input)) {
            onUnlock()
            return
        }
        val result = CalculatorEvaluator.evaluate(input)
        if (result != null) {
            input = result
        }
    }

    val onKeyPressed: (String) -> Unit = { key ->
        when (key) {
            "AC" -> input = ""
            "⌫" -> input = input.dropLast(1)
            "±" -> negate()
            "=" -> onEquals()
            else -> append(key)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= WIDE_LAYOUT_MIN_WIDTH
        val keypadWidth = minOf(maxWidth * 0.5f, 372.dp)
        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.BottomStart
                ) {
                    CalculatorDisplay(input)
                }
                Keypad(
                    onKeyPressed = onKeyPressed,
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(keypadWidth),
                    fillHeight = true,
                    keySize = KEY_MAX_SIZE
                )
            }
        } else {
            val contentWidth = minOf(maxWidth, 404.dp) - 32.dp
            val keySize = minOf(
                KEY_MAX_SIZE,
                (contentWidth - 36.dp) / 4f,
                (maxHeight - DISPLAY_MIN_HEIGHT - 16.dp - 32.dp - 88.dp) / 5f
            ).coerceAtLeast(44.dp)
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 404.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = DISPLAY_MIN_HEIGHT),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        CalculatorDisplay(input)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Keypad(
                        onKeyPressed = onKeyPressed,
                        modifier = Modifier.fillMaxWidth(),
                        fillHeight = false,
                        keySize = keySize
                    )
                }
            }
        }
    }
}

@Composable
private fun CalculatorDisplay(input: String) {
    Text(
        text = input.ifEmpty { "0" },
        fontSize = 44.sp,
        fontWeight = FontWeight.Normal,
        textAlign = TextAlign.End,
        maxLines = 2,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun Keypad(
    onKeyPressed: (String) -> Unit,
    modifier: Modifier = Modifier,
    fillHeight: Boolean,
    keySize: Dp
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        KEY_ROWS.forEach { row ->
            Row(
                modifier = when {
                    fillHeight -> Modifier
                        .weight(1f)
                        .fillMaxWidth()
                    else -> Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                },
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                row.forEach { key ->
                    val (container, content) = keyColors(key)
                    Box(
                        modifier = when {
                            fillHeight -> Modifier
                                .weight(1f)
                                .fillMaxHeight()
                            else -> Modifier
                                .weight(1f)
                                .height(keySize)
                        },
                        contentAlignment = Alignment.Center
                    ) {
                        BoxWithConstraints {
                            CalculatorKey(
                                key = key,
                                containerColor = container,
                                contentColor = content,
                                onClick = { onKeyPressed(key) },
                                modifier = Modifier.size(
                                    minOf(maxWidth, maxHeight, keySize)
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalculatorKey(
    key: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(color = containerColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = key,
            fontSize = 24.sp,
            fontWeight = FontWeight.Medium,
            color = contentColor
        )
    }
}

@Composable
private fun keyColors(key: String): Pair<Color, Color> = when (key) {
    "=" -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
    in OPERATOR_KEYS, "AC", "⌫", "%", "±" ->
        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer

    else -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurface
}
