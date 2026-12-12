package com.example.nhoms8.feature.bank

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.nhoms8.algorithm.FintechAlgorithm
import com.example.nhoms8.core.designsystem.GlassCard
import com.example.nhoms8.core.designsystem.GradientCard
import com.example.nhoms8.core.designsystem.OrganicBackground
import com.example.nhoms8.core.designsystem.SpendlyButton
import com.example.nhoms8.core.designsystem.SpendlyButtonStyle
import com.example.nhoms8.data.bank.MockBankAccount
import com.example.nhoms8.data.bank.MockBankRepository
import com.example.nhoms8.domain.model.SpendlyGroup
import com.example.nhoms8.feature.groups.qr.QrImageExporter
import com.example.nhoms8.ui.theme.SpendlyShapeTokens
import com.example.nhoms8.ui.theme.spendlyColors
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@Composable
fun FundQrReceiveScreen(
    group: SpendlyGroup?,
    mockBankRepository: MockBankRepository,
    onBackClicked: () -> Unit,
    onPaymentConfirmed: (amountVnd: Long, note: String, transactionId: String, onDone: () -> Unit, onError: (String) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = MaterialTheme.spendlyColors
    val hazeState = rememberHazeState()
    val scope = rememberCoroutineScope()

    val fundAccount = group?.fundBankAccountNumber?.ifBlank { MockBankRepository.DEFAULT_FUND_ACCOUNT }
        ?: MockBankRepository.DEFAULT_FUND_ACCOUNT
    val storeName = group?.name?.ifBlank { "Quỹ Chi Tiêu Nhóm 08" } ?: "Quỹ Chi Tiêu Nhóm 08"

    var fundBankAccount by remember { mutableStateOf<MockBankAccount?>(null) }
    var isLoadingAccount by remember { mutableStateOf(false) }

    var amountDigits by rememberSaveable { mutableStateOf("200000") }
    var noteInput by rememberSaveable { mutableStateOf("Đóng quỹ nhóm") }
    var orderId by rememberSaveable { mutableStateOf("FUND_${System.currentTimeMillis()}") }

    var isCheckingOrder by remember { mutableStateOf(false) }
    var isSavingQr by remember { mutableStateOf(false) }
    var isSharingQr by remember { mutableStateOf(false) }
    var confirmedTxId by rememberSaveable { mutableStateOf<String?>(null) }
    var feedbackMessage by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    val amountVnd = amountDigits.toLongOrNull() ?: 0L
    val equivalentTokens = MockBankRepository.vndToTokens(amountVnd)
    val qrJson = remember(orderId, amountVnd, fundAccount, storeName) {
        if (amountVnd > 0L) {
            MockBankRepository.buildFundQrJson(
                orderId = orderId,
                amountVnd = amountVnd,
                toAccount = fundAccount,
                storeName = storeName
            )
        } else {
            ""
        }
    }
    val qrBitmap = remember(qrJson) {
        if (qrJson.isNotBlank()) {
            QrImageExporter.createQrAndroidBitmap(content = qrJson, sizePx = 640)
        } else {
            null
        }
    }

    fun refreshFundBalance() {
        scope.launch {
            isLoadingAccount = true
            mockBankRepository.getAccount(fundAccount)
                .onSuccess { fundBankAccount = it }
                .onFailure { err ->
                    feedbackMessage = (err.message ?: "Không thể tải số dư tài khoản quỹ $fundAccount") to false
                }
            isLoadingAccount = false
        }
    }

    LaunchedEffect(fundAccount) {
        mockBankRepository.init(context)
        refreshFundBalance()
    }

    fun generateNewQrCode() {
        orderId = "FUND_${System.currentTimeMillis()}"
        confirmedTxId = null
        feedbackMessage = "Đã tạo mã QR nhận quỹ mới: $orderId" to true
    }

    OrganicBackground(
        modifier = modifier.fillMaxSize(),
        hazeState = hazeState
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BankTopBar(
                title = "QR Nộp Quỹ Chung",
                subtitle = storeName,
                onBackClicked = onBackClicked
            )

            // Thong tin tai khoan Quy chung tren MockBank
            GradientCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Tài khoản Quỹ chung MockBank",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }

                    IconButton(
                        onClick = { refreshFundBalance() },
                        enabled = !isLoadingAccount,
                        modifier = Modifier.size(32.dp)
                    ) {
                        if (isLoadingAccount) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Làm mới số dư quỹ",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = fundAccount,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                val ownerDisplay = fundBankAccount?.ownerName?.ifBlank { storeName } ?: storeName
                Text(
                    text = ownerDisplay,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )

                Spacer(modifier = Modifier.height(10.dp))

                val balanceText = fundBankAccount?.let { acc ->
                    "${formatMockBankTokens(acc.tokenBalance)} Token · ${FintechAlgorithm.formatVnd(acc.vndBalance)}"
                } ?: if (isLoadingAccount) "Đang tải số dư..." else "Chưa kết nối MockBank"

                Text(
                    text = "Số dư thực tế: $balanceText",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
            }

            // Form nhap so tien & ghi chu nop quy
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                hazeState = hazeState,
                contentPadding = PaddingValues(16.dp)
            ) {
                Text(
                    text = "Thông tin khoản nộp quỹ",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = amountDigits,
                    onValueChange = { raw ->
                        val digitsOnly = raw.filter { it.isDigit() }.take(12)
                        amountDigits = digitsOnly
                        confirmedTxId = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Số tiền nộp quỹ (VND)") },
                    placeholder = { Text("Ví dụ: 200000") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Payments,
                            contentDescription = null,
                            tint = colors.deepLavender
                        )
                    },
                    suffix = {
                        Text(
                            text = "đ",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.deepLavender
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    shape = SpendlyShapeTokens.CardSmall,
                    colors = bankFieldColors()
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Quick chips goi y so tien
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(50_000L, 100_000L, 200_000L, 500_000L, 1_000_000L).forEach { preset ->
                        val selected = amountVnd == preset
                        Box(
                            modifier = Modifier
                                .clip(SpendlyShapeTokens.Pill)
                                .background(if (selected) colors.lavenderContainer else colors.surface.copy(alpha = 0.65f))
                                .border(
                                    width = 1.dp,
                                    color = if (selected) colors.primaryLavender else colors.divider,
                                    shape = SpendlyShapeTokens.Pill
                                )
                                .clickable {
                                    amountDigits = preset.toString()
                                    confirmedTxId = null
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = FintechAlgorithm.formatVnd(preset),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) colors.deepLavender else colors.textPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SpendlyShapeTokens.CardSmall)
                        .background(colors.lavenderContainer.copy(alpha = if (colors.isDark) 0.25f else 0.55f))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Token tương đương: ${formatMockBankTokens(equivalentTokens)} Token (1 Token = 10 đ)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.deepLavender
                        )
                        Text(
                            text = "Bằng chữ: ${FintechAlgorithm.convertNumberToWords(amountVnd)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Ghi chú nộp quỹ") },
                    placeholder = { Text("Ví dụ: Đóng quỹ ăn trưa tháng 12") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Notes,
                            contentDescription = null,
                            tint = colors.deepLavender
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    shape = SpendlyShapeTokens.CardSmall,
                    colors = bankFieldColors()
                )
            }

            feedbackMessage?.let { (message, isSuccess) ->
                BankStatusBanner(message = message, isSuccess = isSuccess)
            }

            // Ma QR nhan tien
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                hazeState = hazeState,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Quét mã bằng ứng dụng MockBank",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    if (qrBitmap != null && amountVnd > 0L) {
                        Box(
                            modifier = Modifier
                                .size(240.dp)
                                .clip(SpendlyShapeTokens.CardMedium)
                                .background(Color.White)
                                .border(1.5.dp, colors.primaryLavender.copy(alpha = 0.35f), SpendlyShapeTokens.CardMedium)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Mã QR nhận tiền quỹ $orderId",
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Text(
                            text = "Mã đơn: $orderId · ${FintechAlgorithm.formatVnd(amountVnd)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.deepLavender,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(220.dp)
                                .clip(SpendlyShapeTokens.CardMedium)
                                .background(colors.surface.copy(alpha = 0.55f))
                                .border(1.dp, colors.divider, SpendlyShapeTokens.CardMedium),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCode2,
                                    contentDescription = null,
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = "Nhập số tiền lớn hơn 0 đ để sinh mã QR",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // Hang nut: Tao ma moi / Luu anh QR / Chia se QR
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpendlyButton(
                            text = "Tạo mã mới",
                            onClick = { generateNewQrCode() },
                            modifier = Modifier.weight(1f),
                            style = SpendlyButtonStyle.SECONDARY_GLASS,
                            enabled = !isCheckingOrder,
                            leadingIcon = Icons.Rounded.Refresh,
                            hazeState = hazeState,
                            height = 44.dp
                        )
                        SpendlyButton(
                            text = "Lưu ảnh QR",
                            onClick = {
                                if (qrJson.isBlank()) {
                                    feedbackMessage = "Vui lòng nhập số tiền hợp lệ trước khi lưu QR" to false
                                    return@SpendlyButton
                                }
                                scope.launch {
                                    isSavingQr = true
                                    saveFundQrToGallery(context, orderId, qrJson)
                                        .onSuccess {
                                            Toast.makeText(context, "Đã lưu ảnh QR vào Thư viện", Toast.LENGTH_SHORT).show()
                                            feedbackMessage = "Đã lưu ảnh QR vào thư viện ảnh" to true
                                        }
                                        .onFailure { err ->
                                            feedbackMessage = (err.message ?: "Không thể lưu ảnh QR") to false
                                        }
                                    isSavingQr = false
                                }
                            },
                            modifier = Modifier.weight(1f),
                            style = SpendlyButtonStyle.OUTLINED,
                            enabled = qrBitmap != null && !isSavingQr && !isSharingQr,
                            isLoading = isSavingQr,
                            leadingIcon = Icons.Rounded.Download,
                            height = 44.dp
                        )
                    }

                    SpendlyButton(
                        text = "Chia sẻ QR",
                        onClick = {
                            if (qrJson.isBlank()) {
                                feedbackMessage = "Vui lòng nhập số tiền hợp lệ trước khi chia sẻ QR" to false
                                return@SpendlyButton
                            }
                            scope.launch {
                                isSharingQr = true
                                createShareableFundQrUri(context, orderId, qrJson)
                                    .onSuccess { uri ->
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "image/png"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "Quét QR để nộp ${FintechAlgorithm.formatVnd(amountVnd)} (${formatMockBankTokens(equivalentTokens)} Token) vào $storeName ($fundAccount) - Mã $orderId"
                                            )
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        runCatching {
                                            context.startActivity(Intent.createChooser(shareIntent, "Chia sẻ ảnh QR nộp quỹ"))
                                        }.onFailure { err ->
                                            feedbackMessage = (err.message ?: "Không tìm thấy ứng dụng chia sẻ") to false
                                        }
                                    }
                                    .onFailure { err ->
                                        feedbackMessage = (err.message ?: "Không thể tạo ảnh QR chia sẻ") to false
                                    }
                                isSharingQr = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        style = SpendlyButtonStyle.OUTLINED,
                        enabled = qrBitmap != null && !isSavingQr && !isSharingQr,
                        isLoading = isSharingQr,
                        leadingIcon = Icons.Rounded.Share,
                        height = 44.dp
                    )

                    if (confirmedTxId != null) {
                        BankStatusBanner(
                            message = "Đã xác nhận nhận tiền & cộng quỹ Spendly! Mã giao dịch: $confirmedTxId",
                            isSuccess = true
                        )
                    }

                    SpendlyButton(
                        text = if (confirmedTxId != null) "Đã ghi nhận giao dịch" else "Kiểm tra đã nhận tiền",
                        onClick = {
                            if (amountVnd <= 0L) {
                                feedbackMessage = "Vui lòng nhập số tiền nộp quỹ lớn hơn 0 đ" to false
                                return@SpendlyButton
                            }
                            scope.launch {
                                isCheckingOrder = true
                                feedbackMessage = null
                                mockBankRepository.checkOrderStatus(orderId)
                                    .onSuccess { status ->
                                        if (status.paid) {
                                            val txId = status.transaction?.transactionId?.ifBlank { orderId } ?: orderId
                                            val resolvedAmount = status.transaction?.vndAmount?.takeIf { it > 0L } ?: amountVnd
                                            onPaymentConfirmed(
                                                resolvedAmount,
                                                noteInput.trim(),
                                                txId,
                                                {
                                                    isCheckingOrder = false
                                                    confirmedTxId = txId
                                                    feedbackMessage = "Đã ghi nhận nộp ${FintechAlgorithm.formatVnd(resolvedAmount)} vào quỹ nhóm!" to true
                                                    refreshFundBalance()
                                                },
                                                { errMsg ->
                                                    isCheckingOrder = false
                                                    feedbackMessage = errMsg to false
                                                }
                                            )
                                        } else {
                                            isCheckingOrder = false
                                            feedbackMessage = "Chưa ghi nhận thanh toán cho mã $orderId. Vui lòng quét QR trên app MockBank rồi kiểm tra lại." to false
                                        }
                                    }
                                    .onFailure { err ->
                                        isCheckingOrder = false
                                        feedbackMessage = (err.message ?: "Không thể kiểm tra trạng thái giao dịch") to false
                                    }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isCheckingOrder && amountVnd > 0L && confirmedTxId == null,
                        isLoading = isCheckingOrder,
                        leadingIcon = Icons.Rounded.CheckCircle
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

private suspend fun saveFundQrToGallery(
    context: Context,
    orderId: String,
    qrJson: String
): Result<Uri> = withContext(Dispatchers.IO) {
    runCatching {
        val bitmap = QrImageExporter.createQrAndroidBitmap(content = qrJson, sizePx = 640)
            ?: error("Không thể tạo ảnh mã QR")
        val safeOrder = orderId.replace(Regex("[^A-Za-z0-9_-]+"), "_").ifBlank { "FUND" }
        val fileName = "Spendly_${safeOrder}_${System.currentTimeMillis()}.png"

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Spendly")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Không thể tạo tệp ảnh trong Thư viện")
                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                            error("Không thể ghi dữ liệu ảnh PNG")
                        }
                    } ?: error("Không thể mở luồng ghi MediaStore")

                    val publishValues = ContentValues().apply {
                        put(MediaStore.Images.Media.IS_PENDING, 0)
                    }
                    resolver.update(uri, publishValues, null, null)
                    uri
                } catch (err: Throwable) {
                    resolver.delete(uri, null, null)
                    throw err
                }
            } else {
                val picturesDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                    ?: File(context.filesDir, "Pictures")
                if (!picturesDir.exists()) picturesDir.mkdirs()
                val outFile = File(picturesDir, fileName)
                FileOutputStream(outFile).use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        error("Không thể ghi dữ liệu ảnh PNG")
                    }
                }
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    outFile
                )
            }
        } finally {
            bitmap.recycle()
        }
    }
}

private suspend fun createShareableFundQrUri(
    context: Context,
    orderId: String,
    qrJson: String
): Result<Uri> = withContext(Dispatchers.IO) {
    runCatching {
        val bitmap = QrImageExporter.createQrAndroidBitmap(content = qrJson, sizePx = 640)
            ?: error("Không thể tạo ảnh mã QR")
        val safeOrder = orderId.replace(Regex("[^A-Za-z0-9_-]+"), "_").ifBlank { "FUND" }
        try {
            val qrCacheDir = File(context.cacheDir, "qr_codes").apply {
                if (!exists()) mkdirs()
            }
            val qrFile = File(qrCacheDir, "spendly_fund_${safeOrder}.png")
            FileOutputStream(qrFile).use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    error("Không thể tạo tệp ảnh QR tạm")
                }
            }
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                qrFile
            )
        } finally {
            bitmap.recycle()
        }
    }
}
