package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChartConfig
import com.example.data.model.ChartTheme
import com.example.data.model.ChartType
import com.example.ui.PendingWalletAction
import com.example.ui.theme.BearishRed
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.BullishGreen
import com.example.ui.theme.CardDark
import com.example.ui.theme.CardHover
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.InnerDark
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OnBlue
import com.example.ui.theme.OnBullishGreen
import com.example.ui.theme.OnGold
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletConnectBottomSheet(
    currentAddress: String?,
    onDismiss: () -> Unit,
    onConnectAddress: (address: String, isTestnet: Boolean) -> Unit,
    onOpenWalletApp: (String) -> Unit
) {
    var addrInput by remember { mutableStateOf(currentAddress.orEmpty()) }
    var isTestnet by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Connect TON Wallet", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                GhostButton("✕", onClick = onDismiss)
            }

            Text(
                text = "Open your TON wallet app or paste your public TON address (EQ... / UQ...) to sync live on-chain balance, Jettons, and creator admin status.",
                color = TextMuted,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GhostButton(
                    text = "Tonkeeper",
                    onClick = { onOpenWalletApp("https://app.tonkeeper.com/ton-connect") },
                    modifier = Modifier.weight(1f)
                )
                GhostButton(
                    text = "MyTonWallet",
                    onClick = { onOpenWalletApp("https://mytonwallet.io/") },
                    modifier = Modifier.weight(1f)
                )
                GhostButton(
                    text = "TG Wallet",
                    onClick = { onOpenWalletApp("https://t.me/wallet") },
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = addrInput,
                onValueChange = { addrInput = it },
                label = { Text("Public TON Address (EQ... / UQ...)", fontSize = 12.sp) },
                placeholder = { Text("UQA_K6VS...", color = TextMuted, fontSize = 12.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CardDark,
                    unfocusedContainerColor = CardDark,
                    focusedBorderColor = BullishGreen,
                    unfocusedBorderColor = BorderSlate,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wallet_address_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("TON Testnet (-3)", color = TextMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Switch(
                    checked = isTestnet,
                    onCheckedChange = { isTestnet = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = OnBullishGreen, checkedTrackColor = BullishGreen)
                )
            }

            Button(
                onClick = { onConnectAddress(addrInput, isTestnet) },
                colors = ButtonDefaults.buttonColors(containerColor = BullishGreen, contentColor = OnBullishGreen),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("wallet_connect_confirm_button")
            ) {
                Text("Sync TON Wallet", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SlippageBottomSheet(
    currentSlippage: Double,
    onDismiss: () -> Unit,
    onSelectSlippage: (Double) -> Unit
) {
    var customInput by remember { mutableStateOf(currentSlippage.toString()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Slippage", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                GhostButton("✕", onClick = onDismiss)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(0.5, 1.0, 3.0, 5.0).forEach { pct ->
                    val label = if (pct % 1.0 == 0.0) "${pct.toInt()}%" else "$pct%"
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(CardHover)
                            .border(1.dp, BorderSlate, RoundedCornerShape(8.dp))
                            .clickable { onSelectSlippage(pct) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = customInput,
                    onValueChange = { customInput = it },
                    placeholder = { Text("%", color = TextMuted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = InnerDark,
                        unfocusedContainerColor = InnerDark,
                        focusedBorderColor = BullishGreen,
                        unfocusedBorderColor = BorderSlate,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { onSelectSlippage(customInput.toDoubleOrNull() ?: -1.0) },
                    colors = ButtonDefaults.buttonColors(containerColor = BullishGreen, contentColor = OnBullishGreen),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(50.dp)
                ) {
                    Text("Save", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChartEditBottomSheet(
    currentConfig: ChartConfig,
    onDismiss: () -> Unit,
    onApply: (ChartType, ChartTheme, Double?) -> Unit,
    onClearLines: () -> Unit
) {
    var selectedType by remember { mutableStateOf(currentConfig.type) }
    var selectedTheme by remember { mutableStateOf(currentConfig.theme) }
    var targetPriceText by remember { mutableStateOf(currentConfig.targetPrice?.toString().orEmpty()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Edit Chart", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                GhostButton("✕", onClick = onDismiss)
            }

            Text("Chart Type", color = TextMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChartType.entries.forEach { t ->
                    val active = t == selectedType
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) BullishGreen else CardDark)
                            .border(1.dp, if (active) BullishGreen else BorderSlate, RoundedCornerShape(10.dp))
                            .clickable { selectedType = t }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(t.label, color = if (active) OnBullishGreen else TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                }
            }

            Text("Color Theme", color = TextMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChartTheme.entries.forEach { th ->
                    val active = th == selectedTheme
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) BlueAccent else CardDark)
                            .border(1.dp, if (active) BlueAccent else BorderSlate, RoundedCornerShape(10.dp))
                            .clickable { selectedTheme = th }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(th.label, color = if (active) OnBlue else TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                }
            }

            OutlinedTextField(
                value = targetPriceText,
                onValueChange = { targetPriceText = it },
                label = { Text("Target Price Line ($)", fontSize = 12.sp) },
                placeholder = { Text("e.g. 0.005", color = TextMuted) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CardDark,
                    unfocusedContainerColor = CardDark,
                    focusedBorderColor = BullishGreen,
                    unfocusedBorderColor = BorderSlate,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onApply(selectedType, selectedTheme, targetPriceText.toDoubleOrNull()) },
                    colors = ButtonDefaults.buttonColors(containerColor = BullishGreen, contentColor = OnBullishGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Apply", fontWeight = FontWeight.ExtraBold)
                }
                Button(
                    onClick = onClearLines,
                    colors = ButtonDefaults.buttonColors(containerColor = BearishRed, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Clear Lines", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MintMoreBottomSheet(
    onDismiss: () -> Unit,
    onConfirmMint: (Double) -> Unit
) {
    var amtText by remember { mutableStateOf("10000") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Mint Coins", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                GhostButton("✕", onClick = onDismiss)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("1K" to "1000", "10K" to "10000", "100K" to "100000", "1M" to "1000000").forEach { (label, valStr) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(CardHover)
                            .border(1.dp, BorderSlate, RoundedCornerShape(8.dp))
                            .clickable { amtText = valStr }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = amtText,
                    onValueChange = { amtText = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = InnerDark,
                        unfocusedContainerColor = InnerDark,
                        focusedBorderColor = GoldAccent,
                        unfocusedBorderColor = BorderSlate,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { onConfirmMint(amtText.toDoubleOrNull() ?: 0.0) },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = OnGold),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(50.dp)
                ) {
                    Text("Mint", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PendingWalletActionBottomSheet(
    action: PendingWalletAction,
    onOpenInWallet: (String, String) -> Unit,
    onConfirmDone: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(action.title, fontSize = 16.sp, fontWeight = FontWeight.Black, color = TextPrimary)
                GhostButton("✕", onClick = onDismiss)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(InnerDark, RoundedCornerShape(10.dp))
                    .border(1.dp, BorderSlate, RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = action.subtitle,
                    color = TextMuted,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
            }
            Text(
                text = "Route: ${action.deepLinkUrl}",
                color = BlueAccent,
                fontSize = 10.5.sp,
                fontFamily = JetBrainsMono,
                maxLines = 2
            )
            Button(
                onClick = { onOpenInWallet(action.deepLinkUrl, action.fallbackUrl) },
                colors = ButtonDefaults.buttonColors(containerColor = BlueAccent, contentColor = OnBlue),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("tx_open_wallet_button")
            ) {
                Text("Open in TON Wallet / DEX ↗", fontWeight = FontWeight.ExtraBold)
            }
            Button(
                onClick = onConfirmDone,
                colors = ButtonDefaults.buttonColors(containerColor = BullishGreen, contentColor = OnBullishGreen),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("tx_confirm_button")
            ) {
                Text("I Confirmed in Wallet", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
