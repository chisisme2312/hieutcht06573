package com.luonvuituoi.shop.service;

import com.luonvuituoi.shop.dto.ProductReviewDto;
import com.luonvuituoi.shop.entity.DanhGia;
import com.luonvuituoi.shop.entity.HoaDon;
import org.springframework.data.domain.Page;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

public interface DanhGiaService {

    /**
     * Khách hàng xác nhận đã nhận được hàng cho đơn ONLINE đang "Đang giao hàng".
     */
    HoaDon confirmReceivedOrder(Integer orderId, Integer khachHangId);

    /**
     * Lấy danh sách dòng sản phẩm trong đơn đã hoàn thành để khách đánh giá từng sản phẩm.
     */
    List<ProductReviewDto.OrderItemReviewView> getOrderItemsForReview(Integer orderId, Integer khachHangId);

    /**
     * Gửi đánh giá cho 1 dòng hoa_don_chi_tiet (chỉ 1 lần/dòng, tối đa 3 ảnh).
     */
    void submitItemReview(Integer hoaDonChiTietId, Integer khachHangId, Integer soSao, String noiDung, List<MultipartFile> anhFiles);

    /**
     * Lấy thống kê điểm trung bình & phân bố số sao của 1 sản phẩm.
     */
    ProductReviewDto.Summary getProductReviewSummary(Integer sanPhamId);

    /**
     * Lấy danh sách đánh giá phân trang (chỉ trangThai = true) cho trang chi tiết sản phẩm.
     */
    Page<ProductReviewDto> getProductReviews(Integer sanPhamId, int page, int size);

    /**
     * Batch query lấy điểm sao trung bình và số lượt cho danh sách sản phẩm ở trang chủ.
     */
    Map<Integer, double[]> getAverageRatingMapForProducts(List<Integer> sanPhamIds);

    /**
     * Admin: lọc danh sách đánh giá theo số sao và sản phẩm.
     */
    Page<DanhGia> filterReviewsForAdmin(Integer soSao, Integer sanPhamId, int page, int size);

    /**
     * Admin: bật / tắt hiển thị đánh giá.
     */
    DanhGia toggleVisibility(Integer danhGiaId);
}
