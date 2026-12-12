package com.example.nhoms8.feature.bank

import android.widget.Toast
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nhoms8.algorithm.FintechAlgorithm
import com.example.nhoms8.core.designsystem.GlassCard
import com.example.nhoms8.core.designsystem.GradientCard
import com.example.nhoms8.core.designsystem.OrganicBackground
import com.example.nhoms8.core.designsystem.SpendlyButton
import com.example.nhoms8.core.designsystem.SpendlyButtonStyle
import com.example.nhoms8.data.bank.MockBankAccount
import com.example.nhoms8.data.bank.MockBankRepository
import com.example.nhoms8.data.bank.MockBankTransaction
import com.example.nhoms8.domain.model.SpendlyUser
import com.example.nhoms8.ui.theme.SpendlyShapeTokens
import com.example.nhoms8.ui.theme.spendlyColors
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import kotlin.math.roundToLong

@Composable
fun LinkBankAccountScreen(
    currentUser: SpendlyUser,
    mockBankRepository: MockBankRepository,
    onBackClicked: () -> Unit,
    onAccountLinked: (accountNumber: String, ownerName: String, onDone: () -> Unit, onError: (String) -> Unit) -> Unit,
    onUnlinkAccount: (onDone: () -> Unit, onError: (String) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = MaterialTheme.spendlyColors
    val hazeState = rememberHazeState()
    val scope = rememberCoroutineScope()

    var currentBaseUrl by remember { mutableStateOf(mockBankRepository.getBaseUrl()) }
    var showServerUrlDialog by rememberSaveable { mutableStateOf(false) }

    var showSwitchForm by rememberSaveable { mutableStateOf(false) }
    var phoneInput by rememberSaveable { mutableStateOf("") }
    var pinInput by rememberSaveable { mutableStateOf("") }
    var pinVisible by rememberSaveable { mutableStateOf(false) }

    var isSubmittingLink by remember { mutableStateOf(false) }
    var isRefreshingAccount by remember { mutableStateOf(false) }
    var isFaucetLoading by remember { mutableStateOf(false) }
    var isUnlinking by remember { mutableStateOf(false) }
    var showUnlinkConfirmDialog by rememberSaveable { mutableStateOf(false) }

    var linkedAccount by remember { mutableStateOf<MockBankAccount?>(null) }
    var transactions by remember { mutableStateOf<List<MockBankTransaction>>(emptyList()) }
    var feedbackMessage by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    fun loadLinkedData(accountNumber: String) {
        if (accountNumber.isBlank()) return
        scope.launch {
            isRefreshingAccount = true
            val accResult = mockBankRepository.getAccount(accountNumber)
            val txResult = mockBankRepository.getTransactions(accountNumber)
            accResult.onSuccess { account ->
                linkedAccount = account
            }.onFailure { err ->
                feedbackMessage = (err.message ?: "Không thể tải thông tin tài khoản MockBank") to false
            }
            txResult.onSuccess { list ->
                transactions = list
            }
            isRefreshingAccount = false
        }
    }

    LaunchedEffect(Unit) {
        mockBankRepository.init(context)
        currentBaseUrl = mockBankRepository.getBaseUrl()
    }

    LaunchedEffect(currentUser.bankAccountNumber) {
        if (currentUser.bankAccountNumber.isNotBlank()) {
            loadLinkedData(currentUser.bankAccountNumber)
        } else {
            linkedAccount = null
            transactions = emptyList()
            showSwitchForm = false
        }
    }

    fun submitLoginAndLink() {
        val cleanPhone = phoneInput.trim()
        val cleanPin = pinInput.trim()
        when {
            cleanPhone.isBlank() -> {
                feedbackMessage = "Vui lòng nhập số điện thoại đăng ký MockBank" to false
                return
            }
            cleanPin.isBlank() -> {
                feedbackMessage = "Vui lòng nhập mã PIN MockBank" to false
                return
            }
        }
        scope.launch {
            isSubmittingLink = true
            feedbackMessage = null
            mockBankRepository.login(cleanPhone, cleanPin)
                .onSuccess { account ->
                    onAccountLinked(
                        account.accountNumber,
                        account.ownerName.ifBlank { currentUser.fullName },
                        {
                            isSubmittingLink = false
                            showSwitchForm = false
                            linkedAccount = account
                            pinInput = ""
                            feedbackMessage = "Đã liên kết tài khoản ${account.accountNumber} (${account.ownerName})" to true
                            loadLinkedData(account.accountNumber)
                        },
                        { errMsg ->
                            isSubmittingLink = false
                            feedbackMessage = errMsg to false
                        }
                    )
                }
                .onFailure { err ->
                    isSubmittingLink = false
                    feedbackMessage = (err.message ?: "Đăng nhập MockBank thất bại") to false
                }
        }
    }

    val isLinkedMode = currentUser.bankAccountNumber.isNotBlank() && !showSwitchForm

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
                title = "Liên kết MockBank",
                subtitle = if (isLinkedMode) {
                    "Tài khoản ${currentUser.bankAccountNumber} đang kết nối"
                } else {
                    "Kết nối tài khoản ngân hàng thử nghiệm qua Ngrok HTTPS"
                },
                onBackClicked = onBackClicked,
                trailingAction = {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.glassContainer.copy(alpha = 0.85f))
                            .border(1.dp, colors.divider, CircleShape)
                            .clickable(role = Role.Button) { showServerUrlDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Cấu hình URL Ngrok HTTPS",
                            tint = colors.deepLavender,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            )

            feedbackMessage?.let { (message, isSuccess) ->
                BankStatusBanner(
                    message = message,
                    isSuccess = isSuccess
                )
            }

            if (isLinkedMode) {
                val activeOwner = linkedAccount?.ownerName?.ifBlank { currentUser.bankOwnerName }
                    ?: currentUser.bankOwnerName.ifBlank { currentUser.fullName }
                val tokenBalance = linkedAccount?.tokenBalance ?: 0.0
                val vndBalance = linkedAccount?.vndBalance ?: MockBankRepository.tokensToVnd(tokenBalance)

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
                                imageVector = Icons.Rounded.AccountBalance,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Tài khoản MockBank đã liên kết",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                        if (isRefreshingAccount) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = currentUser.bankAccountNumber,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Chủ tài khoản: $activeOwner",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SpendlyShapeTokens.CardSmall)
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), SpendlyShapeTokens.CardSmall)
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "SỐ DƯ HIỆN TẠI",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp
                                ),
                                color = Color.White.copy(alpha = 0.80f)
                            )
                            Text(
                                text = if (linkedAccount != null) {
                                    "${formatMockBankTokens(tokenBalance)} Token"
                                } else if (isRefreshingAccount) {
                                    "Đang đồng bộ số dư..."
                                } else {
                                    "-- Token"
                                },
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = if (linkedAccount != null) {
                                    "Quy đổi: ${FintechAlgorithm.formatVnd(vndBalance)} (1 Token = 10 đ)"
                                } else {
                                    "Nhấn Làm mới để đồng bộ số dư MockBank"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }

                // Hang nut thao tac tai khoan da lien ket
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    hazeState = hazeState,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SpendlyButton(
                                text = "Làm mới",
                                onClick = {
                                    feedbackMessage = null
                                    loadLinkedData(currentUser.bankAccountNumber)
                                },
                                modifier = Modifier.weight(1f),
                                style = SpendlyButtonStyle.SECONDARY_GLASS,
                                enabled = !isRefreshingAccount && !isFaucetLoading && !isUnlinking,
                                isLoading = isRefreshingAccount,
                                leadingIcon = Icons.Rounded.Refresh,
                                hazeState = hazeState,
                                height = 46.dp
                            )
                            SpendlyButton(
                                text = "Nạp +50.000 Token",
                                onClick = {
                                    scope.launch {
                                        isFaucetLoading = true
                                        feedbackMessage = null
                                        mockBankRepository.faucet(currentUser.bankAccountNumber, 50000.0)
                                            .onSuccess { newBalance ->
                                                Toast.makeText(
                                                    context,
                                                    "Đã nạp +50.000 Token (Số dư: ${formatMockBankTokens(newBalance)} Token)",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                feedbackMessage = "Nạp thử +50.000 Token thành công!" to true
                                                loadLinkedData(currentUser.bankAccountNumber)
                                            }
                                            .onFailure { err ->
                                                feedbackMessage = (err.message ?: "Nạp Token thất bại") to false
                                            }
                                        isFaucetLoading = false
                                    }
                                },
                                modifier = Modifier.weight(1.25f),
                                style = SpendlyButtonStyle.PRIMARY,
                                enabled = !isFaucetLoading && !isUnlinking,
                                isLoading = isFaucetLoading,
                                leadingIcon = Icons.Rounded.AddCard,
                                height = 46.dp
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SpendlyButton(
                                text = "Đổi tài khoản khác",
                                onClick = {
                                    feedbackMessage = null
                                    showSwitchForm = true
                                },
                                modifier = Modifier.weight(1f),
                                style = SpendlyButtonStyle.OUTLINED,
                                enabled = !isFaucetLoading && !isUnlinking,
                                leadingIcon = Icons.Rounded.SwapHoriz,
                                height = 46.dp
                            )
                            SpendlyButton(
                                text = "Hủy liên kết",
                                onClick = { showUnlinkConfirmDialog = true },
                                modifier = Modifier.weight(1f),
                                style = SpendlyButtonStyle.OUTLINED,
                                enabled = !isFaucetLoading && !isUnlinking,
                                isLoading = isUnlinking,
                                leadingIcon = Icons.Rounded.LinkOff,
                                height = 46.dp
                            )
                        }
                    }
                }

                // Lich su giao dich that qua getTransactions
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    hazeState = hazeState,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Lịch sử giao dịch MockBank",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${transactions.size} giao dịch",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (transactions.isEmpty()) {
                        Text(
                            text = if (isRefreshingAccount) {
                                "Đang tải lịch sử giao dịch..."
                            } else {
                                "Chưa có giao dịch nào trên tài khoản ${currentUser.bankAccountNumber}."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            transactions.forEachIndexed { index, tx ->
                                MockBankTransactionRow(
                                    tx = tx,
                                    currentAccount = currentUser.bankAccountNumber
                                )
                                if (index < transactions.lastIndex) {
                                    HorizontalDivider(
                                        thickness = 0.7.dp,
                                        color = colors.divider.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Form dang nhap & lien ket tai khoan MockBank
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    hazeState = hazeState,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(SpendlyShapeTokens.CardSmall)
                                .background(colors.lavenderContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = colors.deepLavender,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (showSwitchForm) {
                                    "Đổi sang tài khoản MockBank khác"
                                } else {
                                    "Đăng nhập tài khoản MockBank"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Nhập Số điện thoại và Mã PIN tài khoản MockBank bạn đã tạo để đồng bộ vào Spendly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Số điện thoại MockBank") },
                        placeholder = { Text("Ví dụ: 0987654321") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Phone,
                                contentDescription = null,
                                tint = colors.deepLavender
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Next
                        ),
                        shape = SpendlyShapeTokens.CardSmall,
                        colors = bankFieldColors()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Mã PIN") },
                        placeholder = { Text("Nhập mã PIN MockBank") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = colors.deepLavender
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = { pinVisible = !pinVisible }) {
                                Icon(
                                    imageVector = if (pinVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (pinVisible) "Ẩn PIN" else "Hiện PIN",
                                    tint = colors.textMuted
                                )
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (pinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { if (!isSubmittingLink) submitLoginAndLink() }
                        ),
                        shape = SpendlyShapeTokens.CardSmall,
                        colors = bankFieldColors()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    SpendlyButton(
                        text = "Xác nhận liên kết",
                        onClick = { submitLoginAndLink() },
                        modifier = Modifier.fillMaxWidth(),
                        isLoading = isSubmittingLink,
                        enabled = !isSubmittingLink,
                        leadingIcon = Icons.Rounded.Link
                    )

                    if (showSwitchForm && currentUser.bankAccountNumber.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        SpendlyButton(
                            text = "Quay lại tài khoản ${currentUser.bankAccountNumber}",
                            onClick = {
                                showSwitchForm = false
                                feedbackMessage = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            style = SpendlyButtonStyle.OUTLINED,
                            enabled = !isSubmittingLink,
                            height = 46.dp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Máy chủ Ngrok hiện tại: $currentBaseUrl",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showUnlinkConfirmDialog) {
        AlertDialog(
            onDismissRequest = { if (!isUnlinking) showUnlinkConfirmDialog = false },
            title = {
                Text(
                    text = "Hủy liên kết MockBank?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "Tài khoản ${currentUser.bankAccountNumber} sẽ bị gỡ khỏi hồ sơ Spendly của bạn. Bạn có thể liên kết lại bất kỳ lúc nào.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isUnlinking,
                    onClick = {
                        isUnlinking = true
                        onUnlinkAccount(
                            {
                                isUnlinking = false
                                showUnlinkConfirmDialog = false
                                linkedAccount = null
                                transactions = emptyList()
                                feedbackMessage = "Đã hủy liên kết tài khoản MockBank" to true
                            },
                            { errMsg ->
                                isUnlinking = false
                                showUnlinkConfirmDialog = false
                                feedbackMessage = errMsg to false
                            }
                        )
                    }
                ) {
                    Text("Hủy liên kết", color = colors.coralDeep, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isUnlinking,
                    onClick = { showUnlinkConfirmDialog = false }
                ) {
                    Text("Giữ lại")
                }
            }
        )
    }

    if (showServerUrlDialog) {
        NgrokUrlConfigDialog(
            initialUrl = currentBaseUrl,
            mockBankRepository = mockBankRepository,
            onDismiss = { showServerUrlDialog = false },
            onSaveUrl = { newUrl ->
                mockBankRepository.updateBaseUrl(context, newUrl)
                currentBaseUrl = mockBankRepository.getBaseUrl()
                showServerUrlDialog = false
                feedbackMessage = "Đã cập nhật URL Ngrok: $currentBaseUrl" to true
                if (currentUser.bankAccountNumber.isNotBlank()) {
                    loadLinkedData(currentUser.bankAccountNumber)
                }
            }
        )
    }
}

@Composable
private fun NgrokUrlConfigDialog(
    initialUrl: String,
    mockBankRepository: MockBankRepository,
    onDismiss: () -> Unit,
    onSaveUrl: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.spendlyColors
    val scope = rememberCoroutineScope()

    var urlInput by remember(initialUrl) { mutableStateOf(initialUrl) }
    var isTestingHealth by remember { mutableStateOf(false) }
    var healthStatus by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Cấu hình Ngrok HTTPS",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Nhập URL Ngrok HTTPS đang chạy MockBank Server (nếu bạn đổi phiên Ngrok mới).",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("URL Ngrok HTTPS") },
                    placeholder = { Text("https://xxxx.ngrok-free.dev/") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done
                    ),
                    shape = SpendlyShapeTokens.CardSmall,
                    colors = bankFieldColors()
                )

                SpendlyButton(
                    text = "Kiểm tra kết nối (/health)",
                    onClick = {
                        scope.launch {
                            isTestingHealth = true
                            healthStatus = null
                            mockBankRepository.updateBaseUrl(context, urlInput)
                            urlInput = mockBankRepository.getBaseUrl()
                            mockBankRepository.checkHealth()
                                .onSuccess { ok ->
                                    healthStatus = if (ok) {
                                        "Kết nối MockBank qua Ngrok thành công!" to true
                                    } else {
                                        "MockBank phản hồi chưa sẵn sàng" to false
                                    }
                                }
                                .onFailure { err ->
                                    healthStatus = (err.message ?: "Không thể kết nối MockBank") to false
                                }
                            isTestingHealth = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    style = SpendlyButtonStyle.OUTLINED,
                    isLoading = isTestingHealth,
                    enabled = !isTestingHealth,
                    height = 44.dp
                )

                healthStatus?.let { (msg, ok) ->
                    BankStatusBanner(message = msg, isSuccess = ok)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSaveUrl(urlInput) }
            ) {
                Text("Lưu URL", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng")
            }
        }
    )
}

@Composable
private fun MockBankTransactionRow(
    tx: MockBankTransaction,
    currentAccount: String
) {
    val colors = MaterialTheme.spendlyColors
    val isIncoming = tx.toAccount.equals(currentAccount, ignoreCase = true) ||
        tx.type.equals("FAUCET", ignoreCase = true) ||
        tx.type.equals("TOPUP", ignoreCase = true)
    val accentColor = if (isIncoming) colors.mintDeep else colors.coralDeep
    val badgeBg = if (isIncoming) colors.mintContainer else colors.coralContainer

    val typeLabel = when (tx.type.uppercase()) {
        "FAUCET", "TOPUP" -> "Nạp Token thử nghiệm"
        "DISBURSEMENT" -> if (isIncoming) "Nhận giải ngân quỹ" else "Chi giải ngân từ quỹ"
        "PAYMENT", "QR_PAYMENT" -> if (isIncoming) "Nhận thanh toán QR" else "Thanh toán QR"
        "TRANSFER" -> if (isIncoming) "Nhận chuyển khoản" else "Chuyển khoản"
        else -> tx.type.ifBlank { "Giao dịch MockBank" }
    }

    val routeSummary = buildString {
        if (tx.fromAccount.isNotBlank() && tx.toAccount.isNotBlank()) {
            append("${tx.fromAccount} → ${tx.toAccount}")
        } else if (tx.toAccount.isNotBlank()) {
            append("Đến: ${tx.toAccount}")
        } else if (tx.fromAccount.isNotBlank()) {
            append("Từ: ${tx.fromAccount}")
        }
        if (tx.orderId.isNotBlank()) {
            if (isNotEmpty()) append(" · ")
            append(tx.orderId)
        }
    }

    val resolvedVnd = if (tx.vndAmount > 0L) {
        tx.vndAmount
    } else {
        MockBankRepository.tokensToVnd(tx.amountTokens)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isIncoming) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(19.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = typeLabel,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (routeSummary.isNotBlank()) {
                Text(
                    text = routeSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (tx.createdAt.isNotBlank()) {
                Text(
                    text = tx.createdAt,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            val prefix = if (isIncoming) "+" else "-"
            Text(
                text = "$prefix${formatMockBankTokens(tx.amountTokens)} Token",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accentColor
            )
            Text(
                text = "$prefix${FintechAlgorithm.formatVnd(resolvedVnd)}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
        }
    }
}

@Composable
internal fun BankTopBar(
    title: String,
    subtitle: String,
    onBackClicked: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val colors = MaterialTheme.spendlyColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(colors.glassContainer.copy(alpha = 0.85f))
                .border(1.dp, colors.divider, CircleShape)
                .clickable(role = Role.Button, onClick = onBackClicked),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Quay lại",
                tint = colors.textPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        trailingAction?.invoke()
    }
}

@Composable
internal fun BankStatusBanner(
    message: String,
    isSuccess: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.spendlyColors
    val container = if (isSuccess) colors.mintContainer else colors.coralContainer
    val content = if (isSuccess) colors.mintDeep else colors.coralDeep
    val icon: ImageVector = if (isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(SpendlyShapeTokens.CardSmall)
            .background(container)
            .border(1.dp, content.copy(alpha = 0.35f), SpendlyShapeTokens.CardSmall)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = content,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
internal fun bankFieldColors(): TextFieldColors {
    val colors = MaterialTheme.spendlyColors
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.primaryLavender,
        unfocusedBorderColor = colors.divider,
        focusedLabelColor = colors.deepLavender,
        unfocusedLabelColor = colors.textMuted,
        cursorColor = colors.deepLavender,
        focusedContainerColor = colors.surface.copy(alpha = if (colors.isDark) 0.45f else 0.72f),
        unfocusedContainerColor = colors.surface.copy(alpha = if (colors.isDark) 0.30f else 0.55f),
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary
    )
}

internal fun formatMockBankTokens(tokens: Double): String {
    val rounded = (tokens * 100.0).roundToLong() / 100.0
    val pattern = if (rounded % 1.0 == 0.0) "#,##0" else "#,##0.##"
    return DecimalFormat(pattern).format(rounded).replace(',', '.')
}
