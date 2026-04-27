package ra.edu.ex04;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ProductService {

    @Autowired
    private ProductRepository productRepository;

    public String applyDiscountForCategory(String categoryName, Double discountPercentage) {
        // BẪY 1: CHẶN DỮ LIỆU TÍNH TOÁN ÂM / VƯỢT QUÁ 100%
        if (discountPercentage == null || discountPercentage < 0 || discountPercentage > 100) {
            throw new IllegalArgumentException("Lỗi: Phần trăm giảm giá phải nằm trong khoảng từ 0 đến 100.");
        }

        // Gọi DB thực thi lệnh UPDATE và nhận về số dòng bị tác động
        int updatedRows = productRepository.applyBatchDiscount(categoryName, discountPercentage);
        // BẪY 2: XỬ LÝ TRƯỜNG HỢP DANH MỤC RỖNG / KHÔNG TỒN TẠI
        if (updatedRows == 0) {
            // Ném ra RuntimeException custom hoặc Exception chung để Controller dùng @ExceptionHandler bắt lại
            throw new RuntimeException("Không tìm thấy sản phẩm nào đang hoạt động trong danh mục '" + categoryName + "' để cập nhật.");
        }

        return "Thành công! Đã áp dụng giảm giá " + discountPercentage + "% cho " + updatedRows + " sản phẩm.";
    }
}