package com.example.nhoms8.feature.bank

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import com.example.nhoms8.data.bank.DisburseRecipientInput
import com.example.nhoms8.data.bank.MockBankAccount
import com.example.nhoms8.data.bank.MockBankDisbursementResult
import com.example.nhoms8.data.bank.MockBankRepository
import com.example.nhoms8.domain.model.SpendlyGroup
import com.example.nhoms8.domain.model.SpendlyGroupMember
import com.example.nhoms8.ui.theme.SpendlyShapeTokens
import com.example.nhoms8.ui.theme.spendlyColors
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch

private enum class DisburseSplitMode(val label: String) {
    EQUAL("Chia đều tự động"),
    CUSTOM("Nhập số tiền cụ thể từng người")
}

@Composable
fun FundDisbursementScreen(
    group: SpendlyGroup?,
    members: List<SpendlyGroupMember>,
    groupBalanceVnd: Long,
    mockBankRepository: MockBankRepository,
    prefilledTitle: String = "",
    prefilledTotalAmount: Long = 0L,
    prefilledAmountsByUserId: Map<String, Long> = emptyMap(),
    onBackClicked: () -> Unit,
    onDisbursementCompleted: (
        title: String,
        totalAmountVnd: Long,
        recipientSplits: List<Pair<SpendlyGroupMember, Long>>,
        batchId: String,
        onDone: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = MaterialTheme.spendlyColors
    val hazeState = rememberHazeState()
    val scope = rememberCoroutineScope()

    val fundAccount = group?.fundBankAccountNumber?.ifBlank { MockBankRepository.DEFAULT_FUND_ACCOUNT }
        ?: MockBankRepository.DEFAULT_FUND_ACCOUNT
    val groupDisplayName = group?.name?.ifBlank { "Quỹ Chi Tiêu Nhóm 08" } ?: "Quỹ Chi Tiêu Nhóm 08"

    var fundBankAccount by remember { mutableStateOf<MockBankAccount?>(null) }
    var isLoadingFundAccount by remember { mutableStateOf(false) }

    var titleInput by rememberSaveable(prefilledTitle) {
        mutableStateOf(prefilledTitle.ifBlank { "Giải ngân quỹ nhóm" })
    }
    var splitMode by rememberSaveable(prefilledAmountsByUserId.isNotEmpty()) {
        mutableStateOf(
            if (prefilledAmountsByUserId.isNotEmpty()) DisburseSplitMode.CUSTOM else DisburseSplitMode.EQUAL
        )
    }
    var equalTotalDigits by rememberSaveable(prefilledTotalAmount) {
        mutableStateOf(
            prefilledTotalAmount.takeIf { it > 0L }?.toString().orEmpty()
        )
    }

    val selectedMap = remember { mutableStateMapOf<String, Boolean>() }
    val customAmountDigitsMap = remember { mutableStateMapOf<String, String>() }
    val accountOverrideMap = remember { mutableStateMapOf<String, String>() }
    val editingAccountMap = remember { mutableStateOf(setOf<String>()) }

    LaunchedEffect(members, prefilledAmountsByUserId) {
        val hasPrefilledSplits = prefilledAmountsByUserId.isNotEmpty()
        members.forEach { member ->
            if (!selectedMap.containsKey(member.userId)) {
                selectedMap[member.userId] = if (hasPrefilledSplits) {
                    (prefilledAmountsByUserId[member.userId] ?: 0L) > 0L
                } else {
                    true
                }
            }
            if (!customAmountDigitsMap.containsKey(member.userId)) {
                val preset = prefilledAmountsByUserId[member.userId] ?: 0L
                if (preset > 0L) {
                    customAmountDigitsMap[member.userId] = preset.toString()
                }
            }
            if (!accountOverrideMap.containsKey(member.userId) && member.bankAccountNumber.isNotBlank()) {
                accountOverrideMap[member.userId] = member.bankAccountNumber
            }
        }
    }

    var showConfirmPinDialog by rememberSaveable { mutableStateOf(false) }
    var fundPinInput by rememberSaveable { mutableStateOf(MockBankRepository.DEFAULT_FUND_PIN) }
    var pinVisible by rememberSaveable { mutableStateOf(false) }
    var isDisbursing by remember { mutableStateOf(false) }
    var disbursementResult by remember { mutableStateOf<MockBankDisbursementResult?>(null) }
    var feedbackMessage by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    fun refreshFundAccount() {
        scope.launch {
            isLoadingFundAccount = true
            mockBankRepository.getAccount(fundAccount)
                .onSuccess { fundBankAccount = it }
                .onFailure { err ->
                    feedbackMessage = (err.message ?: "Không thể tải số dư quỹ MockBank") to false
                }
            isLoadingFundAccount = false
        }
    }

    LaunchedEffect(fundAccount) {
        mockBankRepository.init(context)
        refreshFundAccount()
    }

    val selectedMembers = members.filter { selectedMap[it.userId] == true }

    val splitByUserId: Map<String, Long> = remember(
        splitMode,
        equalTotalDigits,
        members,
        selectedMembers.map { it.userId },
        customAmountDigitsMap.toMap()
    ) {
        when (splitMode) {
            DisburseSplitMode.EQUAL -> {
                val totalVnd = equalTotalDigits.toLongOrNull() ?: 0L
                if (selectedMembers.isEmpty() || totalVnd <= 0L) {
                    emptyMap()
                } else {
                    val shares = FintechAlgorithm.calculateEqualSplit(totalVnd, selectedMembers.size)
                    selectedMembers.mapIndexed { index, member ->
                        member.userId to shares.getOrElse(index) { 0L }
                    }.toMap()
                }
            }
            DisburseSplitMode.CUSTOM -> {
                selectedMembers.associate { member ->
                    val amount = customAmountDigitsMap[member.userId]?.toLongOrNull() ?: 0L
                    member.userId to amount
                }
            }
        }
    }

    val computedTotalVnd = remember(splitMode, equalTotalDigits, splitByUserId) {
        when (splitMode) {
            DisburseSplitMode.EQUAL -> equalTotalDigits.toLongOrNull() ?: 0L
            DisburseSplitMode.CUSTOM -> splitByUserId.values.sum()
        }
    }

    val effectiveAccountFor: (SpendlyGroupMember) -> String = { member ->
        accountOverrideMap[member.userId]?.trim()?.takeIf { it.isNotBlank() }
            ?: member.bankAccountNumber.trim()
    }

    val missingAccountMembers = selectedMembers.filter { effectiveAccountFor(it).isBlank() }
    val zeroAmountMembers = selectedMembers.filter { (splitByUserId[it.userId] ?: 0L) <= 0L }
    val mockBankBalanceVnd = fundBankAccount?.vndBalance
    val isInsufficientMockBank = mockBankBalanceVnd != null && computedTotalVnd > mockBankBalanceVnd
    val isInsufficientSpendly = computedTotalVnd > groupBalanceVnd && groupBalanceVnd >= 0L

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
                title = "Giải ngân Quỹ chung",
                subtitle = groupDisplayName,
                onBackClicked = onBackClicked
            )

            // So du kha dung Quy chung (MockBank & Spendly)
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
                            text = "Số dư khả dụng Quỹ chung",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                    IconButton(
                        onClick = { refreshFundAccount() },
                        enabled = !isLoadingFundAccount,
                        modifier = Modifier.size(32.dp)
                    ) {
                        if (isLoadingFundAccount) {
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

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(SpendlyShapeTokens.CardSmall)
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), SpendlyShapeTokens.CardSmall)
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "MockBank ($fundAccount)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = fundBankAccount?.let { "${formatMockBankTokens(it.tokenBalance)} Token" }
                                    ?: if (isLoadingFundAccount) "Đang tải..." else "-- Token",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = fundBankAccount?.let { FintechAlgorithm.formatVnd(it.vndBalance) } ?: "Chưa đồng bộ",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(SpendlyShapeTokens.CardSmall)
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), SpendlyShapeTokens.CardSmall)
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Quỹ Spendly",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = FintechAlgorithm.formatVnd(groupBalanceVnd),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "${formatMockBankTokens(MockBankRepository.vndToTokens(groupBalanceVnd.coerceAtLeast(0L)))} Token",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            // The ket qua thanh cong neu da giai ngan xong
            disbursementResult?.let { result ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    hazeState = hazeState,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(colors.mintContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = colors.mintDeep,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Giải ngân thành công!",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.mintDeep
                            )
                            Text(
                                text = "Mã lô: ${result.batchId}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Đã chuyển ${FintechAlgorithm.formatVnd(result.totalDisbursedVnd)} (${formatMockBankTokens(result.totalDisbursedTokens)} Token) cho ${result.transferCount} thành viên.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Số dư quỹ MockBank còn lại: ${formatMockBankTokens(result.remainingBalanceTokens)} Token",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )

                    if (result.transfers.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = colors.divider.copy(alpha = 0.7f))
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            result.transfers.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${item.recipientName.ifBlank { item.toAccount }} (${item.toAccount})",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.transactionId,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textMuted
                                        )
                                    }
                                    Text(
                                        text = FintechAlgorithm.formatVnd(item.vndAmount),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = colors.mintDeep
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    SpendlyButton(
                        text = "Hoàn tất & Quay lại",
                        onClick = onBackClicked,
                        modifier = Modifier.fillMaxWidth(),
                        style = SpendlyButtonStyle.PRIMARY
                    )
                }
            }

            if (disbursementResult == null) {
                // Thong tin dot giai ngan & che do chia
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    hazeState = hazeState,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Text(
                        text = "Thiết lập đợt giải ngân",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Tiêu đề đợt giải ngân") },
                        placeholder = { Text("Ví dụ: Chia lại tiền dư tiệc cuối tháng") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Title,
                                contentDescription = null,
                                tint = colors.deepLavender
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        shape = SpendlyShapeTokens.CardSmall,
                        colors = bankFieldColors()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Chế độ chia tiền",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DisburseSplitMode.entries.forEach { mode ->
                            val selected = splitMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(SpendlyShapeTokens.CardSmall)
                                    .background(if (selected) colors.lavenderContainer else colors.surface.copy(alpha = 0.6f))
                                    .border(
                                        width = 1.2.dp,
                                        color = if (selected) colors.primaryLavender else colors.divider,
                                        shape = SpendlyShapeTokens.CardSmall
                                    )
                                    .clickable { splitMode = mode }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) colors.deepLavender else colors.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (splitMode == DisburseSplitMode.EQUAL) {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = equalTotalDigits,
                            onValueChange = { raw ->
                                equalTotalDigits = raw.filter { it.isDigit() }.take(12)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Tổng số tiền giải ngân (VND)") },
                            placeholder = { Text("Ví dụ: 500000") },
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
                                imeAction = ImeAction.Done
                            ),
                            shape = SpendlyShapeTokens.CardSmall,
                            colors = bankFieldColors()
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SpendlyShapeTokens.CardSmall)
                            .background(colors.lavenderContainer.copy(alpha = if (colors.isDark) 0.25f else 0.55f))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Tổng giải ngân: ${FintechAlgorithm.formatVnd(computedTotalVnd)} (${formatMockBankTokens(MockBankRepository.vndToTokens(computedTotalVnd))} Token)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.deepLavender
                            )
                            Text(
                                text = "Bằng chữ: ${FintechAlgorithm.convertNumberToWords(computedTotalVnd)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }
                    }
                }

                // Bang danh sach thanh vien nhan giai ngan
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
                            text = "Danh sách thành viên (${selectedMembers.size}/${members.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        val allSelected = members.isNotEmpty() && selectedMembers.size == members.size
                        Text(
                            text = if (allSelected) "Bỏ chọn hết" else "Chọn tất cả",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.deepLavender,
                            modifier = Modifier
                                .clip(SpendlyShapeTokens.Pill)
                                .clickable {
                                    val target = !allSelected
                                    members.forEach { selectedMap[it.userId] = target }
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (members.isEmpty()) {
                        Text(
                            text = "Nhóm chưa có thành viên nào để giải ngân.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            members.forEachIndexed { index, member ->
                                val isChecked = selectedMap[member.userId] == true
                                val effectiveAcc = effectiveAccountFor(member)
                                val splitAmountVnd = splitByUserId[member.userId] ?: 0L
                                val isEditingAccount = member.userId in editingAccountMap.value || member.bankAccountNumber.isBlank()

                                MemberDisbursementRow(
                                    member = member,
                                    isChecked = isChecked,
                                    effectiveAccount = effectiveAcc,
                                    accountInputValue = accountOverrideMap[member.userId].orEmpty(),
                                    isEditingAccount = isEditingAccount,
                                    splitMode = splitMode,
                                    computedAmountVnd = splitAmountVnd,
                                    customAmountDigits = customAmountDigitsMap[member.userId].orEmpty(),
                                    onCheckedChange = { checked ->
                                        selectedMap[member.userId] = checked
                                    },
                                    onAccountInputChange = { newAcc ->
                                        accountOverrideMap[member.userId] = newAcc
                                    },
                                    onToggleEditAccount = {
                                        val currentSet = editingAccountMap.value
                                        editingAccountMap.value = if (member.userId in currentSet) {
                                            currentSet - member.userId
                                        } else {
                                            currentSet + member.userId
                                        }
                                    },
                                    onCustomAmountChange = { digits ->
                                        customAmountDigitsMap[member.userId] = digits
                                    }
                                )

                                if (index < members.lastIndex) {
                                    HorizontalDivider(
                                        thickness = 0.7.dp,
                                        color = colors.divider.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Canh bao thieu Token / chua lien ket TK
                if (isInsufficientMockBank && fundBankAccount != null) {
                    BankStatusBanner(
                        message = "Tài khoản quỹ MockBank ($fundAccount) chỉ còn ${formatMockBankTokens(fundBankAccount!!.tokenBalance)} Token (${FintechAlgorithm.formatVnd(fundBankAccount!!.vndBalance)}), không đủ để giải ngân ${FintechAlgorithm.formatVnd(computedTotalVnd)}.",
                        isSuccess = false
                    )
                } else if (isInsufficientSpendly) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SpendlyShapeTokens.CardSmall)
                            .background(colors.amberContainer)
                            .border(1.dp, colors.amberDeep.copy(alpha = 0.35f), SpendlyShapeTokens.CardSmall)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = colors.amberDeep,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = "Lưu ý: Tổng tiền giải ngân vượt số dư quỹ hiển thị trên Spendly (${FintechAlgorithm.formatVnd(groupBalanceVnd)}).",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.amberDeep,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (missingAccountMembers.isNotEmpty()) {
                    BankStatusBanner(
                        message = "${missingAccountMembers.size} thành viên được chọn chưa có số TK MockBank (${missingAccountMembers.joinToString { it.displayName }}). Vui lòng nhập tạm số TK hoặc bỏ chọn.",
                        isSuccess = false
                    )
                }

                feedbackMessage?.let { (message, isSuccess) ->
                    BankStatusBanner(message = message, isSuccess = isSuccess)
                }

                SpendlyButton(
                    text = "Tiến hành giải ngân",
                    onClick = {
                        when {
                            titleInput.trim().isEmpty() -> {
                                feedbackMessage = "Vui lòng nhập tiêu đề đợt giải ngân" to false
                            }
                            selectedMembers.isEmpty() -> {
                                feedbackMessage = "Vui lòng chọn ít nhất 1 thành viên nhận giải ngân" to false
                            }
                            missingAccountMembers.isNotEmpty() -> {
                                feedbackMessage = "Vui lòng nhập số tài khoản MockBank cho tất cả thành viên được chọn" to false
                            }
                            computedTotalVnd <= 0L || zeroAmountMembers.isNotEmpty() -> {
                                feedbackMessage = "Số tiền giải ngân của từng thành viên được chọn phải lớn hơn 0 đ" to false
                            }
                            isInsufficientMockBank -> {
                                feedbackMessage = "Số dư Token trên tài khoản quỹ MockBank không đủ để giải ngân" to false
                            }
                            else -> {
                                feedbackMessage = null
                                showConfirmPinDialog = true
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isDisbursing && members.isNotEmpty(),
                    isLoading = isDisbursing,
                    leadingIcon = Icons.AutoMirrored.Rounded.Send
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showConfirmPinDialog) {
        AlertDialog(
            onDismissRequest = { if (!isDisbursing) showConfirmPinDialog = false },
            title = {
                Text(
                    text = "Xác nhận giải ngân quỹ",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Giải ngân ${FintechAlgorithm.formatVnd(computedTotalVnd)} (${formatMockBankTokens(MockBankRepository.vndToTokens(computedTotalVnd))} Token) từ $fundAccount cho ${selectedMembers.size} thành viên.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary
                    )

                    OutlinedTextField(
                        value = fundPinInput,
                        onValueChange = { fundPinInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Mã PIN quỹ chung") },
                        placeholder = { Text("Mặc định: ${MockBankRepository.DEFAULT_FUND_PIN}") },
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
                                    contentDescription = if (pinVisible) "Ẩn PIN" else "Hiện PIN"
                                )
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (pinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Done
                        ),
                        shape = SpendlyShapeTokens.CardSmall,
                        colors = bankFieldColors()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isDisbursing,
                    onClick = {
                        val cleanPin = fundPinInput.trim()
                        if (cleanPin.isBlank()) {
                            feedbackMessage = "Mã PIN quỹ chung không được để trống" to false
                            return@TextButton
                        }
                        val recipientSplits = selectedMembers.map { member ->
                            val acc = effectiveAccountFor(member)
                            val updatedMember = if (member.bankAccountNumber.isBlank() && acc.isNotBlank()) {
                                member.copy(bankAccountNumber = acc)
                            } else {
                                member
                            }
                            updatedMember to (splitByUserId[member.userId] ?: 0L)
                        }
                        val disburseInputs = recipientSplits.map { (member, amount) ->
                            DisburseRecipientInput(
                                toAccount = effectiveAccountFor(member),
                                recipientName = member.displayName.ifBlank { member.userId },
                                amountVnd = amount
                            )
                        }
                        val batchId = "BATCH_${System.currentTimeMillis()}"

                        scope.launch {
                            isDisbursing = true
                            showConfirmPinDialog = false
                            feedbackMessage = null
                            mockBankRepository.disburse(
                                batchId = batchId,
                                fromAccount = fundAccount,
                                pin = cleanPin,
                                note = titleInput.trim(),
                                recipients = disburseInputs
                            ).onSuccess { result ->
                                onDisbursementCompleted(
                                    titleInput.trim(),
                                    result.totalDisbursedVnd.takeIf { it > 0L } ?: computedTotalVnd,
                                    recipientSplits,
                                    result.batchId,
                                    {
                                        isDisbursing = false
                                        disbursementResult = result
                                        feedbackMessage = "Đã giải ngân và ghi nhận vào sổ quỹ Spendly!" to true
                                        refreshFundAccount()
                                    },
                                    { errMsg ->
                                        isDisbursing = false
                                        disbursementResult = result
                                        feedbackMessage = "MockBank đã giải ngân (${result.batchId}), nhưng đồng bộ Spendly lỗi: $errMsg" to false
                                        refreshFundAccount()
                                    }
                                )
                            }.onFailure { err ->
                                isDisbursing = false
                                feedbackMessage = (err.message ?: "Giải ngân MockBank thất bại") to false
                            }
                        }
                    }
                ) {
                    Text("Xác nhận chuyển tiền", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isDisbursing,
                    onClick = { showConfirmPinDialog = false }
                ) {
                    Text("Hủy")
                }
            }
        )
    }
}

@Composable
private fun MemberDisbursementRow(
    member: SpendlyGroupMember,
    isChecked: Boolean,
    effectiveAccount: String,
    accountInputValue: String,
    isEditingAccount: Boolean,
    splitMode: DisburseSplitMode,
    computedAmountVnd: Long,
    customAmountDigits: String,
    onCheckedChange: (Boolean) -> Unit,
    onAccountInputChange: (String) -> Unit,
    onToggleEditAccount: () -> Unit,
    onCustomAmountChange: (String) -> Unit
) {
    val colors = MaterialTheme.spendlyColors
    val hasLinkedAccount = member.bankAccountNumber.isNotBlank()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Checkbox(
                checked = isChecked,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(
                    checkedColor = colors.primaryLavender,
                    uncheckedColor = colors.textMuted
                )
            )

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.lavenderContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = member.initials.ifBlank { member.displayName.take(2).uppercase() },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.deepLavender
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = member.displayName.ifBlank { member.userId },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (hasLinkedAccount) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "TK: $effectiveAccount",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mintDeep,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Sửa tạm số TK",
                            tint = colors.textMuted,
                            modifier = Modifier
                                .size(14.dp)
                                .clickable { onToggleEditAccount() }
                        )
                    }
                } else {
                    Text(
                        text = if (effectiveAccount.isNotBlank()) {
                            "TK tạm: $effectiveAccount"
                        } else {
                            "Chưa liên kết TK MockBank"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = if (effectiveAccount.isNotBlank()) colors.amberDeep else colors.coralDeep
                    )
                }
            }

            if (splitMode == DisburseSplitMode.EQUAL) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (isChecked) FintechAlgorithm.formatVnd(computedAmountVnd) else "0 đ",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isChecked) colors.deepLavender else colors.textMuted
                    )
                    Text(
                        text = if (isChecked) {
                            "${formatMockBankTokens(MockBankRepository.vndToTokens(computedAmountVnd))} Token"
                        } else {
                            "0 Token"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                }
            }
        }

        if (isChecked && isEditingAccount) {
            OutlinedTextField(
                value = accountInputValue,
                onValueChange = onAccountInputChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 42.dp),
                label = {
                    Text(
                        if (hasLinkedAccount) "Số TK MockBank (chỉnh tạm)" else "Nhập tạm số TK MockBank"
                    )
                },
                placeholder = { Text("Ví dụ: ACC_CUSTOMER_01") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = bankFieldColors()
            )
        }

        if (isChecked && splitMode == DisburseSplitMode.CUSTOM) {
            val enteredVnd = customAmountDigits.toLongOrNull() ?: 0L
            OutlinedTextField(
                value = customAmountDigits,
                onValueChange = { raw ->
                    onCustomAmountChange(raw.filter { it.isDigit() }.take(12))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 42.dp),
                label = { Text("Số tiền nhận (VND)") },
                placeholder = { Text("0") },
                suffix = {
                    Text(
                        text = "đ (${formatMockBankTokens(MockBankRepository.vndToTokens(enteredVnd))} Token)",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.deepLavender
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                shape = RoundedCornerShape(12.dp),
                colors = bankFieldColors()
            )
        }
    }
}
