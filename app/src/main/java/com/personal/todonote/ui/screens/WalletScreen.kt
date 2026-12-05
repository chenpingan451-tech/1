package com.personal.todonote.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.personal.todonote.R
import com.personal.todonote.data.model.WalletCard
import com.personal.todonote.ui.theme.AccentRed
import com.personal.todonote.ui.theme.AppBackground
import com.personal.todonote.ui.theme.PrimaryBlue
import com.personal.todonote.ui.theme.TextPrimary
import com.personal.todonote.ui.theme.TextSecondary
import com.personal.todonote.util.BarcodeGenerator
import java.io.File

private val WALLET_COLORS = listOf(
    0xFFC0392B,
    0xFF2B4C7E,
    0xFFE67E22,
    0xFF1E7E5A,
    0xFF4F46E5,
    0xFF374151
)

@Composable
fun WalletScreen(
    cards: List<WalletCard>,
    onSaveCard: (WalletCard) -> Unit,
    onSaveImageCard: (title: String, subtitle: String, colorHex: Long, imageUri: Uri) -> Unit,
    onDeleteCard: (WalletCard) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var activeCard by remember { mutableStateOf<WalletCard?>(null) }

    Scaffold(
        containerColor = AppBackground,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = PrimaryBlue,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(Icons.Default.Add, contentDescription = "添加卡片")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Text(
                    text = "卡包",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "向卡包放入取件身份码、核销券或图片，点开直接出示",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }

            if (cards.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            painter = painterResource(R.drawable.ic_wallet),
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("卡包还是空的", fontSize = 16.sp, color = TextSecondary)
                        Text("点击右下角 + 添加二维码、条形码或图片卡片", fontSize = 13.sp, color = TextSecondary)
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 96.dp)
                ) {
                    itemsIndexed(cards, key = { _, card -> card.id }) { index, card ->
                        val isLast = index == cards.lastIndex
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isLast) 156.dp else 108.dp)
                                .offset(y = (-12 * index.coerceAtMost(6)).dp)
                                .clickable { activeCard = card },
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(card.colorHex)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 20.dp, vertical = 18.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = card.title,
                                        color = Color.White,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        painter = painterResource(
                                            when (card.codeType) {
                                                "BARCODE" -> R.drawable.ic_barcode
                                                "IMAGE" -> R.drawable.ic_photo
                                                else -> R.drawable.ic_qr
                                            }
                                        ),
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                if (isLast || card.subtitle.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = card.subtitle.ifBlank {
                                                when (card.codeType) {
                                                    "BARCODE" -> "条形码卡片"
                                                    "IMAGE" -> "图片卡片"
                                                    else -> "二维码卡片"
                                                }
                                            },
                                            color = Color.White.copy(alpha = 0.85f),
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = "点击展开",
                                            color = Color.White.copy(alpha = 0.7f),
                                            fontSize = 12.sp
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

    if (showAddDialog) {
        AddWalletCardDialog(
            onDismiss = { showAddDialog = false },
            onSaveCodeCard = { card ->
                onSaveCard(card)
                showAddDialog = false
            },
            onSaveImageCard = { title, subtitle, colorHex, uri ->
                onSaveImageCard(title, subtitle, colorHex, uri)
                showAddDialog = false
            }
        )
    }

    activeCard?.let { card ->
        WalletCardDetailDialog(
            card = card,
            onDismiss = { activeCard = null },
            onDelete = {
                onDeleteCard(card)
                activeCard = null
            }
        )
    }
}

@Composable
private fun AddWalletCardDialog(
    onDismiss: () -> Unit,
    onSaveCodeCard: (WalletCard) -> Unit,
    onSaveImageCard: (String, String, Long, Uri) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var codeType by remember { mutableStateOf("QR") }
    var codeValue by remember { mutableStateOf("") }
    var selectedColor by remember { mutableLongStateOf(WALLET_COLORS[1]) }
    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) pickedImageUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加卡包卡片") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("卡片名称（如：菜鸟身份码 / 校园卡）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("备注或有效期（选填）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = codeType == "QR",
                        onClick = { codeType = "QR" },
                        label = { Text("二维码") }
                    )
                    FilterChip(
                        selected = codeType == "BARCODE",
                        onClick = { codeType = "BARCODE" },
                        label = { Text("条形码") }
                    )
                    FilterChip(
                        selected = codeType == "IMAGE",
                        onClick = { codeType = "IMAGE" },
                        label = { Text("图片") }
                    )
                }

                if (codeType == "IMAGE") {
                    OutlinedButton(
                        onClick = { imagePicker.launch("image/*") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_photo),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (pickedImageUri == null) "从相册选择卡片图片" else "已选图片（点击更换）")
                    }
                } else {
                    OutlinedTextField(
                        value = codeValue,
                        onValueChange = { codeValue = it },
                        label = { Text(if (codeType == "QR") "二维码文本/卡号" else "条形码数字/字符") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text("卡片配色", fontSize = 13.sp, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WALLET_COLORS.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .then(
                                    if (selectedColor == hex) {
                                        Modifier.border(2.5.dp, TextPrimary, CircleShape)
                                    } else Modifier
                                )
                                .clickable { selectedColor = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (codeType == "IMAGE") {
                        pickedImageUri?.let { uri ->
                            onSaveImageCard(title.trim(), subtitle.trim(), selectedColor, uri)
                        }
                    } else {
                        onSaveCodeCard(
                            WalletCard(
                                title = title.trim(),
                                subtitle = subtitle.trim(),
                                codeType = codeType,
                                codeValue = codeValue.trim(),
                                colorHex = selectedColor
                            )
                        )
                    }
                },
                enabled = title.isNotBlank() && (
                    (codeType == "IMAGE" && pickedImageUri != null) ||
                        (codeType != "IMAGE" && codeValue.isNotBlank())
                    )
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
private fun WalletCardDetailDialog(
    card: WalletCard,
    onDismiss: () -> Unit,
    onDelete: () -> Unit
) {
    val qrBitmap = remember(card.codeType, card.codeValue) {
        when (card.codeType) {
            "QR" -> BarcodeGenerator.generateQrCode(card.codeValue, 700)
            "BARCODE" -> BarcodeGenerator.generateBarcode(card.codeValue, 840, 280)
            else -> null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(card.title, fontWeight = FontWeight.Bold)
                if (card.subtitle.isNotBlank()) {
                    Text(card.subtitle, fontSize = 13.sp, color = TextSecondary)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (card.codeType) {
                    "IMAGE" -> {
                        AsyncImage(
                            model = File(card.codeValue),
                            contentDescription = card.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                    "BARCODE" -> {
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "条形码",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(card.codeValue, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    }
                    else -> {
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "二维码",
                                modifier = Modifier
                                    .size(230.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(card.codeValue, fontSize = 13.sp, color = TextSecondary)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("关闭") }
        },
        dismissButton = {
            TextButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = AccentRed, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("删除", color = AccentRed)
            }
        }
    )
}
