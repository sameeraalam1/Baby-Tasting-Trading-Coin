package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CoinPool
import com.example.data.model.ReferralUser
import com.example.data.model.SubDestination
import com.example.data.model.UserProfile
import com.example.data.model.WalletState
import com.example.ui.LaunchFormState
import com.example.ui.StockDisplayItem
import com.example.ui.components.CoinAvatar
import com.example.ui.components.CoinCard
import com.example.ui.components.GhostButton
import com.example.ui.components.PillBadge
import com.example.ui.components.PillTone
import com.example.ui.components.StatBox
import com.example.ui.theme.BearishRed
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.BullishGreen
import com.example.ui.theme.CardDark
import com.example.ui.theme.InnerDark
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OnBlue
import com.example.ui.theme.OnBullishGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.util.TonUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LaunchScreen(
    form: LaunchFormState,
    onUpdateForm: ((LaunchFormState) -> LaunchFormState) -> Unit,
    onImagePicked: (android.net.Uri?) -> Unit,
    onSubmitLaunch: () -> Unit
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        onImagePicked(uri)
    }

    val previewModel = form.pickedImageUri.ifBlank { form.imageUrl.trim() }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Surface(
                    color = CardDark,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BullishGreen.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "🚀 Launch TON Coin",
                            color = TextPrimary,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.weight(1f)
                        )
                        PillBadge(text = "MINTABLE", tone = PillTone.GOLD)
                        PillBadge(text = "0% TAX", tone = PillTone.GREEN)
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LabeledInput(
                        label = "Coin Name *",
                        value = form.name,
                        onValueChange = { v -> onUpdateForm { it.copy(name = v.take(32)) } },
                        placeholder = "e.g. Baby Ton",
                        modifier = Modifier.weight(1f).testTag("launch_name_input")
                    )
                    LabeledInput(
                        label = "Symbol *",
                        value = form.symbol,
                        onValueChange = { v -> onUpdateForm { it.copy(symbol = v.uppercase().take(10)) } },
                        placeholder = "e.g. BTON",
                        capitalization = KeyboardCapitalization.Characters,
                        modifier = Modifier.weight(1f).testTag("launch_symbol_input")
                    )
                }
            }

            item {
                LabeledInput(
                    label = "Description *",
                    value = form.description,
                    onValueChange = { v -> onUpdateForm { it.copy(description = v) } },
                    placeholder = "Coin description...",
                    singleLine = false,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("launch_desc_input")
                )
            }

            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Coin Image *",
                        color = TextMuted,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (previewModel.isNotBlank()) {
                            AsyncImage(
                                model = previewModel,
                                contentDescription = "Coin preview logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(InnerDark)
                                    .border(1.dp, BorderSlate, RoundedCornerShape(11.dp))
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GhostButton(
                                text = when {
                                    form.isUploadingImage -> "⏳ Generating URL..."
                                    form.pickedImageUri.isNotBlank() -> "📷 Change Photo"
                                    else -> "📷 Pick Image"
                                },
                                onClick = {
                                    if (!form.isUploadingImage) {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("launch_pick_image_button")
                            )
                            OutlinedTextField(
                                value = form.imageUrl,
                                onValueChange = { v ->
                                    onUpdateForm {
                                        it.copy(
                                            imageUrl = v,
                                            pickedImageUri = if (v.isNotBlank() && v != it.uploadedGitHubUrl) "" else it.pickedImageUri,
                                            imageUploadError = ""
                                        )
                                    }
                                },
                                placeholder = { Text("https://...", color = TextMuted, fontSize = 13.sp) },
                                singleLine = true,
                                colors = fieldColors(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().testTag("launch_image_url_input")
                            )
                        }
                    }
                    if (form.isUploadingImage || form.imageUploadStatus.isNotBlank() || form.imageUploadError.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        val statusColor = when {
                            form.imageUploadError.isNotBlank() -> BearishRed
                            form.imageUploadStatus.isNotBlank() -> BullishGreen
                            else -> BlueAccent
                        }
                        val statusMsg = when {
                            form.isUploadingImage -> "⏳ Uploading photo & creating public HTTPS image URL..."
                            form.imageUploadError.isNotBlank() -> "⚠️ Auto URL upload failed (${form.imageUploadError}) — paste an HTTPS URL or tap Pick Image again."
                            else -> "✅ Image URL auto-generated! It will display everywhere after launch."
                        }
                        Text(
                            text = statusMsg,
                            color = statusColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 14.sp
                        )
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Social Links",
                            color = TextMuted,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        GhostButton(
                            text = "+ Link",
                            onClick = {
                                onUpdateForm { st ->
                                    st.copy(
                                        extraLinks = st.extraLinks + com.example.data.model.SocialLink("", "")
                                    )
                                }
                            },
                            modifier = Modifier.testTag("launch_add_link_button")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LabeledInput(
                            label = "Telegram",
                            value = form.telegramLink,
                            onValueChange = { v -> onUpdateForm { it.copy(telegramLink = v) } },
                            placeholder = "https://t.me/...",
                            modifier = Modifier.weight(1f)
                        )
                        LabeledInput(
                            label = "X",
                            value = form.xLink,
                            onValueChange = { v -> onUpdateForm { it.copy(xLink = v) } },
                            placeholder = "https://x.com/...",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    form.extraLinks.forEachIndexed { idx, link ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = link.label,
                                onValueChange = { newLbl ->
                                    onUpdateForm { st ->
                                        st.copy(
                                            extraLinks = st.extraLinks.mapIndexed { i, item ->
                                                if (i == idx) item.copy(label = newLbl.take(20)) else item
                                            }
                                        )
                                    }
                                },
                                placeholder = { Text("Label", color = TextMuted, fontSize = 12.sp) },
                                singleLine = true,
                                colors = fieldColors(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(0.36f).testTag("launch_extra_link_label_$idx")
                            )
                            OutlinedTextField(
                                value = link.url,
                                onValueChange = { newUrl ->
                                    onUpdateForm { st ->
                                        st.copy(
                                            extraLinks = st.extraLinks.mapIndexed { i, item ->
                                                if (i == idx) item.copy(url = newUrl) else item
                                            }
                                        )
                                    }
                                },
                                placeholder = { Text("https://...", color = TextMuted, fontSize = 12.sp) },
                                singleLine = true,
                                colors = fieldColors(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(0.64f).testTag("launch_extra_link_url_$idx")
                            )
                            GhostButton(
                                text = "✕",
                                onClick = {
                                    onUpdateForm { st ->
                                        st.copy(extraLinks = st.extraLinks.filterIndexed { i, _ -> i != idx })
                                    }
                                },
                                modifier = Modifier.testTag("launch_remove_link_$idx")
                            )
                        }
                    }
                }
            }

            item {
                LabeledInput(
                    label = "Token Address",
                    value = form.tokenAddress,
                    onValueChange = { v -> onUpdateForm { it.copy(tokenAddress = v) } },
                    placeholder = "EQ...",
                    modifier = Modifier.fillMaxWidth().testTag("launch_token_addr_input")
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LabeledInput(
                        label = "Initial Supply (Mint)",
                        value = form.supply,
                        onValueChange = { v -> onUpdateForm { it.copy(supply = v) } },
                        placeholder = "1000000000",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f)
                    )
                    LabeledInput(
                        label = "Decimals",
                        value = form.decimals,
                        onValueChange = { v -> onUpdateForm { it.copy(decimals = v) } },
                        placeholder = "9",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                LabeledInput(
                    label = "Initial Liquidity (TON)",
                    value = form.initialLiquidityTon,
                    onValueChange = { v -> onUpdateForm { it.copy(initialLiquidityTon = v) } },
                    placeholder = "0",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Surface(
                    color = CardDark,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderSlate),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Estimated Cost", color = TextMuted, fontSize = 12.sp)
                        Text(
                            text = form.estimatedCostText,
                            color = BullishGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = onSubmitLaunch,
                    enabled = !form.isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BullishGreen,
                        contentColor = OnBullishGreen
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("launch_submit_button")
                ) {
                    Text(
                        text = form.statusText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    userProfile: UserProfile,
    wallet: WalletState,
    tonUsd: Double,
    onOpenWalletConnect: () -> Unit,
    onDisconnectWallet: () -> Unit,
    onJoinChannel: () -> Unit,
    onOpenSub: (SubDestination) -> Unit
) {
    val isLoss = wallet.coinsProfitUsd <= -0.0001
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Surface(
                    color = CardDark,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderSlate),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            ) {
                                CoinAvatar(
                                    imageUrl = userProfile.photoUrl,
                                    symbol = userProfile.displayName.take(2),
                                    size = 44.dp,
                                    isCircle = true
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = userProfile.displayName,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "@${userProfile.username.ifBlank { "user" }} • ${userProfile.tgId.ifBlank { TonUtils.shortAddress(userProfile.userKey, 5, 4) }}",
                                        color = TextMuted,
                                        fontSize = 11.sp,
                                        fontFamily = JetBrainsMono,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            PillBadge(
                                text = if (wallet.connected) "CONNECTED" else "NOT CONNECTED",
                                tone = if (wallet.connected) PillTone.GREEN else PillTone.RED
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatBox(
                                label = "TON Balance",
                                value = if (wallet.connected) TonUtils.fmtTonBal(wallet.tonBalance) else "0.00 TON",
                                valueColor = BullishGreen,
                                subText = if (wallet.connected) {
                                    String.format(Locale.US, "$%.2f", wallet.tonBalance * tonUsd)
                                } else "$0.00",
                                backgroundColor = InnerDark,
                                modifier = Modifier.weight(1f)
                            )
                            StatBox(
                                label = "Coin Profit",
                                value = if (wallet.connected) TonUtils.fmtProfitUsd(wallet.coinsProfitUsd) else "+$0.00",
                                valueColor = if (wallet.connected && isLoss) BearishRed else BullishGreen,
                                subText = if (wallet.connected) {
                                    String.format(Locale.US, "Coins: $%.2f", wallet.coinsTotalUsd)
                                } else "Coins: $0.00",
                                backgroundColor = InnerDark,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (wallet.connected && !wallet.address.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(InnerDark, RoundedCornerShape(8.dp))
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = wallet.address,
                                    color = TextMuted,
                                    fontSize = 11.sp,
                                    fontFamily = JetBrainsMono
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { if (wallet.connected) onDisconnectWallet() else onOpenWalletConnect() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (wallet.connected) BearishRed else BullishGreen,
                                contentColor = if (wallet.connected) Color.White else OnBullishGreen
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("wallet_action_button")
                        ) {
                            Text(
                                text = if (wallet.connected) "Disconnect Wallet" else "Connect TON Wallet",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MenuTile("📢", "Join Channel", Modifier.weight(1f).testTag("menu_join_channel"), onJoinChannel)
                        MenuTile("🔗", "Refer Link", Modifier.weight(1f).testTag("menu_refer")) {
                            onOpenSub(SubDestination.REFER)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MenuTile("🚀", "Launch Coin", Modifier.weight(1f).testTag("menu_my_launches")) {
                            onOpenSub(SubDestination.MY_LAUNCHES)
                        }
                        MenuTile("📈", "Stock", Modifier.weight(1f).testTag("menu_stock")) {
                            onOpenSub(SubDestination.STOCK)
                        }
                    }
                    MenuTile("🛡️", "Privacy Policy", Modifier.fillMaxWidth().testTag("menu_privacy")) {
                        onOpenSub(SubDestination.PRIVACY)
                    }
                }
            }
        }
    }
}

@Composable
fun MyLaunchesScreen(
    coins: List<CoinPool>,
    onBack: () -> Unit,
    onCoinClick: (CoinPool) -> Unit
) {
    BackHandler(onBack = onBack)
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth()) {
                    GhostButton(text = "← Back", onClick = onBack, modifier = Modifier.testTag("mylaunches_back"))
                }
            }
            if (coins.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No coins launched yet", color = TextMuted, fontSize = 13.sp)
                    }
                }
            } else {
                items(coins, key = { it.tokenAddress }) { coin ->
                    CoinCard(
                        coin = coin,
                        onClick = { onCoinClick(coin) },
                        leftSubtitle = TonUtils.fmtPrice(coin.priceUsd),
                        rightSubtitle = "MCap ${TonUtils.fmtCompact(coin.fdvUsd)}"
                    )
                }
            }
        }
    }
}

@Composable
fun StockScreen(
    items: List<StockDisplayItem>,
    wallet: WalletState,
    onBack: () -> Unit,
    onItemClick: (StockDisplayItem) -> Unit
) {
    BackHandler(onBack = onBack)
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth()) {
                    GhostButton(text = "← Back", onClick = onBack, modifier = Modifier.testTag("stock_back"))
                }
            }
            if (items.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val msg = if (wallet.connected && wallet.lastSyncAt == 0L) {
                            "Syncing wallet stock..."
                        } else {
                            "No coins bought yet"
                        }
                        Text(msg, color = TextMuted, fontSize = 13.sp)
                    }
                }
            } else {
                items(items, key = { it.coin.tokenAddress }) { item ->
                    val ch = item.coin.change24h
                    val up = ch >= 0.0
                    val pLoss = item.profitUsd <= -0.0001
                    CoinCard(
                        coin = item.coin,
                        onClick = { onItemClick(item) },
                        leftSubtitle = if (item.hasHeldBalance && item.heldAmount != null) {
                            String.format(Locale.US, "%s ($%.2f)", TonUtils.fmtUnits(item.heldAmount), item.usdValue)
                        } else {
                            TonUtils.fmtPrice(item.coin.priceUsd)
                        },
                        rightSubtitle = if (item.hasHeldBalance) {
                            String.format(Locale.US, "%s%.1f%%", if (up) "+" else "", ch)
                        } else {
                            "MCap ${TonUtils.fmtCompact(item.coin.fdvUsd)}"
                        },
                        rightTopOverride = if (item.hasHeldBalance) {
                            {
                                Text(
                                    text = TonUtils.fmtProfitUsd(item.profitUsd),
                                    color = if (pLoss) BearishRed else BullishGreen,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.5.sp,
                                    fontFamily = JetBrainsMono
                                )
                            }
                        } else null
                    )
                }
            }
        }
    }
}

