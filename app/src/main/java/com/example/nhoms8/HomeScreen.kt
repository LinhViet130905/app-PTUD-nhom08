package com.example.nhoms8

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nhoms8.core.designsystem.GlassCard
import com.example.nhoms8.core.designsystem.GradientCard
import com.example.nhoms8.core.designsystem.OrganicBackground
import com.example.nhoms8.core.designsystem.spendlyGlassSurface
import com.example.nhoms8.ui.theme.SpendlyIndigo
import com.example.nhoms8.ui.theme.SpendlyLavender
import com.example.nhoms8.ui.theme.SpendlyLavenderDeep
import com.example.nhoms8.ui.theme.SpendlyShapeTokens
import com.example.nhoms8.ui.theme.SpendlyShapeTokens.CardMedium
import com.example.nhoms8.ui.theme.SpendlyShapeTokens.Pill
import com.example.nhoms8.ui.theme.SpendlyTextStyles
import com.example.nhoms8.ui.theme.SpendlyTheme
import com.example.nhoms8.ui.theme.spendlyColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.rememberHazeState

/**
 * Các Tab của thanh điều hướng đáy (Bottom Navigation)
 */
enum class BottomNavTab {
    HOME,
    HISTORY,
    REPORTS,
    PROFILE
}

/**
 * Dữ liệu đại diện cho 1 giao dịch thu chi gần đây
 */
data class RecentTransaction(
    val id: String,
    val title: String,
    val subtitle: String,
    val amountFormatted: String,
    val isIncome: Boolean,
    val iconType: TransactionIconType
)

enum class TransactionIconType {
    GROCERY,
    INTERNET,
    DEPOSIT
}

/**
 * Dữ liệu tóm tắt một quỹ trên màn hình Home V2.
 */
data class HomeFundItem(
    val groupId: String,
    val name: String,
    val balanceFormatted: String,
    val memberCount: Int,
    val transactionCount: Int,
    val budgetRatio: Float
)

