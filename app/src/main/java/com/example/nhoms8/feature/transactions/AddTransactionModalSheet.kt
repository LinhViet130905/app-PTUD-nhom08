package com.example.nhoms8.feature.transactions // Xác định file này thuộc nhóm màn hình xử lý giao dịch

// Các thư viện giao diện Jetpack Compose để vẽ màn hình, nút bấm, chữ, icon và bắt sự kiện chạm
import androidx.compose.foundation.background // Cho phép tô màu nền cho giao diện
import androidx.compose.foundation.clickable // Cho phép bắt sự kiện bấm vào một thành phần giao diện
import androidx.compose.foundation.layout.Arrangement // Quy định cách sắp xếp và giãn cách các phần tử con
import androidx.compose.foundation.layout.Box // Khung chứa xếp chồng các phần tử lên nhau
import androidx.compose.foundation.layout.Column // Khung chứa xếp các phần tử từ trên xuống dưới
import androidx.compose.foundation.layout.PaddingValues // Quy định khoảng cách đệm bên trong theo 4 hướng
import androidx.compose.foundation.layout.Row // Khung chứa xếp các phần tử từ trái sang phải
import androidx.compose.foundation.layout.Spacer // Tạo khoảng trống đẩy hoặc giãn cách giữa các phần tử
import androidx.compose.foundation.layout.fillMaxSize // Kéo rộng hết cả chiều ngang lẫn chiều dọc màn hình
import androidx.compose.foundation.layout.fillMaxWidth // Kéo rộng hết chiều ngang màn hình
import androidx.compose.foundation.layout.height // Đặt chiều cao cố định cho một phần tử
import androidx.compose.foundation.layout.navigationBarsPadding // Tự chừa khoảng trống ở đáy tránh bị thanh điều hướng hệ thống che mất nút
import androidx.compose.foundation.layout.padding // Tạo khoảng cách đệm xung quanh một phần tử
import androidx.compose.foundation.layout.size // Đặt kích thước vuông (rộng bằng cao) cho một phần tử
import androidx.compose.foundation.layout.width // Đặt chiều rộng cố định cho một phần tử
import androidx.compose.foundation.shape.CircleShape // Bo thành hình tròn hoàn hảo
import androidx.compose.material.icons.Icons // Kho biểu tượng mặc định của Material
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong // Biểu tượng hóa đơn bo góc
import androidx.compose.material.icons.rounded.AutoAwesome // Biểu tượng ngôi sao lấp lánh đại diện cho AI
import androidx.compose.material.icons.rounded.ChevronRight // Biểu tượng mũi tên chỉ sang phải
import androidx.compose.material.icons.rounded.DocumentScanner // Biểu tượng quét tài liệu / hóa đơn
import androidx.compose.material.icons.rounded.Savings // Biểu tượng ống heo tiết kiệm đại diện cho quỹ / khoản thu
import androidx.compose.material3.BottomSheetDefaults // Cung cấp các thành phần mặc định của bảng trượt từ dưới lên
import androidx.compose.material3.ExperimentalMaterial3Api // Cho phép dùng các tính năng mới của Material 3
import androidx.compose.material3.Icon // Dùng để vẽ biểu tượng
import androidx.compose.material3.MaterialTheme // Truy cập bộ kiểu chữ và màu sắc chung của app
import androidx.compose.material3.ModalBottomSheet // Tạo bảng chọn trượt từ dưới màn hình lên
import androidx.compose.material3.Text // Dùng để hiển thị chữ lên màn hình
import androidx.compose.material3.rememberModalBottomSheetState // Lưu và quản lý trạng thái mở/đóng của bảng trượt
import androidx.compose.runtime.Composable // Đánh dấu hàm này dùng để dựng giao diện Compose
import androidx.compose.ui.Alignment // Quy định cách căn chỉnh vị trí bên trong khung chứa
import androidx.compose.ui.Modifier // Dùng để gắn các thuộc tính như kích thước, màu nền, bấm chạm, bo góc
import androidx.compose.ui.draw.clip // Cắt giao diện theo một hình dạng (như bo góc, hình tròn)
import androidx.compose.ui.graphics.Brush // Tạo hiệu ứng chuyển màu (gradient)
import androidx.compose.ui.graphics.Color // Đại diện cho một màu sắc
import androidx.compose.ui.graphics.vector.ImageVector // Kiểu dữ liệu của biểu tượng vector
import androidx.compose.ui.semantics.Role // Báo cho hệ thống biết phần tử này đóng vai trò gì (ví dụ là nút bấm)
import androidx.compose.ui.text.font.FontWeight // Quy định độ đậm nhạt của chữ
import androidx.compose.ui.text.style.TextOverflow // Quy định cách xử lý khi chữ quá dài (ví dụ hiện dấu "...")
import androidx.compose.ui.tooling.preview.Preview // Cho phép xem trước giao diện ngay trong Android Studio mà không cần chạy máy ảo
import androidx.compose.ui.unit.dp // Đơn vị đo kích thước giao diện trên màn hình điện thoại
import com.example.nhoms8.core.designsystem.GlassCard // Thẻ giao diện dạng kính mờ dùng chung của dự án
import com.example.nhoms8.core.designsystem.OrganicBackground // Hình nền trang trí dùng chung của dự án
import com.example.nhoms8.ui.theme.SpendlyIndigo // Màu tím chàm trong bảng màu của app
import com.example.nhoms8.ui.theme.SpendlyLavender // Màu tím oải hương trong bảng màu của app
import com.example.nhoms8.ui.theme.SpendlyShapeTokens // Bộ quy định kiểu bo góc chung của app
import com.example.nhoms8.ui.theme.SpendlySky // Màu xanh da trời trong bảng màu của app
import com.example.nhoms8.ui.theme.SpendlyTheme // Giao diện chủ đạo bao bọc toàn bộ app
import com.example.nhoms8.ui.theme.spendlyColors // Lấy bảng màu riêng của Spendly theo chế độ sáng hoặc tối
import dev.chrisbanes.haze.HazeState // Trạng thái quản lý hiệu ứng làm mờ nền (nếu có dùng)

