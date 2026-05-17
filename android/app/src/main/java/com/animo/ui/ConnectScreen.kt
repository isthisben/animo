package com.animo.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animo.ui.components.*
import com.animo.ui.theme.LocalAnimoTokens
import com.polar.sdk.api.model.PolarDeviceInfo

@Composable
fun ConnectScreen(
    discoveredDevices: List<PolarDeviceInfo>,
    isScanning: Boolean,
    manualDeviceId: String,
    onManualIdChange: (String) -> Unit,
    onScanClick: () -> Unit,
    onStopScan: () -> Unit,
    onDeviceClick: (String) -> Unit,
    onManualConnect: () -> Unit,
    onSkip: (() -> Unit)? = null,
    onTryDemo: (() -> Unit)? = null,
) {
    val t = LocalAnimoTokens.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(t.bgWarm)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(32.dp))

        // Flame as the hero, not an icon
        Flame(score = 78, sizeDp = 180.dp)

        Spacer(Modifier.height(16.dp))

        Text(
            "animo",
            color = t.emberDeep,
            fontSize = 40.sp,
            fontStyle = FontStyle.Italic,
            fontFamily = t.fontDisplay,
            fontWeight = FontWeight.Medium,
            letterSpacing = (-1).sp,
        )
        Text(
            "Don't let it burn out.",
            color = t.inkSoft,
            fontSize = 14.sp,
            fontFamily = t.fontSans,
            modifier = Modifier.padding(top = 4.dp),
        )

        Spacer(Modifier.height(36.dp))

        MonoLabel(
            "Pair your PPG sensor",
            modifier = Modifier.align(Alignment.Start),
        )

        Spacer(Modifier.height(10.dp))

        // Manual device ID input
        OutlinedTextField(
            value = manualDeviceId,
            onValueChange = onManualIdChange,
            label = { Text("Device ID (printed on sensor)") },
            placeholder = { Text("e.g. A0B1C2D3") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                imeAction = ImeAction.Go,
            ),
            keyboardActions = KeyboardActions(onGo = { onManualConnect() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = t.emberDeep,
                unfocusedBorderColor = t.hairline,
                focusedLabelColor = t.emberDeep,
                cursorColor = t.emberDeep,
                focusedTextColor = t.ink,
                unfocusedTextColor = t.ink,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(12.dp))

        AnimoButton(
            text = "Connect",
            onClick = onManualConnect,
            variant = BtnVariant.PRIMARY,
            enabled = manualDeviceId.length >= 6,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(20.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = t.hairline)
            Text(
                " or scan nearby ",
                color = t.inkSoft,
                fontSize = 11.sp,
                fontFamily = t.fontMono,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = t.hairline)
        }

        Spacer(Modifier.height(16.dp))

        AnimoButton(
            text = if (isScanning) "Scanning…" else "Scan for devices",
            onClick = { if (isScanning) onStopScan() else onScanClick() },
            variant = BtnVariant.SECONDARY,
            modifier = Modifier.fillMaxWidth(),
        )

        AnimatedVisibility(visible = discoveredDevices.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(discoveredDevices) { device ->
                    DeviceCard(device = device, onClick = { onDeviceClick(device.deviceId) })
                }
            }
        }

        if (isScanning && discoveredDevices.isEmpty()) {
            Spacer(Modifier.height(24.dp))
            CircularProgressIndicator(
                color = t.emberDeep,
                strokeWidth = 2.dp,
                modifier = Modifier.size(24.dp),
            )
            Text(
                "looking for Polar sensors…",
                color = t.inkSoft,
                fontSize = 12.sp,
                fontFamily = t.fontSans,
                modifier = Modifier.padding(top = 12.dp),
            )
        }

        if (onSkip != null) {
            Spacer(Modifier.height(28.dp))
            Text(
                "Continue without sensor →",
                color = t.inkSoft,
                fontSize = 13.sp,
                fontFamily = t.fontSans,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clickable(onClick = onSkip)
                    .padding(8.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Use mood logs and breathing exercises offline.",
                color = t.inkSoft,
                fontSize = 11.sp,
                fontFamily = t.fontMono,
            )
        }

        if (onTryDemo != null) {
            Spacer(Modifier.height(20.dp))
            Text(
                "Try demo →",
                color = t.emberDeep,
                fontSize = 13.sp,
                fontFamily = t.fontSans,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clickable(onClick = onTryDemo)
                    .padding(8.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Preview every screen with sample readings.",
                color = t.inkSoft,
                fontSize = 11.sp,
                fontFamily = t.fontMono,
            )
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun DeviceCard(device: PolarDeviceInfo, onClick: () -> Unit) {
    val t = LocalAnimoTokens.current
    AnimoCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            MiniFlame(score = 70, sizeDp = 28.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    device.name.ifBlank { "Polar Sensor" },
                    color = t.ink,
                    fontWeight = FontWeight.Medium,
                    fontFamily = t.fontSans,
                    fontSize = 15.sp,
                )
                Text(
                    "ID: ${device.deviceId}",
                    color = t.inkSoft,
                    fontSize = 12.sp,
                    fontFamily = t.fontSans,
                )
            }
            Chip(text = "Tap to connect", tone = ChipTone.WARM)
        }
    }
}