/**
 * 07 · Màn hình Tổng quan V2 (Home / Dashboard Screen)
 * Phong cách Spendly Lavender / Organic / Haze 2.1.0 Glassmorphism:
 * 1. Top greeting header + glass notification button
 * 2. Hero GradientCard tối giản hiển thị số dư tài khoản MockBank (VND + quy đổi Token, STK, chủ TK)
 * 3. Lưới 2x2 gồm 4 chức năng lớn GlassCard (Thêm chi, Nạp thu, Đối soát, Báo cáo)
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun HomeScreen(
    userName: String = "Lê Văn Hùng",
    userInitials: String = "VH",
    groupName: String = "Quỹ Chi Tiêu Nhóm 08",
    totalBalance: String = "8.490.000 đ",
    monthLabel: String = "Tháng 11",
    depositedAmount: String = "10.000.000 đ",
    spentAmount: String = "1.510.000 đ",
    recentTransactions: List<RecentTransaction> = emptyList(),
    onNotificationClicked: () -> Unit = {},
    onAddExpenseClicked: () -> Unit = {},
    onTopUpFundClicked: () -> Unit = {},
    onSplitBillClicked: () -> Unit = {},
    onMembersClicked: () -> Unit = {},
    onViewAllTransactionsClicked: () -> Unit = {},
    onTransactionClicked: (RecentTransaction) -> Unit = {},
    onChatbotClicked: () -> Unit = {},
    onNavTabSelected: (BottomNavTab) -> Unit = {},
    showBottomBar: Boolean = true,
    onReportsClicked: () -> Unit = {},
    youOweFormatted: String = "0 đ",
    youAreOwedFormatted: String = "0 đ",
    budgetUsageRatio: Float = 0f,
    fundsList: List<HomeFundItem> = emptyList(),
    aiSuggestionText: String? = null,
    onGroupsClicked: () -> Unit = {},
    onFundClicked: (String) -> Unit = {},
    onSettlementClicked: () -> Unit = {},
    onBudgetsClicked: () -> Unit = {},
    bankAccountNumber: String = "",
    bankOwnerName: String = "",
    bankBalanceVndFormatted: String = "",
    bankTokenBalanceFormatted: String = "",
    isBankLoading: Boolean = false,
    bankErrorMessage: String? = null,
    onRefreshBankClicked: () -> Unit = {},
    onManageBankClicked: () -> Unit = {}
) {
    val hazeState = rememberHazeState()
    var selectedTab by remember { mutableStateOf(BottomNavTab.HOME) }

    OrganicBackground(
        modifier = Modifier.fillMaxSize(),
        hazeState = hazeState
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                // 1. TOP GREETING HEADER
                HomeGreetingHeader(
                    userName = userName,
                    userInitials = userInitials,
                    hazeState = hazeState,
                    onNotificationClicked = onNotificationClicked
                )

                // 2. HERO MOCKBANK BALANCE CARD (PURPLE GRADIENT)
                MockBankHeroBalanceCard(
                    bankAccountNumber = bankAccountNumber,
                    bankOwnerName = bankOwnerName.ifBlank { userName },
                    bankBalanceVndFormatted = bankBalanceVndFormatted,
                    bankTokenBalanceFormatted = bankTokenBalanceFormatted,
                    isLoading = isBankLoading,
                    errorMessage = bankErrorMessage,
                    onManageClicked = onManageBankClicked
                )

                // 3. FEATURE GRID (2x2 LARGE ACTION TILES)
                HomeQuickActionsGrid(
                    hazeState = hazeState,
                    onAddExpenseClicked = onAddExpenseClicked,
                    onTopUpFundClicked = onTopUpFundClicked,
                    onSettlementClicked = onSettlementClicked,
                    onReportsClicked = onReportsClicked
                )

                // 4. BOTTOM SPACER FOR OVERLAID 5-TAB SPENDLY BOTTOM BAR
                if (showBottomBar) {
                    Spacer(modifier = Modifier.height(14.dp))
                } else {
                    Spacer(modifier = Modifier.height(108.dp))
                    Spacer(modifier = Modifier.navigationBarsPadding())
                }
            }

            if (showBottomBar) {
                HomeLegacyLavenderBottomBar(
                    selectedTab = selectedTab,
                    hazeState = hazeState,
                    onTabSelected = {
                        selectedTab = it
                        onNavTabSelected(it)
                    }
                )
            }
        }
    }
}

@Composable
private fun HomeGreetingHeader(
    userName: String,
    userInitials: String,
    hazeState: HazeState,
    onNotificationClicked: () -> Unit
) {
    val colors = MaterialTheme.spendlyColors
    val avatarGradient = Brush.linearGradient(
        colors = listOf(SpendlyLavender, SpendlyLavenderDeep, SpendlyIndigo)
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(avatarGradient)
                    .border(2.dp, Color.White.copy(alpha = 0.75f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = userInitials,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = "Xin chào, $userName",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier
                .size(44.dp)
                .spendlyGlassSurface(
                    hazeState = hazeState,
                    shape = CircleShape,
                    tintColor = colors.glassContainer
                )
                .clickable(role = Role.Button, onClick = onNotificationClicked),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Notifications,
                contentDescription = "Thông báo",
                tint = colors.textPrimary,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun MockBankHeroBalanceCard(
    bankAccountNumber: String,
    bankOwnerName: String,
    bankBalanceVndFormatted: String,
    bankTokenBalanceFormatted: String,
    isLoading: Boolean,
    errorMessage: String?,
    onManageClicked: () -> Unit
) {
    val isLinked = bankAccountNumber.isNotBlank()
    var isBalanceHidden by rememberSaveable { mutableStateOf(false) }

    GradientCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SpendlyShapeTokens.CardLarge)
            .clickable(role = Role.Button, onClick = onManageClicked),
        contentPadding = PaddingValues(20.dp)
    ) {
        if (isLinked) {
            val hasSyncedBalance = bankBalanceVndFormatted.isNotBlank()

            // Header: Icon + tiêu đề MockBank + nút ẩn/hiện số dư
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "Số dư tài khoản MockBank",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                            .clickable(
                                role = Role.Button,
                                onClick = { isBalanceHidden = !isBalanceHidden }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isBalanceHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (isBalanceHidden) "Hiện số dư" else "Ẩn số dư",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Số dư chính (VND làm chữ lớn)
            when {
                isBalanceHidden -> {
                    Text(
                        text = "•••••••• đ",
                        style = SpendlyTextStyles.moneyHero,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                hasSyncedBalance -> {
                    Text(
                        text = bankBalanceVndFormatted,
                        style = SpendlyTextStyles.moneyHero,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                isLoading -> {
                    Text(
                        text = "Đang đồng bộ...",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                else -> {
                    Text(
                        text = "-- đ",
                        style = SpendlyTextStyles.moneyHero,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Dòng quy đổi Token (1 Token = 10 đ) hoặc trạng thái đồng bộ
            when {
                isBalanceHidden -> {
                    Text(
                        text = "≈ •••• Token  ·  1 Token = 10 đ",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                hasSyncedBalance -> {
                    val tokenLabel = bankTokenBalanceFormatted.ifBlank { "0" }
                    Text(
                        text = "≈ $tokenLabel Token  ·  1 Token = 10 đ",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                !errorMessage.isNullOrBlank() -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = Color(0xFFFFD6D6),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFFE0E0),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                isLoading -> {
                    Text(
                        text = "Đang kết nối máy chủ MockBank...",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                else -> {
                    Text(
                        text = "Chạm vào thẻ để kiểm tra số dư MockBank",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Cảnh báo nhẹ nếu làm mới thất bại nhưng vẫn đang hiển thị số dư cũ
            if (hasSyncedBalance && !errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = Color(0xFFFFD6D6),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFFE0E0),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Khung thông tin STK & Chủ tài khoản
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SỐ TÀI KHOẢN",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp
                        ),
                        color = Color.White.copy(alpha = 0.76f)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "********",
                        style = SpendlyTextStyles.moneySmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(28.dp)
                        .background(Color.White.copy(alpha = 0.24f))
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CHỦ TÀI KHOẢN",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp
                        ),
                        color = Color.White.copy(alpha = 0.76f)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = bankOwnerName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Nút thao tác: Quản lý / Nạp thẻ
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.24f))
                    .border(1.dp, Color.White.copy(alpha = 0.40f), RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button, onClick = onManageClicked)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddCard,
                    contentDescription = "Quản lý và nạp thẻ MockBank",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Quản lý / Nạp thẻ",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        } else {
            // Trạng thái chưa liên kết tài khoản MockBank
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "Tài khoản MockBank",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(Pill)
                        .background(Color.White.copy(alpha = 0.18f))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), Pill)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Chưa liên kết",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Chưa liên kết ngân hàng",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Liên kết tài khoản MockBank để hiển thị số dư thực tế, nạp thử Token và thanh toán QR nhanh trên Spendly.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.88f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.24f))
                    .border(1.dp, Color.White.copy(alpha = 0.40f), RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button, onClick = onManageClicked)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Liên kết tài khoản MockBank",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeQuickActionsGrid(
    hazeState: HazeState,
    onAddExpenseClicked: () -> Unit,
    onTopUpFundClicked: () -> Unit,
    onSettlementClicked: () -> Unit,
    onReportsClicked: () -> Unit
) {
    val colors = MaterialTheme.spendlyColors

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Chức năng chính",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            QuickActionGlassTile(
                title = "Thêm chi",
                subtitle = "Ghi khoản chi mới",
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                iconTint = colors.coralDeep,
                iconBg = colors.coralContainer,
                hazeState = hazeState,
                onClick = onAddExpenseClicked,
                modifier = Modifier.weight(1f)
            )
            QuickActionGlassTile(
                title = "Nạp thu",
                subtitle = "Nạp tiền vào quỹ",
                icon = Icons.Rounded.AddCard,
                iconTint = colors.mintDeep,
                iconBg = colors.mintContainer,
                hazeState = hazeState,
                onClick = onTopUpFundClicked,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            QuickActionGlassTile(
                title = "Đối soát",
                subtitle = "Công nợ & thanh toán",
                icon = Icons.Rounded.SwapHoriz,
                iconTint = colors.deepLavender,
                iconBg = colors.lavenderContainer,
                hazeState = hazeState,
                onClick = onSettlementClicked,
                modifier = Modifier.weight(1f)
            )
            QuickActionGlassTile(
                title = "Báo cáo",
                subtitle = "Biểu đồ thu chi",
                icon = Icons.Rounded.BarChart,
                iconTint = colors.sky,
                iconBg = colors.sky.copy(alpha = if (colors.isDark) 0.24f else 0.16f),
                hazeState = hazeState,
                onClick = onReportsClicked,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun QuickActionGlassTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    hazeState: HazeState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.spendlyColors
    GlassCard(
        modifier = modifier
            .clip(CardMedium)
            .clickable(role = Role.Button, onClick = onClick),
        hazeState = hazeState,
        shape = CardMedium,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(32.dp)
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 12.sp
                    ),
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HomeLegacyLavenderBottomBar(
    selectedTab: BottomNavTab,
    hazeState: HazeState,
    onTabSelected: (BottomNavTab) -> Unit
) {
    val colors = MaterialTheme.spendlyColors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .spendlyGlassSurface(
                    hazeState = hazeState,
                    shape = SpendlyShapeTokens.BottomBar,
                    tintColor = colors.glassContainer
                )
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegacyBottomTabItem(
                title = "Trang chủ",
                selected = selectedTab == BottomNavTab.HOME,
                selectedIcon = Icons.Rounded.Home,
                unselectedIcon = Icons.Outlined.Home,
                onClick = { onTabSelected(BottomNavTab.HOME) },
                modifier = Modifier.weight(1f)
            )
            LegacyBottomTabItem(
                title = "Lịch sử",
                selected = selectedTab == BottomNavTab.HISTORY,
                selectedIcon = Icons.AutoMirrored.Rounded.ReceiptLong,
                unselectedIcon = Icons.AutoMirrored.Outlined.ReceiptLong,
                onClick = { onTabSelected(BottomNavTab.HISTORY) },
                modifier = Modifier.weight(1f)
            )
            LegacyBottomTabItem(
                title = "Báo cáo",
                selected = selectedTab == BottomNavTab.REPORTS,
                selectedIcon = Icons.Rounded.BarChart,
                unselectedIcon = Icons.Outlined.BarChart,
                onClick = { onTabSelected(BottomNavTab.REPORTS) },
                modifier = Modifier.weight(1f)
            )
            LegacyBottomTabItem(
                title = "Cá nhân",
                selected = selectedTab == BottomNavTab.PROFILE,
                selectedIcon = Icons.Rounded.Person,
                unselectedIcon = Icons.Outlined.Person,
                onClick = { onTabSelected(BottomNavTab.PROFILE) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun LegacyBottomTabItem(
    title: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.spendlyColors
    val activeColor = if (colors.isDark) colors.primaryLavender else colors.deepLavender
    val tint = if (selected) activeColor else colors.textMuted
    val pillBg = if (selected) {
        colors.lavenderContainer.copy(alpha = if (colors.isDark) 0.42f else 0.85f)
    } else {
        Color.Transparent
    }
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .clip(CardMedium)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(Pill)
                .background(pillBg)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = title,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = tint,
            maxLines = 1
        )
    }
}

@Preview(
    name = "07 · Trang chủ Spendly V2 (Light)",
    showBackground = true,
    showSystemUi = true
)
@Composable
fun HomeScreenPreview() {
    SpendlyTheme(darkTheme = false) {
        HomeScreen(
            youOweFormatted = "232.500 đ",
            youAreOwedFormatted = "637.500 đ",
            budgetUsageRatio = 0.42f,
            bankAccountNumber = "MB00100024",
            bankOwnerName = "Lê Văn Hùng",
            bankBalanceVndFormatted = "500.000 đ",
            bankTokenBalanceFormatted = "50.000",
            fundsList = listOf(
                HomeFundItem(
                    groupId = "g1",
                    name = "Quỹ Chi Tiêu Nhóm 08",
                    balanceFormatted = "8.490.000 đ",
                    memberCount = 4,
                    transactionCount = 12,
                    budgetRatio = 0.42f
                ),
                HomeFundItem(
                    groupId = "g2",
                    name = "Du Lịch Đà Lạt Cuối Tuần",
                    balanceFormatted = "3.200.000 đ",
                    memberCount = 6,
                    transactionCount = 9,
                    budgetRatio = 0.68f
                )
            ),
            recentTransactions = listOf(
                RecentTransaction(
                    id = "1",
                    title = "Đi chợ nấu lẩu cuối tuần",
                    subtitle = "Hôm nay · Hùng đã trả",
                    amountFormatted = "-480.000 đ",
                    isIncome = false,
                    iconType = TransactionIconType.GROCERY
                ),
                RecentTransaction(
                    id = "2",
                    title = "Nạp quỹ tháng 11",
                    subtitle = "Hôm qua · Việt Linh nạp quỹ",
                    amountFormatted = "+2.500.000 đ",
                    isIncome = true,
                    iconType = TransactionIconType.DEPOSIT
                ),
                RecentTransaction(
                    id = "3",
                    title = "Tiền Internet FPT",
                    subtitle = "2 ngày trước · Đạt đã trả",
                    amountFormatted = "-280.000 đ",
                    isIncome = false,
                    iconType = TransactionIconType.INTERNET
                )
            )
        )
    }
}

@Preview(
    name = "07 · Trang chủ Spendly V2 (Dark)",
    showBackground = true,
    showSystemUi = true
)
@Composable
fun HomeScreenDarkPreview() {
    SpendlyTheme(darkTheme = true) {
        HomeScreen(
            youOweFormatted = "0 đ",
            youAreOwedFormatted = "637.500 đ",
            budgetUsageRatio = 0.84f,
            recentTransactions = listOf(
                RecentTransaction(
                    id = "1",
                    title = "Thanh toán tiền nhà tháng 11",
                    subtitle = "Hôm nay · Hùng đã trả",
                    amountFormatted = "-4.500.000 đ",
                    isIncome = false,
                    iconType = TransactionIconType.INTERNET
                )
            )
        )
    }
}
