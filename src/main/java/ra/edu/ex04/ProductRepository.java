package ra.edu.ex04;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    @Transactional
    // clearAutomatically = true giúp xóa bộ nhớ đệm (Cache L1), xử lý triệt để rủi ro đồng bộ dữ liệu của Giải pháp 2
    @Modifying(clearAutomatically = true)
    @Query("UPDATE Product p SET p.price = p.price - (p.price * :discount / 100) WHERE p.categoryName = :categoryName AND p.status = 'ACTIVE'")
    int applyBatchDiscount(
            @Param("categoryName") String categoryName,
            @Param("discount") Double discountPercentage
    );
}
