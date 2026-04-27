### Phần A: Phân tích & Đề xuất (Đa giải pháp)

**1. Phân tích (I/O)**
* **Input (Đầu vào từ Controller):**
    * `categoryName` (String): Tên danh mục cần giảm giá (VD: "Laptop").
    * `discountPercentage` (Double/BigDecimal): Phần trăm giảm giá (VD: 15.0).
* **Output (Đầu ra mong đợi trả về cho Controller):**
    * Số lượng sản phẩm đã cập nhật thành công (int).
    * Hoặc một thông báo lỗi / Custom Exception nếu vi phạm các bẫy dữ liệu (VD: `IllegalArgumentException` hoặc `ProductNotFoundException`).

**2. Đề xuất 2 giải pháp bằng Spring Data JPA**

* **Giải pháp 1: Lấy dữ liệu lên RAM rồi cập nhật (Fetch & Save)**
    * Sử dụng hàm `findByCategoryNameAndStatus(categoryName, "ACTIVE")` để tải toàn bộ danh sách 50.000 Entity `Product` lên bộ nhớ RAM.
    * Dùng vòng lặp `for` hoặc Java `Stream` duyệt qua từng sản phẩm, dùng `setPrice()` để gán giá mới dựa trên công thức tính toán.
    * Dùng cơ chế *Dirty Checking* của Hibernate (tự động lưu khi kết thúc `@Transactional`) hoặc gọi tường minh hàm `saveAll(productList)` để đẩy dữ liệu xuống Database.
* **Giải pháp 2: Cập nhật hàng loạt trực tiếp bằng JPQL (Bulk Update)**
    * Không lấy dữ liệu lên RAM. Định nghĩa một hàm trong `ProductRepository` sử dụng Annotation `@Modifying` và `@Query`.
    * Viết câu lệnh JPQL trực tiếp: `UPDATE Product p SET p.price = p.price - (p.price * :discount / 100) WHERE p.categoryName = :categoryName AND p.status = 'ACTIVE'`.
    * Database sẽ tự động quét và cập nhật trực tiếp dưới ổ cứng. Hàm trả về số nguyên (`int`) chính là số dòng dữ liệu (rows) đã bị tác động.

---

### Phần B: So sánh và Lựa chọn

**1. Bảng so sánh**

| Tiêu chí | Giải pháp 1 (Lấy lên RAM & Lưu lại) | Giải pháp 2 (Bulk Update bằng JPQL) |
| :--- | :--- | :--- |
| **Tiêu tốn bộ nhớ (Memory Footprint)** | **Rất cao (Nguy hiểm):** Phải tạo và giữ 50.000 Java Object trong bộ nhớ, dễ dẫn đến lỗi `OutOfMemoryError` (OOM) làm sập server. | **Rất thấp (Tối ưu):** Không có Entity nào được tải lên RAM. Ứng dụng chỉ gửi một chuỗi SQL text kèm tham số xuống Database. |
| **Tốc độ thực thi & Số lệnh SQL** | **Rất chậm:** Sinh ra 1 lệnh `SELECT` (mang 50k record về), và 50.000 lệnh `UPDATE` (dù có cấu hình batch-size thì network I/O vẫn rất lớn). | **Rất nhanh:** Chỉ sinh ra đúng **1 câu lệnh `UPDATE`** duy nhất thực thi ở tầng Database. |
| **Rủi ro đồng bộ dữ liệu (Persistence Context)** | **Thấp:** Các Entity trên RAM được cập nhật, Cache tầng 1 của Hibernate đồng nhất với CSDL. | **Cao:** CSDL bị thay đổi ngầm nhưng bộ nhớ Cache của Hibernate không biết. Nếu có một hàm khác đang giữ Entity cũ, dữ liệu sẽ bị sai lệch. Cần dùng `clearAutomatically = true`. |

**2. Chốt lựa chọn:** Với con số khổng lồ 50.000 bản ghi, **Giải pháp 2 (Bulk Update JPQL)** là lựa chọn bắt buộc. Giải pháp 1 sẽ làm sập server hoặc mất rất nhiều phút để hoàn thành, gây nghẽn cổ chai cho hệ thống trong dịp Black Friday.

---

### Phần C: Thiết kế & Triển khai Code

**1. Thiết kế luồng logic (Tầng Service):**
1. **[Chặn Bẫy 1]** Kiểm tra `discountPercentage`. Nếu `< 0` hoặc `> 100`, lập tức ném ra lỗi `IllegalArgumentException("Phần trăm giảm giá không hợp lệ")`. Dừng luồng.
2. Nếu hợp lệ, gọi xuống hàm `bulkUpdatePrice` ở tầng Repository (truyền `categoryName` và `discountPercentage`).
3. Repository trả về một số `int` (`updatedRows`) thể hiện số sản phẩm vừa được cập nhật.
4. **[Chặn Bẫy 2]** Kiểm tra `updatedRows`. Nếu `updatedRows == 0`, chứng tỏ tên danh mục sai hoặc danh mục đó không có sản phẩm ACTIVE nào. Lập tức ném ra lỗi `CategoryEmptyException("Không tìm thấy sản phẩm nào để cập nhật")`.
5. Nếu `updatedRows > 0`, trả về thông báo "Cập nhật thành công X sản phẩm" cho Controller.

