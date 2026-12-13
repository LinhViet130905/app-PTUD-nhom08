package com.example.nhoms8.feature.receipt // Xác định file thuộc gói tính năng quét hóa đơn

import android.content.Context // Ngữ cảnh ứng dụng/màn hình để truy cập ContentResolver, filesDir, cacheDir
import android.graphics.Bitmap // Đối tượng ảnh bitmap trên bộ nhớ
import android.graphics.BitmapFactory // Công cụ đọc thông tin và giải mã file/stream thành Bitmap
import android.graphics.Matrix // Ma trận biến đổi hình học (xoay, lật ảnh)
import android.media.ExifInterface // Đọc siêu dữ liệu EXIF của ảnh (như hướng xoay khi chụp)
import android.net.Uri // Đường dẫn URI (thường dùng khi chọn ảnh từ thư viện/ContentResolver)
import kotlinx.coroutines.Dispatchers // Bộ điều phối luồng của Coroutines
import kotlinx.coroutines.withContext // Chuyển đổi ngữ cảnh thực thi sang luồng chỉ định (như Dispatchers.IO)
import java.io.File // Làm việc với file và thư mục trên hệ thống tệp
import java.io.FileOutputStream // Ghi dữ liệu nhị phân ra file
import kotlin.math.max // Hàm lấy giá trị lớn nhất giữa hai số

/**
 * Xử lý ảnh hóa đơn trước khi gửi lên Gemini Vision và lưu bản nén nội bộ để hiển thị ở màn hình chi tiết khoản chi
 */
/**
 * Ảnh hóa đơn đã qua tiền xử lý (xoay đúng chiều EXIF, thu nhỏ <= 1280px, nén JPEG cục bộ).
 */
data class PreparedReceiptImage( // Đóng gói kết quả sau khi xử lý ảnh xong
    val bitmap: Bitmap, // Bitmap đã xoay chuẩn và thu nhỏ tối đa 1280px
    val savedFilePath: String // Đường dẫn tuyệt đối của file JPEG đã lưu trong bộ nhớ ứng dụng
)

/**
 * Tiện ích xử lý ảnh hóa đơn trước khi gửi Gemini Vision & lưu bản nội bộ cho chi tiết khoản chi.
 */
object ReceiptImageProcessor { // Singleton object chứa các hằng số và hàm xử lý ảnh hóa đơn

    private const val MAX_IMAGE_DIMENSION = 1280 // Giới hạn cạnh lớn nhất (rộng hoặc cao) của ảnh sau khi xử lý
    private const val JPEG_QUALITY = 80 // Chất lượng nén JPEG (0..100) khi lưu file nội bộ
    private const val RECEIPTS_DIR = "receipts" // Tên thư mục con lưu hóa đơn trong cacheDir và filesDir

