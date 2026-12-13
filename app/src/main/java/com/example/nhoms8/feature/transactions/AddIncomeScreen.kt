package com.example.nhoms8.feature.transactions // Xác định file này thuộc nhóm màn hình giao dịch

import androidx.compose.foundation.layout.Arrangement // Quy định cách xếp và giãn cách giữa các phần tử con
import androidx.compose.foundation.layout.Box // Khung chứa xếp chồng các phần tử
import androidx.compose.foundation.layout.Column // Khung chứa xếp các phần tử từ trên xuống dưới
import androidx.compose.foundation.layout.ExperimentalLayoutApi // Cho phép dùng FlowRow (tự xuống dòng khi hết chỗ ngang)
import androidx.compose.foundation.layout.FlowRow // Xếp phần tử theo hàng ngang và tự rớt dòng khi đầy
import androidx.compose.foundation.layout.PaddingValues // Quy định khoảng cách đệm bên trong theo 4 hướng
import androidx.compose.foundation.layout.Row // Khung chứa xếp các phần tử từ trái sang phải
import androidx.compose.foundation.layout.Spacer // Tạo khoảng trống giãn cách giữa các phần tử
import androidx.compose.foundation.layout.fillMaxSize // Kéo rộng hết cả chiều ngang lẫn chiều dọc màn hình
import androidx.compose.foundation.layout.fillMaxWidth // Kéo rộng hết chiều ngang màn hình
import androidx.compose.foundation.layout.height // Đặt chiều cao cố định
import androidx.compose.foundation.layout.imePadding // Tự đẩy nội dung lên khi bàn phím ảo mở ra
import androidx.compose.foundation.layout.navigationBarsPadding // Chừa khoảng trống ở đáy tránh bị thanh điều hướng hệ thống che
import androidx.compose.foundation.layout.padding // Tạo khoảng cách đệm xung quanh phần tử
import androidx.compose.foundation.layout.size // Đặt kích thước vuông (rộng bằng cao)
import androidx.compose.foundation.layout.statusBarsPadding // Chừa khoảng trống ở trên cùng tránh bị thanh trạng thái che
import androidx.compose.foundation.rememberScrollState // Lưu trạng thái cuộn dọc của màn hình
import androidx.compose.foundation.verticalScroll // Cho phép cuộn dọc nội dung khi dài quá màn hình
import androidx.compose.material.icons.Icons // Kho biểu tượng mặc định của Material
import androidx.compose.material.icons.automirrored.rounded.Notes // Biểu tượng ghi chú
import androidx.compose.material.icons.rounded.Check // Biểu tượng dấu tích xác nhận
import androidx.compose.material.icons.rounded.Info // Biểu tượng chữ "i" thông tin
import androidx.compose.material3.CircularProgressIndicator // Vòng xoay báo đang tải dữ liệu
import androidx.compose.material3.Icon // Vẽ biểu tượng
import androidx.compose.material3.MaterialTheme // Truy cập kiểu chữ, bảng màu chung của app
import androidx.compose.material3.OutlinedTextField // Ô nhập liệu có đường viền xung quanh
import androidx.compose.material3.Text // Hiển thị chữ lên màn hình
import androidx.compose.runtime.Composable // Đánh dấu hàm dựng giao diện Compose
import androidx.compose.runtime.LaunchedEffect // Chạy tác vụ bất đồng bộ/tác dụng phụ khi tham số thay đổi hoặc khi vào màn hình
import androidx.compose.runtime.getValue // Đọc giá trị State qua từ khóa `by`
import androidx.compose.runtime.mutableLongStateOf // Tạo biến trạng thái kiểu Long tối ưu cho Compose
import androidx.compose.runtime.mutableStateOf // Tạo biến trạng thái có thể thay đổi trên UI
import androidx.compose.runtime.remember // Giữ giá trị qua các lần vẽ lại giao diện
import androidx.compose.runtime.setValue // Gán giá trị mới cho biến State qua từ khóa `by`
import androidx.compose.ui.Alignment // Quy định cách căn chỉnh vị trí bên trong khung chứa
import androidx.compose.ui.Modifier // Gắn các thuộc tính giao diện và tương tác cho composable
import androidx.compose.ui.graphics.Color // Đại diện một màu sắc
import androidx.compose.ui.text.font.FontWeight // Độ đậm nhạt của chữ
import androidx.compose.ui.tooling.preview.Preview // Xem trước giao diện ngay trong Android Studio
import androidx.compose.ui.unit.dp // Đơn vị đo kích thước giao diện
import androidx.lifecycle.compose.collectAsStateWithLifecycle // Lắng nghe StateFlow từ ViewModel theo vòng đời màn hình
import com.example.nhoms8.core.designsystem.GlassCard // Thẻ giao diện kính mờ dùng chung
import com.example.nhoms8.core.designsystem.OrganicBackground // Hình nền trang trí dùng chung
import com.example.nhoms8.core.designsystem.SpendlyButton // Nút bấm chuẩn của app Spendly
import com.example.nhoms8.domain.model.GroupRole // Vai trò thành viên trong nhóm (OWNER, ADMIN, MEMBER)
import com.example.nhoms8.domain.model.SpendlyCategory // Danh sách các danh mục của app
import com.example.nhoms8.domain.model.SpendlyGroupMember // Model thông tin một thành viên trong quỹ/nhóm
import com.example.nhoms8.ui.theme.SpendlyIndigo // Màu tím chàm trong theme
import com.example.nhoms8.ui.theme.SpendlyLavender // Màu tím oải hương trong theme
import com.example.nhoms8.ui.theme.SpendlyMintDeep // Màu xanh bạc hà đậm trong theme
import com.example.nhoms8.ui.theme.SpendlyShapeTokens // Bộ kiểu bo góc dùng chung
import com.example.nhoms8.ui.theme.SpendlyTheme // Theme chủ đạo của app
import com.example.nhoms8.ui.theme.spendlyColors // Lấy bảng màu sáng/tối riêng của Spendly
import dev.chrisbanes.haze.rememberHazeState // Tạo và nhớ HazeState cho hiệu ứng kính mờ