@Composable
fun ReferScreen(
    referralLink: String,
    referrals: List<ReferralUser>,
    onBack: () -> Unit,
    onCopyLink: () -> Unit,
    onShareLink: () -> Unit
) {
    BackHandler(onBack = onBack)
    val dateFmt = SimpleDateFormat("M/d/yyyy", Locale.US)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth()) {
                    GhostButton(text = "← Back", onClick = onBack, modifier = Modifier.testTag("refer_back"))
                }
            }
            item {
                Surface(
                    color = CardDark,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderSlate),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "YOUR REFERRAL LINK",
                            color = TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(InnerDark, RoundedCornerShape(10.dp))
                                .border(1.dp, BorderSlate, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = referralLink,
                                color = BlueAccent,
                                fontSize = 12.sp,
                                fontFamily = JetBrainsMono
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onCopyLink,
                                colors = ButtonDefaults.buttonColors(containerColor = BlueAccent, contentColor = OnBlue),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("refer_copy_button")
                            ) {
                                Text("📋 Copy Link", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                            }
                            Button(
                                onClick = onShareLink,
                                colors = ButtonDefaults.buttonColors(containerColor = BullishGreen, contentColor = OnBullishGreen),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("refer_share_button")
                            ) {
                                Text("📤 Share Link", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
            if (referrals.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No referrals yet", color = TextMuted, fontSize = 13.sp)
                    }
                }
            } else {
                items(referrals, key = { it.userKey }) { user ->
                    val meta = listOfNotNull(
                        user.username.takeIf { it.isNotBlank() }?.let { "@$it" },
                        user.id.takeIf { it.isNotBlank() }?.let { "ID: $it" }
                    ).joinToString(" • ").ifBlank { "Joined" }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CardDark, RoundedCornerShape(14.dp))
                            .border(1.dp, BorderSlate, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoinAvatar(
                            imageUrl = user.photoUrl,
                            symbol = user.displayName.take(2),
                            size = 44.dp,
                            isCircle = true
                        )
                        Spacer(modifier = Modifier.width(11.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(user.displayName, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                if (user.joinedAt > 0L) {
                                    PillBadge(text = dateFmt.format(Date(user.joinedAt)), tone = PillTone.GREEN)
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(meta, color = TextMuted, fontSize = 11.5.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth()) {
                    GhostButton(text = "← Back", onClick = onBack, modifier = Modifier.testTag("privacy_back"))
                }
            }
            item {
                Surface(
                    color = CardDark,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderSlate),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "🛡️ ${stringResource(R.string.privacy_title)}",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(InnerDark, RoundedCornerShape(10.dp))
                                .border(1.dp, BorderSlate, RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.privacy_highlight),
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 20.sp
                            )
                        }
                        Text(
                            text = stringResource(R.string.privacy_p1),
                            color = TextMuted,
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                        Text(
                            text = stringResource(R.string.privacy_p2),
                            color = TextMuted,
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuTile(
    icon: String,
    title: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(CardDark)
            .border(1.dp, BorderSlate, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(InnerDark, RoundedCornerShape(10.dp))
                .border(1.dp, BorderSlate, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = icon, fontSize = 16.sp)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun LabeledInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            color = TextMuted,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = TextMuted, fontSize = 13.sp) },
            singleLine = singleLine,
            minLines = minLines,
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                capitalization = capitalization
            ),
            colors = fieldColors(),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = CardDark,
    unfocusedContainerColor = CardDark,
    focusedBorderColor = BullishGreen,
    unfocusedBorderColor = BorderSlate,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary
)