    suspend fun prepareFromUri(context: Context, uri: Uri): Result<PreparedReceiptImage> =
        withContext(Dispatchers.IO) { // Chạy toàn bộ thao tác I/O và xử lý ảnh trên luồng nền IO
            runCatching { // Bọc an toàn, nếu có lỗi sẽ trả về Result.failure thay vì ném ngoại lệ thô
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true } // Chỉ đọc kích thước ảnh, chưa cấp phát bộ nhớ cho pixel
                context.contentResolver.openInputStream(uri)?.use { stream -> // Mở luồng đọc từ Uri và tự đóng sau khi dùng
                    BitmapFactory.decodeStream(stream, null, bounds) // Ghi chiều rộng/cao ảnh vào bounds.outWidth và bounds.outHeight
                } ?: throw IllegalStateException("Không thể đọc ảnh từ đường dẫn đã chọn")

                // Tính hệ số lấy mẫu giảm kích thước khi giải mã
                val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_IMAGE_DIMENSION)
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize // Giảm độ phân giải khi decode để tiết kiệm RAM
                    inPreferredConfig = Bitmap.Config.ARGB_8888 // Dùng định dạng màu ARGB_8888 chất lượng cao
                }
                val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream -> // Mở lại stream để giải mã thật sự thành Bitmap
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: throw IllegalStateException("Không thể giải mã ảnh hóa đơn")

                // Đọc thuộc tính hướng xoay EXIF từ ảnh gốc
                val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                    runCatching {
                        ExifInterface(stream).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                        )
                    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL) // Nếu không đọc được EXIF thì giữ hướng bình thường
                } ?: ExifInterface.ORIENTATION_NORMAL

                val oriented = applyExifOrientation(rawBitmap, orientation) // Xoay/lật bitmap cho đúng chiều nhìn thực tế
                val scaled = scaleDownIfNeeded(oriented, MAX_IMAGE_DIMENSION) // Thu nhỏ nếu cạnh lớn nhất vượt quá 1280px
                val savedFile = saveCompressedJpeg(context, scaled) // Lưu ảnh đã xử lý thành file JPEG cục bộ
                PreparedReceiptImage(bitmap = scaled, savedFilePath = savedFile.absolutePath) // Trả về kết quả thành công
            }
        }

    suspend fun prepareFromFile(
        context: Context,
        sourceFile: File,
        deleteSourceAfter: Boolean = true // Mặc định xóa file nguồn tạm sau khi đã lưu bản nén thành công
    ): Result<PreparedReceiptImage> = withContext(Dispatchers.IO) { // Chạy trên Dispatchers.IO
        runCatching {
            if (!sourceFile.exists()) { // Kiểm tra file nguồn có tồn tại không
                throw IllegalStateException("Không tìm thấy ảnh vừa chụp")
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true } // Đọc kích thước ảnh từ file trước
            BitmapFactory.decodeFile(sourceFile.absolutePath, bounds)

            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_IMAGE_DIMENSION) // Tính inSampleSize phù hợp
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawBitmap = BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOpts) // Giải mã file thành Bitmap
                ?: throw IllegalStateException("Không thể giải mã ảnh vừa chụp")

            val orientation = runCatching { // Đọc hướng xoay EXIF từ đường dẫn file nguồn
                ExifInterface(sourceFile.absolutePath).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            val oriented = applyExifOrientation(rawBitmap, orientation) // Xoay/lật đúng chiều EXIF
            val scaled = scaleDownIfNeeded(oriented, MAX_IMAGE_DIMENSION) // Thu nhỏ nếu vượt quá 1280px
            val savedFile = saveCompressedJpeg(context, scaled) // Lưu file JPEG đã nén vào thư mục nội bộ
            if (deleteSourceAfter && sourceFile.absolutePath != savedFile.absolutePath) { // Xóa file tạm gốc nếu được yêu cầu và không trùng file đích
                runCatching { sourceFile.delete() }
            }
            PreparedReceiptImage(bitmap = scaled, savedFilePath = savedFile.absolutePath)
        }
    }

    suspend fun loadSavedBitmap(path: String): Bitmap? = withContext(Dispatchers.IO) { // Đọc lại ảnh đã lưu trên bộ nhớ theo đường dẫn
        if (path.isBlank()) return@withContext null // Đường dẫn rỗng thì trả về null
        val file = File(path)
        if (!file.exists()) return@withContext null // File không tồn tại thì trả về null
        runCatching {
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
            BitmapFactory.decodeFile(file.absolutePath, opts) // Giải mã file thành Bitmap
        }.getOrNull() // Lỗi thì trả về null thay vì crash
    }

    fun createTempCaptureFile(context: Context): File { // Tạo file tạm để camera ghi ảnh vừa chụp vào cacheDir
        val cacheDir = File(context.cacheDir, RECEIPTS_DIR).apply { mkdirs() } // Tạo thư mục cache/receipts nếu chưa có
        return File(cacheDir, "capture_${System.currentTimeMillis()}.jpg") // Đặt tên file duy nhất theo timestamp
    }

    private fun saveCompressedJpeg(context: Context, bitmap: Bitmap): File { // Nén và lưu bitmap thành file JPEG trong filesDir
        val dir = File(context.filesDir, RECEIPTS_DIR).apply { mkdirs() } // Tạo thư mục files/receipts nếu chưa có
        val target = File(dir, "receipt_${System.currentTimeMillis()}.jpg") // Tên file lưu hóa đơn cố định trong bộ nhớ ứng dụng
        FileOutputStream(target).use { out -> // Mở luồng ghi file và tự đóng sau khi ghi xong
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out) // Nén JPEG với chất lượng 80%
            out.flush() // Đẩy toàn bộ dữ liệu còn đệm xuống file
        }
        return target
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int { // Tính bậc chia độ phân giải (1, 2, 4...) khi decode
        var inSampleSize = 1
        if (width <= 0 || height <= 0) return 1 // Kích thước không hợp lệ thì giữ nguyên 1
        val largest = max(width, height) // Lấy cạnh lớn nhất của ảnh gốc
        while ((largest / inSampleSize) > maxDim * 2) { // Nhân đôi inSampleSize đến khi cạnh sau chia nhỏ hơn hoặc bằng 2 * maxDim
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap { // Áp dụng xoay/lật theo thẻ EXIF
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f) // Xoay thuận chiều kim đồng hồ 90 độ
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f) // Xoay 180 độ
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f) // Xoay 270 độ (tương đương ngược chiều kim đồng hồ 90 độ)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f) // Lật ngang
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f) // Lật dọc
            ExifInterface.ORIENTATION_TRANSPOSE -> { // Xoay 90 độ kèm lật ngang
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> { // Xoay 270 độ kèm lật ngang
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> return bitmap // Hướng bình thường hoặc không xác định thì trả về bitmap gốc
        }
        return runCatching {
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true) // Tạo bitmap mới đã biến đổi
            if (rotated != bitmap) bitmap.recycle() // Giải phóng bitmap cũ nếu tạo ra instance mới để tránh rò rỉ bộ nhớ
            rotated
        }.getOrDefault(bitmap)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap { // Thu nhỏ ảnh nếu cạnh lớn nhất vượt quá maxDim (1280px)
        val width = bitmap.width
        val height = bitmap.height
        val largest = max(width, height)
        if (largest <= maxDim) return bitmap // Đã đủ nhỏ thì không cần thu nhỏ

        val ratio = maxDim.toFloat() / largest.toFloat() // Tỉ lệ thu nhỏ giữ nguyên khung hình gốc
        val targetWidth = (width * ratio).toInt().coerceAtLeast(1) // Chiều rộng đích tối thiểu 1px
        val targetHeight = (height * ratio).toInt().coerceAtLeast(1) // Chiều cao đích tối thiểu 1px
        val scaled = Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true) // Thu nhỏ ảnh với lọc nội suy mượt (filter = true)
        if (scaled != bitmap) bitmap.recycle() // Giải phóng bitmap trước đó nếu tạo ra ảnh mới
        return scaled
    }
}