/**
 * Màn hình Thêm khoản thu / Nạp quỹ nhóm (SpendlyIncome, isFundContribution = true),
 * tách biệt rõ với quy trình Quyết toán & Trả nợ (Settlement).
 */
@Composable // Hàm màn hình chính nối với ViewModel
fun AddIncomeScreen(
    viewModel: TransactionViewModel, // ViewModel quản lý trạng thái và lưu khoản thu/nạp quỹ
    groupId: String, // ID của nhóm/quỹ đang nạp tiền vào
    currentUserId: String, // ID người dùng hiện tại đang thao tác
    onBackClicked: () -> Unit, // Hành động khi bấm nút quay lại
    onSavedSuccess: () -> Unit, // Hành động khi lưu khoản thu/nạp quỹ thành công
    modifier: Modifier = Modifier
) {
    // Theo dõi incomeState từ ViewModel theo vòng đời Compose
    val incomeState by viewModel.incomeState.collectAsStateWithLifecycle()

    // Mỗi khi groupId hoặc currentUserId đổi (hoặc lần đầu mở màn hình), tải thông tin quỹ & thành viên
    LaunchedEffect(groupId, currentUserId) {
        viewModel.loadGroupForIncome(groupId = groupId, currentUserId = currentUserId)
    }

    // Dựng giao diện chính và nối các hành động với ViewModel
    AddIncomeContent(
        incomeState = incomeState,
        currentUserId = currentUserId,
        onBackClicked = onBackClicked,
        onClearError = viewModel::clearIncomeError, // Xóa lỗi cũ trên ViewModel khi người dùng sửa dữ liệu
        onSubmitIncome = { title, amount, payerId, category, description ->
            viewModel.createIncome( // Gọi ViewModel lưu khoản thu / nạp quỹ mới
                groupId = groupId,
                title = title,
                amount = amount,
                payerId = payerId,
                category = category,
                description = description,
                currentUserId = currentUserId,
                onSuccess = onSavedSuccess
            )
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class) // Cho phép sử dụng FlowRow
@Composable // Hàm giao diện chính của màn hình thêm khoản thu / nạp quỹ
fun AddIncomeContent(
    incomeState: IncomeUiState, // Dữ liệu quỹ, danh sách thành viên và trạng thái tải/lưu/lỗi
    currentUserId: String, // ID người dùng hiện tại
    onBackClicked: () -> Unit, // Hành động khi bấm nút quay lại
    onClearError: () -> Unit, // Hàm xóa thông báo lỗi từ ViewModel
    onSubmitIncome: ( // Hàm gửi dữ liệu khoản thu lên để lưu
        title: String,
        amount: Long,
        payerId: String,
        category: SpendlyCategory,
        description: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.spendlyColors // Lấy bảng màu sáng/tối hiện tại
    val hazeState = rememberHazeState() // Tạo state làm mờ nền cho hiệu ứng kính mờ

    var title by remember { mutableStateOf("") } // Lưu tên khoản thu / đợt đóng quỹ người dùng nhập
    var amount by remember { mutableLongStateOf(0L) } // Lưu số tiền nạp quỹ/thu (đơn vị đồng)
    // Khởi tạo người đóng quỹ mặc định theo groupId: ưu tiên defaultPayerId, nếu trống thì dùng currentUserId
    var selectedPayerId by remember(incomeState.groupId) {
        mutableStateOf(incomeState.defaultPayerId.ifBlank { currentUserId })
    }
    var selectedCategory by remember { mutableStateOf(SpendlyCategory.OTHER) } // Danh mục mặc định là OTHER ("Khác")
    var description by remember { mutableStateOf("") } // Lưu ghi chú tùy chọn
    var localError by remember { mutableStateOf<String?>(null) } // Lưu thông báo lỗi kiểm tra tại màn hình này

    // Đồng bộ lại selectedPayerId nếu danh sách thành viên hoặc defaultPayerId thay đổi
    LaunchedEffect(incomeState.defaultPayerId, incomeState.members) {
        if (selectedPayerId.isBlank() ||
            (incomeState.members.isNotEmpty() && incomeState.members.none { it.userId == selectedPayerId })
        ) {
            selectedPayerId = incomeState.defaultPayerId.ifBlank {
                incomeState.members.firstOrNull()?.userId.orEmpty()
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) { // Khung gốc phủ kín màn hình
        OrganicBackground( // Vẽ nền trang trí phía sau
            modifier = Modifier.fillMaxSize(),
            hazeState = hazeState
        )

        Column( // Xếp thanh tiêu đề ở trên, phần form cuộn ở giữa và nút xác nhận ở đáy
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding() // Không để thanh trạng thái hệ thống che phần đầu
                .navigationBarsPadding() // Không để thanh điều hướng đáy che nút xác nhận
                .imePadding() // Đẩy giao diện lên khi bàn phím ảo bật lên
                .padding(horizontal = 16.dp) // Cách lề trái/phải 16dp
        ) {
            Spacer(modifier = Modifier.height(10.dp)) // Khoảng cách từ mép trên xuống top bar

            TransactionTopBar( // Thanh tiêu đề trên cùng có nút quay lại
                title = "Thêm khoản thu / Nạp quỹ",
                subtitle = incomeState.groupName.ifBlank { "Ghi nhận đóng góp vào quỹ chung" }, // Hiện tên quỹ; nếu chưa có thì dùng mô tả mặc định
                onBackClicked = onBackClicked,
                hazeState = hazeState
            )

            Spacer(modifier = Modifier.height(14.dp)) // Khoảng cách giữa top bar và phần thân

            if (incomeState.isLoading) { // Nếu đang tải thông tin quỹ/thành viên
                Box( // Căn vòng xoay tải ở giữa vùng thân màn hình
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = colors.mintDeep) // Vòng xoay màu xanh mint đậm
                }
            } else { // Khi đã tải xong thì hiển thị form nhập khoản thu / nạp quỹ
                Column( // Cột nội dung có thể cuộn dọc
                    modifier = Modifier
                        .weight(1f) // Chiếm không gian ở giữa
                        .verticalScroll(rememberScrollState()), // Cho phép cuộn khi nội dung dài hơn màn hình
                    verticalArrangement = Arrangement.spacedBy(14.dp) // Các thẻ cách nhau 14dp
                ) {
                    AmountEntryHeroCard( // Thẻ nhập số tiền lớn ở trên cùng
                        label = "SỐ TIỀN NẠP QUỸ / THU",
                        amount = amount,
                        onAmountChange = { next ->
                            amount = next // Cập nhật số tiền mới
                            localError = null // Xóa lỗi cục bộ cũ
                            onClearError() // Xóa lỗi cũ trên ViewModel
                        },
                        badgeText = "Nạp quỹ nhóm", // Nhãn trên góc thẻ
                        gradientColors = listOf( // Dải màu chuyển sắc thiên xanh mint -> tím
                            SpendlyMintDeep,
                            Color(0xFF3E8E89),
                            SpendlyIndigo,
                            SpendlyLavender
                        ),
                        quickPresetAmounts = listOf(100_000L, 200_000L, 500_000L, 1_000_000L, 2_000_000L) // Các mốc tiền chọn nhanh
                    )

                    // Thẻ giải thích rõ nạp quỹ chung khác với quyết toán/trả nợ cá nhân
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        hazeState = hazeState,
                        tintColor = colors.mintContainer.copy(alpha = if (colors.isDark) 0.35f else 0.78f),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row( // Xếp icon thông tin bên trái và khối giải thích bên phải
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = colors.mintDeep,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text( // Tiêu đề lưu ý nghiệp vụ
                                    text = "Tách biệt với Quyết toán nợ (Settlement)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.mintDeep
                                )
                                Text( // Nội dung giải thích tác động lên quỹ chung và không cấn trừ nợ chia bill
                                    text = "Khoản thu / nạp quỹ sẽ cộng vào ngân sách chung của nhóm và không tự động cấn trừ công nợ chia bill giữa các thành viên.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }

                    GlassCard( // Thẻ kính mờ chứa các ô nhập thông tin khoản thu / nạp quỹ
                        modifier = Modifier.fillMaxWidth(),
                        hazeState = hazeState,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Text( // Nhãn tên khoản thu / đợt đóng quỹ
                            text = "Tên khoản thu / Đợt đóng quỹ",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField( // Ô nhập tên khoản thu / đợt đóng quỹ
                            value = title,
                            onValueChange = { text ->
                                title = text // Cập nhật tên mới
                                localError = null // Xóa lỗi cục bộ
                                onClearError() // Xóa lỗi trên ViewModel
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Ví dụ: Đóng quỹ tháng 11, Tài trợ team...") },
                            singleLine = true, // Chỉ cho nhập 1 dòng
                            shape = SpendlyShapeTokens.CardSmall,
                            colors = spendlyOutlinedFieldColors()
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text( // Nhãn chọn thành viên đóng quỹ
                            text = "Thành viên đóng quỹ",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (incomeState.members.isEmpty()) { // Nếu chưa có danh sách thành viên
                            Text(
                                text = "Chưa tải được danh sách thành viên của quỹ",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        } else { // Hiển thị danh sách chip thành viên để chọn người đóng quỹ
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                incomeState.members.forEach { member -> // Duyệt qua từng thành viên trong nhóm
                                    MemberSelectionChip(
                                        member = member,
                                        selected = member.userId == selectedPayerId, // Đánh dấu nếu là thành viên đang được chọn
                                        onClick = {
                                            selectedPayerId = member.userId // Lưu ID thành viên vừa chọn
                                            localError = null // Xóa lỗi cục bộ
                                            onClearError() // Xóa lỗi trên ViewModel
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text( // Nhãn chọn phân loại khoản thu
                            text = "Phân loại khoản thu",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CategorySelectorFlow( // Hiển thị các chip danh mục để chọn phân loại
                            selectedCategory = selectedCategory,
                            onCategorySelected = { selectedCategory = it } // Cập nhật danh mục được chọn
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text( // Nhãn ghi chú tùy chọn
                            text = "Ghi chú (tùy chọn)",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField( // Ô nhập ghi chú bổ sung
                            value = description,
                            onValueChange = { description = it }, // Cập nhật ghi chú
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Ghi chú thêm về nguồn tiền hoặc kỳ đóng quỹ...") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Notes,
                                    contentDescription = null,
                                    tint = colors.textMuted
                                )
                            },
                            minLines = 2, // Tối thiểu 2 dòng
                            maxLines = 4, // Tối đa 4 dòng
                            shape = SpendlyShapeTokens.CardSmall,
                            colors = spendlyOutlinedFieldColors()
                        )
                    }

                    // Ưu tiên lỗi kiểm tra tại màn hình hiện tại; nếu không có thì lấy lỗi từ incomeState
                    val errorText = localError ?: incomeState.errorMessage
                    if (!errorText.isNullOrBlank()) { // Nếu có lỗi thì vẽ banner báo lỗi đỏ
                        StatusFeedbackBanner(
                            message = errorText,
                            isValid = false
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp)) // Khoảng đệm cuối phần cuộn
                }
            }

            Spacer(modifier = Modifier.height(10.dp)) // Khoảng cách trước nút bấm xác nhận

            SpendlyButton( // Nút xác nhận lưu khoản thu / nạp quỹ
                text = "Xác nhận nạp quỹ",
                onClick = {
                    // Kiểm tra hợp lệ các trường bắt buộc trước khi gửi đi lưu
                    when {
                        amount <= 0L -> localError = "Vui lòng nhập số tiền nạp quỹ lớn hơn 0 đ"
                        title.trim().isEmpty() -> localError = "Vui lòng nhập tên khoản thu / đóng quỹ"
                        selectedPayerId.isBlank() -> localError = "Vui lòng chọn thành viên đóng quỹ"
                        else -> {
                            localError = null // Hợp lệ, xóa lỗi cũ
                            onSubmitIncome( // Gửi dữ liệu đã cắt khoảng trắng hai đầu lên ViewModel
                                title.trim(),
                                amount,
                                selectedPayerId,
                                selectedCategory,
                                description.trim()
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !incomeState.isLoading && !incomeState.isSaving, // Khóa nút khi đang tải hoặc đang lưu
                isLoading = incomeState.isSaving, // Hiển thị trạng thái đang lưu trên nút
                leadingIcon = Icons.Rounded.Check
            )

            Spacer(modifier = Modifier.height(14.dp)) // Khoảng đệm dưới cùng
        }
    }
}

@Preview(name = "AddIncomeScreen Preview", showBackground = true, widthDp = 412, heightDp = 860) // Xem trước màn hình trên khung 412x860dp
@Composable // Hàm preview chỉ dùng xem trước trong Android Studio
private fun AddIncomeScreenPreview() {
    val members = listOf( // Danh sách thành viên mẫu
        SpendlyGroupMember("u1", "Lê Văn Hùng", "VH", role = GroupRole.OWNER),
        SpendlyGroupMember("u2", "Lý Việt Linh", "VL", role = GroupRole.ADMIN),
        SpendlyGroupMember("u3", "Nguyễn Phan Tấn Đạt", "TĐ", role = GroupRole.MEMBER),
        SpendlyGroupMember("u4", "Lê Trung Bình", "TB", role = GroupRole.MEMBER)
    )
    SpendlyTheme { // Áp dụng theme Spendly cho bản xem trước
        AddIncomeContent(
            incomeState = IncomeUiState( // Trạng thái mẫu
                groupId = "grp_1",
                groupName = "Quỹ Chi Tiêu Nhóm 08",
                members = members,
                defaultPayerId = "u1"
            ),
            currentUserId = "u1",
            onBackClicked = {},
            onClearError = {},
            onSubmitIncome = { _, _, _, _, _ -> }
        )
    }
}