/**
 * Cái bảng trượt từ dưới lên (Bottom Sheet) khi người dùng bấm nút "+" ở thanh menu dưới.
 * Cho phép chọn nhanh 1 trong các luồng: Thêm khoản chi, Quét hóa đơn AI, Thêm khoản thu/Nạp quỹ, Ghi nhanh AI.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionModalSheet(
    onDismissRequest: () -> Unit, // Hàm chạy khi cần đóng bảng trượt này lại
    onAddExpenseClick: () -> Unit, // Hàm chạy khi người dùng chọn "Thêm khoản chi"
    onAddIncomeClick: () -> Unit, // Hàm chạy khi người dùng chọn "Thêm khoản thu / Nạp quỹ"
    onAiQuickEntryClick: () -> Unit, // Hàm chạy khi người dùng chọn "Ghi nhanh bằng FinSprout AI"
    modifier: Modifier = Modifier,
    activeGroupName: String? = null, // Tên quỹ/nhóm đang chọn (có thể null nếu chưa có)
    onScanReceiptClick: (() -> Unit)? = null, // Hàm chạy khi chọn "Quét hóa đơn bằng AI" (nếu truyền null thì ẩn luôn nút này)
    @Suppress("UNUSED_PARAMETER")
    hazeState: HazeState? = null // Tham số để đồng bộ với các màn khác, hiện chưa dùng ở đây
) {
    val colors = MaterialTheme.spendlyColors // Lấy bộ màu hiện tại của app (sáng hoặc tối)
    // Tạo trạng thái cho bottom sheet; skipPartiallyExpanded = true nghĩa là mở lên là bung hết luôn chứ không dừng ở nửa chừng
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet( // Vẽ khung bảng trượt từ dưới lên
        onDismissRequest = onDismissRequest, // Bấm ra ngoài hoặc vuốt xuống thì đóng bảng
        sheetState = sheetState,
        modifier = modifier,
        shape = SpendlyShapeTokens.BottomSheet, // Bo góc trên của bảng
        containerColor = colors.surfaceElevated, // Màu nền của bảng
        contentColor = colors.textPrimary, // Màu chữ mặc định bên trong bảng
        dragHandle = { // Thanh ngang nhỏ ở trên cùng để người dùng biết là kéo/vuốt được
            BottomSheetDefaults.DragHandle(color = colors.divider)
        }
    ) {
        AddTransactionSheetContent( // Gọi hàm dựng danh sách các lựa chọn bên trong bảng
            activeGroupName = activeGroupName, // Truyền tên quỹ/nhóm đang chọn vào bên trong
            onAddExpenseClick = { // Khi người dùng chọn "Thêm khoản chi":
                onDismissRequest() // Đóng bảng trượt trước
                onAddExpenseClick() // Rồi mới mở màn hình thêm khoản chi
            }, // Đóng xử lý bấm "Thêm khoản chi"
            onAddIncomeClick = { // Khi người dùng chọn "Thêm khoản thu / Nạp quỹ":
                onDismissRequest() // Đóng bảng trượt trước
                onAddIncomeClick() // Rồi mới mở màn hình thêm khoản thu / nạp quỹ
            }, // Đóng xử lý bấm "Thêm khoản thu / Nạp quỹ"
            onAiQuickEntryClick = { // Khi người dùng chọn "Ghi nhanh bằng FinSprout AI":
                onDismissRequest() // Đóng bảng trượt trước
                onAiQuickEntryClick() // Rồi mới mở tính năng ghi nhanh bằng AI
            }, // Đóng xử lý bấm "Ghi nhanh bằng FinSprout AI"
            onScanReceiptClick = onScanReceiptClick?.let { handler -> // Chỉ tạo hành động khi có truyền onScanReceiptClick
                { // Khi người dùng chọn "Quét hóa đơn bằng AI":
                    onDismissRequest() // Đóng bảng trượt trước
                    handler() // Rồi mới mở màn hình quét hóa đơn bằng AI
                } // Đóng hàm xử lý bên trong let
            } // Đóng gán onScanReceiptClick
        ) // Đóng lời gọi AddTransactionSheetContent
    } // Đóng ModalBottomSheet
} // Đóng hàm AddTransactionModalSheet

@Composable // Hàm dựng phần ruột bên trong bảng trượt
internal fun AddTransactionSheetContent( // Khai báo hàm AddTransactionSheetContent
    activeGroupName: String?, // Tên quỹ/nhóm đang chọn
    onAddExpenseClick: () -> Unit, // Hành động khi bấm thêm khoản chi
    onAddIncomeClick: () -> Unit, // Hành động khi bấm thêm khoản thu / nạp quỹ
    onAiQuickEntryClick: () -> Unit, // Hành động khi bấm ghi nhanh AI
    modifier: Modifier = Modifier, // Tùy chỉnh giao diện truyền từ ngoài vào
    onScanReceiptClick: (() -> Unit)? = null // Hành động khi bấm quét hóa đơn AI (có thể null)
) { // Mở thân hàm AddTransactionSheetContent
    val colors = MaterialTheme.spendlyColors // Lấy bảng màu hiện tại của app

    Column( // Xếp toàn bộ tiêu đề và các ô lựa chọn theo chiều dọc
        modifier = modifier // Bắt đầu gắn các thuộc tính giao diện cho Column
            .fillMaxWidth() // Rộng hết chiều ngang màn hình
            .navigationBarsPadding() // Chừa khoảng trống ở đáy để không bị thanh điều hướng điện thoại che mất nút cuối
            .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp), // Cách lề trái/phải 20dp, trên 4dp, dưới 24dp
        verticalArrangement = Arrangement.spacedBy(12.dp) // Khoảng cách giữa các khối bên trong là 12dp
    ) { // Mở nội dung Column chính
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { // Khối đầu gồm tiêu đề và thông tin quỹ, cách nhau 6dp
            Text( // Hiển thị tiêu đề của bảng
                text = "Ghi nhận giao dịch mới", // Nội dung tiêu đề
                style = MaterialTheme.typography.headlineSmall, // Kiểu chữ tiêu đề nhỏ
                color = colors.textPrimary // Màu chữ chính
            ) // Đóng Text tiêu đề
            if (!activeGroupName.isNullOrBlank()) { // Nếu có tên quỹ và tên đó không rỗng (cũng không chỉ toàn dấu cách)
                Row( // Tạo một dải nhỏ dạng viên thuốc để báo quỹ đang chọn
                    modifier = Modifier // Bắt đầu gắn thuộc tính cho dải báo quỹ
                        .clip(SpendlyShapeTokens.Pill) // Bo tròn 2 đầu giống hình viên thuốc
                        .background(colors.lavenderContainer) // Tô màu nền tím nhạt
                        .padding(horizontal = 10.dp, vertical = 4.dp), // Đệm trái/phải 10dp, trên/dưới 4dp
                    verticalAlignment = Alignment.CenterVertically // Căn chữ nằm giữa theo chiều dọc
                ) { // Mở nội dung Row báo quỹ
                    Text( // Hiển thị tên quỹ đang được chọn
                        text = "Quỹ đang chọn: $activeGroupName", // Ghép chữ cố định với tên quỹ
                        style = MaterialTheme.typography.labelMedium, // Kiểu chữ nhãn cỡ vừa
                        color = colors.onLavenderContainer, // Màu chữ đậm nổi trên nền tím nhạt
                        maxLines = 1, // Chỉ hiển thị trên 1 dòng
                        overflow = TextOverflow.Ellipsis // Nếu tên quỹ quá dài thì cắt bớt và thêm "..."
                    ) // Đóng Text tên quỹ
                } // Đóng Row báo quỹ
            } else { // Nếu chưa có tên quỹ nào được chọn
                Text( // Hiển thị câu gợi ý mặc định
                    text = "Chọn loại giao dịch bạn muốn thêm vào quỹ nhóm", // Nội dung gợi ý
                    style = MaterialTheme.typography.bodyMedium, // Kiểu chữ nội dung cỡ vừa
                    color = colors.textMuted // Màu chữ xám nhạt
                ) // Đóng Text gợi ý
            } // Đóng nhánh if-else kiểm tra tên quỹ
        } // Đóng Column phần đầu

        Spacer(modifier = Modifier.height(2.dp)) // Tạo khoảng cách nhỏ 2dp trước danh sách các ô lựa chọn
        // LỰA CHỌN 1: Thêm khoản chi
        TransactionSheetOptionCard( // Vẽ ô lựa chọn 1: Thêm khoản chi
            title = "Thêm khoản chi", // Tên chức năng
            subtitle = "Ghi nhận chi tiêu và chia bill theo đều, % hoặc số tiền tùy chỉnh", // Mô tả ngắn chức năng
            icon = Icons.AutoMirrored.Rounded.ReceiptLong, // Biểu tượng hóa đơn
            iconBackground = Brush.linearGradient( // Tạo màu nền chuyển sắc cho vòng tròn biểu tượng
                colors = listOf(colors.primaryLavender, colors.deepLavender) // Chuyển từ tím nhạt sang tím đậm
            ), // Đóng iconBackground
            tintColor = colors.lavenderContainer.copy(alpha = if (colors.isDark) 0.25f else 0.48f), // Màu nền thẻ, chỉnh độ trong suốt theo chế độ tối/sáng
            onClick = onAddExpenseClick // Gắn hành động khi bấm vào thẻ
        ) // Đóng ô lựa chọn 1

        if (onScanReceiptClick != null) { // Chỉ hiện ô Quét hóa đơn bằng AI nếu có truyền hàm xử lý vào
            // LỰA CHỌN 2: Quét hóa đơn bằng AI
            TransactionSheetOptionCard( // Vẽ ô lựa chọn 2: Quét hóa đơn bằng AI
                title = "Quét hóa đơn bằng AI", // Tên chức năng
                subtitle = "Chụp hoặc chọn ảnh hóa đơn để AI tự điền tiền, quán & danh mục", // Mô tả ngắn chức năng
                icon = Icons.Rounded.DocumentScanner, // Biểu tượng máy quét hóa đơn
                iconBackground = Brush.linearGradient( // Tạo màu nền chuyển sắc cho vòng tròn biểu tượng
                    colors = listOf(SpendlyLavender, SpendlyIndigo) // Chuyển từ tím oải hương sang tím chàm
                ), // Đóng iconBackground
                tintColor = colors.lavenderContainer.copy(alpha = if (colors.isDark) 0.22f else 0.40f), // Màu nền thẻ, chỉnh độ trong suốt theo chế độ tối/sáng
                badgeText = "AI Vision", // Nhãn nhỏ "AI Vision" nằm cạnh tên chức năng
                onClick = onScanReceiptClick // Gắn hành động khi bấm vào thẻ
            ) // Đóng ô lựa chọn 2
        } // Đóng điều kiện hiện ô Quét hóa đơn bằng AI

        // LỰA CHỌN 3: Thêm khoản thu / Nạp quỹ
        TransactionSheetOptionCard( // Vẽ ô lựa chọn 3: Thêm khoản thu / Nạp quỹ
            title = "Thêm khoản thu / Nạp quỹ", // Tên chức năng
            subtitle = "Đóng góp tiền vào quỹ chung (tách biệt với trả nợ cá nhân)", // Mô tả nhấn mạnh đây là nạp quỹ chung, khác trả nợ
            icon = Icons.Rounded.Savings, // Biểu tượng ống heo tiết kiệm
            iconBackground = Brush.linearGradient( // Tạo màu nền chuyển sắc cho vòng tròn biểu tượng
                colors = listOf(colors.mintDeep, colors.mint) // Chuyển từ xanh bạc hà đậm sang xanh bạc hà nhạt
            ), // Đóng iconBackground
            tintColor = colors.mintContainer.copy(alpha = if (colors.isDark) 0.28f else 0.55f), // Màu nền xanh nhạt, chỉnh độ trong suốt theo chế độ tối/sáng
            onClick = onAddIncomeClick // Gắn hành động khi bấm vào thẻ
        ) // Đóng ô lựa chọn 3

        // LỰA CHỌN 4: Nhập bằng AI (FinSprout AI)
        TransactionSheetOptionCard( // Vẽ ô lựa chọn 4: Ghi nhanh bằng FinSprout AI
            title = "Ghi nhanh bằng FinSprout AI", // Tên chức năng
            subtitle = "Nhập câu nói tự nhiên để AI tự bóc tách số tiền & danh mục", // Mô tả ngắn chức năng
            icon = Icons.Rounded.AutoAwesome, // Biểu tượng ngôi sao lấp lánh AI
            iconBackground = Brush.linearGradient( // Tạo màu nền chuyển sắc 3 màu cho vòng tròn biểu tượng
                colors = listOf(SpendlyLavender, SpendlyIndigo, SpendlySky) // Chuyển từ tím oải hương -> tím chàm -> xanh da trời
            ), // Đóng iconBackground
            tintColor = colors.glassContainer, // Dùng màu nền kính mờ mặc định của theme
            badgeText = "AI", // Nhãn nhỏ "AI" nằm cạnh tên chức năng
            onClick = onAiQuickEntryClick // Gắn hành động khi bấm vào thẻ
        ) // Đóng ô lựa chọn 4
    } // Đóng Column chính
} // Đóng hàm AddTransactionSheetContent

@Composable // Hàm dựng giao diện cho từng ô lựa chọn trong bảng
private fun TransactionSheetOptionCard( // Khai báo hàm TransactionSheetOptionCard (chỉ dùng nội bộ trong file này)
    title: String, // Tên chức năng hiển thị trên ô
    subtitle: String, // Dòng mô tả nhỏ bên dưới tên chức năng
    icon: ImageVector, // Biểu tượng hiển thị trong vòng tròn bên trái
    iconBackground: Brush, // Màu chuyển sắc cho vòng tròn chứa biểu tượng
    tintColor: Color, // Màu nền của thẻ
    onClick: () -> Unit, // Việc cần làm khi người dùng bấm vào ô này
    badgeText: String? = null // Nhãn phụ nhỏ bên cạnh tên (ví dụ "AI Vision", "AI"), có thể không có
) { // Mở thân hàm TransactionSheetOptionCard
    val colors = MaterialTheme.spendlyColors // Lấy bảng màu hiện tại của app
    val cardShape = SpendlyShapeTokens.CardLarge // Lấy kiểu bo góc thẻ lớn dùng chung

    GlassCard( // Vẽ thẻ có hiệu ứng kính mờ
        modifier = Modifier // Bắt đầu gắn thuộc tính cho thẻ
            .fillMaxWidth() // Rộng hết chiều ngang
            .clip(cardShape) // Bo góc thẻ theo cardShape
            .clickable(role = Role.Button, onClick = onClick), // Cho phép bấm vào thẻ và báo đây là một nút bấm
        hazeState = null, // Không dùng hiệu ứng làm mờ nền động ở thẻ này
        shape = cardShape, // Đặt kiểu bo góc cho thẻ khớp với clip ở trên
        tintColor = tintColor, // Đặt màu phủ cho thẻ
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp) // Đệm bên trong thẻ: trái/phải 16dp, trên/dưới 14dp
    ) { // Mở nội dung bên trong thẻ
        Row( // Xếp 3 phần theo hàng ngang: vòng tròn biểu tượng | phần chữ | mũi tên bên phải
            modifier = Modifier.fillMaxWidth(), // Rộng hết chiều ngang thẻ
            verticalAlignment = Alignment.CenterVertically // Căn giữa các phần theo chiều dọc
        ) { // Mở nội dung Row của thẻ
            Box( // Vẽ vòng tròn chứa biểu tượng ở bên trái
                modifier = Modifier // Bắt đầu gắn thuộc tính cho vòng tròn
                    .size(46.dp) // Kích thước vòng tròn là 46dp x 46dp
                    .clip(CircleShape) // Cắt thành hình tròn
                    .background(iconBackground), // Tô màu chuyển sắc cho vòng tròn
                contentAlignment = Alignment.Center // Đặt biểu tượng nằm chính giữa vòng tròn
            ) { // Mở nội dung bên trong vòng tròn
                Icon( // Vẽ biểu tượng bên trong vòng tròn
                    imageVector = icon, // Chọn biểu tượng được truyền vào
                    contentDescription = null, // Không cần mô tả riêng vì đã có chữ tên chức năng bên cạnh
                    tint = Color.White, // Màu biểu tượng là màu trắng
                    modifier = Modifier.size(22.dp) // Kích thước biểu tượng là 22dp
                ) // Đóng Icon
            } // Đóng Box vòng tròn biểu tượng

            Spacer(modifier = Modifier.width(14.dp)) // Tạo khoảng cách ngang 14dp giữa vòng tròn biểu tượng và phần chữ

            Column( // Xếp tên chức năng và dòng mô tả theo chiều dọc ở phần giữa
                modifier = Modifier.weight(1f), // Chiếm hết phần trống còn lại để đẩy mũi tên sát sang bên phải
                verticalArrangement = Arrangement.spacedBy(3.dp) // Khoảng cách giữa dòng tên và dòng mô tả là 3dp
            ) { // Mở Column phần chữ
                Row( // Xếp tên chức năng và nhãn nhỏ (nếu có) theo hàng ngang
                    verticalAlignment = Alignment.CenterVertically, // Căn giữa theo chiều dọc
                    horizontalArrangement = Arrangement.spacedBy(8.dp) // Khoảng cách giữa tên và nhãn là 8dp
                ) { // Mở Row tên + nhãn
                    Text( // Hiển thị tên chức năng
                        text = title, // Nội dung tên chức năng
                        style = MaterialTheme.typography.titleMedium, // Kiểu chữ tiêu đề cỡ vừa
                        color = colors.textPrimary, // Màu chữ chính
                        maxLines = 1, // Chỉ hiển thị trên 1 dòng
                        overflow = TextOverflow.Ellipsis // Nếu quá dài thì cắt bớt và hiện "..."
                    ) // Đóng Text tên chức năng
                    if (!badgeText.isNullOrBlank()) { // Nếu có nhãn phụ (ví dụ "AI Vision" hoặc "AI") thì mới vẽ
                        Box( // Vẽ khung nhỏ chứa nhãn phụ
                            modifier = Modifier // Bắt đầu gắn thuộc tính cho khung nhãn
                                .clip(SpendlyShapeTokens.Pill) // Bo tròn kiểu viên thuốc
                                .background(colors.lavenderContainer) // Tô màu nền tím nhạt
                                .padding(horizontal = 8.dp, vertical = 2.dp) // Đệm nhỏ bên trong khung nhãn
                        ) { // Mở nội dung khung nhãn
                            Text( // Hiển thị chữ của nhãn phụ
                                text = badgeText, // Nội dung nhãn
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), // Chữ nhỏ và in đậm
                                color = colors.onLavenderContainer // Màu chữ nổi trên nền tím nhạt
                            ) // Đóng Text nhãn phụ
                        } // Đóng Box khung nhãn
                    } // Đóng điều kiện kiểm tra badgeText
                } // Đóng Row tên + nhãn

                Text( // Hiển thị dòng mô tả nhỏ bên dưới
                    text = subtitle, // Nội dung mô tả
                    style = MaterialTheme.typography.bodySmall, // Kiểu chữ mô tả cỡ nhỏ
                    color = colors.textMuted, // Màu chữ xám nhạt
                    maxLines = 2, // Tối đa 2 dòng
                    overflow = TextOverflow.Ellipsis // Nếu dài hơn 2 dòng thì cắt bớt và hiện "..."
                ) // Đóng Text mô tả
            } // Đóng Column phần chữ

            Spacer(modifier = Modifier.width(8.dp)) // Tạo khoảng cách ngang 8dp trước mũi tên bên phải

            Icon( // Vẽ mũi tên ">" ở góc phải của thẻ
                imageVector = Icons.Rounded.ChevronRight, // Biểu tượng mũi tên chỉ sang phải
                contentDescription = null, // Biểu tượng trang trí chỉ hướng, không cần đọc riêng
                tint = colors.textMuted, // Màu xám nhạt
                modifier = Modifier.size(22.dp) // Kích thước mũi tên là 22dp
            ) // Đóng Icon mũi tên
        } // Đóng Row của thẻ
    } // Đóng GlassCard
} // Đóng hàm TransactionSheetOptionCard

@Preview(name = "AddTransactionModalSheet Preview", showBackground = true, widthDp = 412, heightDp = 420) // Xem trước trên khung màn hình 412x420dp có nền trắng
@Composable // Hàm xem trước giao diện
private fun AddTransactionModalSheetPreview() { // Khai báo hàm Preview
    SpendlyTheme { // Áp dụng giao diện chủ đạo của app cho bản xem trước
        OrganicBackground(modifier = Modifier.fillMaxSize()) { // Vẽ nền trang trí phủ kín màn hình xem trước
            Box( // Đặt phần bảng giả lập nằm ở sát mép dưới
                modifier = Modifier // Bắt đầu gắn thuộc tính cho Box xem trước
                    .fillMaxWidth() // Rộng hết chiều ngang
                    .align(Alignment.BottomCenter) // Căn xuống cạnh dưới giữa màn hình
                    .clip(SpendlyShapeTokens.BottomSheet) // Bo góc trên giống bảng trượt thật
                    .background(MaterialTheme.spendlyColors.surfaceElevated) // Đặt màu nền cho bảng xem trước
                    .padding(top = 12.dp) // Đệm phía trên 12dp
            ) { // Mở nội dung Box xem trước
                AddTransactionSheetContent( // Hiển thị thử giao diện với dữ liệu mẫu
                    activeGroupName = "Quỹ Chi Tiêu Nhóm 08", // Tên quỹ mẫu
                    onAddExpenseClick = {}, // Để trống vì đang xem trước
                    onAddIncomeClick = {}, // Để trống vì đang xem trước
                    onAiQuickEntryClick = {}, // Để trống vì đang xem trước
                    onScanReceiptClick = {} // Truyền hàm rỗng để bản xem trước hiện cả ô "Quét hóa đơn bằng AI"
                ) // Đóng lời gọi AddTransactionSheetContent trong Preview
            } // Đóng Box xem trước
        } // Đóng OrganicBackground
    } // Đóng SpendlyTheme
} // Đóng hàm Preview
