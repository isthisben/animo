package com.animo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animo.ui.components.*
import com.animo.ui.theme.LocalAnimoTokens

/**
 * First-launch name capture. Single field, big primary action, no friction.
 * Stored in DataStore — replaces "Welcome back." with the user's name on
 * Hearth from then on. No real auth — that comes after the demo.
 */
@Composable
fun OnboardingScreen(onContinue: (name: String) -> Unit) {
    val t = LocalAnimoTokens.current
    var name by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) { focus.requestFocus() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(t.bgWarm)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(0.45f))

        Flame(score = 78, sizeDp = 200.dp)

        Spacer(Modifier.height(12.dp))

        Text(
            "animo",
            color = t.emberDeep,
            fontSize = 38.sp,
            fontStyle = FontStyle.Italic,
            fontFamily = t.fontDisplay,
            fontWeight = FontWeight.Medium,
            letterSpacing = (-1).sp,
        )

        Spacer(Modifier.height(36.dp))

        MonoLabel(
            "let's get to know you",
            modifier = Modifier.align(Alignment.Start),
        )
        Spacer(Modifier.height(6.dp))
        DisplayText(
            "What should we call you?",
            fontSize = 28.sp,
            modifier = Modifier.align(Alignment.Start),
        )

        Spacer(Modifier.height(20.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(40) },
            placeholder = { Text("First name") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = { if (name.trim().isNotEmpty()) onContinue(name.trim()) },
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = t.emberDeep,
                unfocusedBorderColor = t.hairline,
                focusedLabelColor = t.emberDeep,
                cursorColor = t.emberDeep,
                focusedTextColor = t.ink,
                unfocusedTextColor = t.ink,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focus),
        )

        Spacer(Modifier.height(12.dp))
        Text(
            "Stays on this device. Animo never sends your name anywhere.",
            color = t.inkSoft,
            fontSize = 12.sp,
            fontFamily = t.fontMono,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(20.dp))

        AnimoButton(
            text = "Continue",
            onClick = { if (name.trim().isNotEmpty()) onContinue(name.trim()) },
            enabled = name.trim().isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.weight(1f))
    }
}
