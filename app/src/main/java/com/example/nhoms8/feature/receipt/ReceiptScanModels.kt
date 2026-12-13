package com.example.nhoms8.feature.receipt // Xác định file nằm trong gói tính năng quét hóa đơn

import com.example.nhoms8.domain.model.SpendlyCategory // Import enum danh mục chi tiêu của tầng domain

/**
 * định nghĩa các cấu trúc dữ liệu (enum và data class) để biểu diễn kết quả đọc hóa đơn bằng AI Vision
 * và thông tin ảnh hóa đơn đã xử lý lưu cục bộ cho tính năng quét hóa đơn.
 */
/**
 * Mức độ tin cậy của kết quả trích xuất hóa đơn từ AI Vision.
 */
enum class ReceiptConfidence(val label: String) { // Enum lưu nhãn tiếng Việt hiển thị cho từng mức độ tin cậy
    HIGH("Độ tin cậy cao"), // AI đọc rõ ràng, ít nguy cơ sai lệch
    MEDIUM("Cần kiểm tra nhẹ"), // Mức mặc định; nên rà soát lại trước khi lưu
    LOW("Ảnh mờ — vui lòng kiểm tra kỹ"); // Chất lượng ảnh kém, cần kiểm tra kỹ số tiền/tên/món

    companion object { // Khối companion chứa hàm chuyển đổi chuỗi đầu vào thành enum an toàn
        fun fromRaw(raw: String?): ReceiptConfidence {
            val normalized = raw?.trim()?.uppercase().orEmpty() // Cắt khoảng trắng và viết hoa chuỗi đầu vào (null -> "")
            return when {
                normalized.contains("HIGH") || normalized.contains("CAO") -> HIGH // Khớp từ khóa độ tin cậy cao
                normalized.contains("LOW") || normalized.contains("THẤP") || normalized.contains("THAP") -> LOW // Khớp từ khóa độ tin cậy thấp
                else -> MEDIUM // Các trường hợp còn lại mặc định là MEDIUM
            }
        }
    }
}

/**
 * Một dòng món ăn / mặt hàng trích xuất được từ hóa đơn.
 */
data class ReceiptLineItem( // Model đại diện cho từng dòng hàng hóa/món ăn trên hóa đơn
    val name: String, // Tên món hoặc mặt hàng
    val quantity: Int = 1, // Số lượng (mặc định là 1)
    val amount: Long = 0L // Thành tiền của dòng món (đơn vị đồng, mặc định 0L)
)

/**
 * Kết quả phân tích hóa đơn từ Gemini Vision AI kèm đường dẫn ảnh đã nén lưu cục bộ.
 */
data class ScannedReceiptResult( // Model tổng hợp toàn bộ dữ liệu trích xuất từ hóa đơn
    val isReceipt: Boolean = true, // Cờ cho biết ảnh có phải hóa đơn hợp lệ hay không (mặc định true)
    val title: String = "", // Tên gợi ý cho khoản chi (ví dụ tên quán/cửa hàng/hóa đơn)
    val totalAmount: Long = 0L, // Tổng số tiền hóa đơn (đơn vị đồng)
    val category: SpendlyCategory = SpendlyCategory.OTHER, // Danh mục chi tiêu gợi ý (mặc định OTHER)
    val expenseDateMillis: Long? = null, // Thời điểm lập hóa đơn dạng epoch millis (null nếu AI không đọc được)
    val items: List<ReceiptLineItem> = emptyList(), // Danh sách các món/mặt hàng bóc tách được
    val description: String = "", // Mô tả/ghi chú tổng hợp từ hóa đơn
    val confidence: ReceiptConfidence = ReceiptConfidence.MEDIUM, // Mức độ tin cậy của kết quả AI
    val warningMessage: String? = null, // Thông báo cảnh báo nếu có (ví dụ thiếu thông tin hoặc ảnh khó đọc)
    val savedReceiptPath: String = "", // Đường dẫn file ảnh hóa đơn đã nén lưu trong bộ nhớ ứng dụng
    val rawSummary: String = "" // Nội dung tóm tắt gốc/thô trả về từ AI
)
