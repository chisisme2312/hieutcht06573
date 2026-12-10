package com.luonvuituoi.shop.service;

import com.luonvuituoi.shop.entity.HoaDon;
import com.luonvuituoi.shop.entity.YeuCauTraHang;
import org.springframework.data.domain.Page;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

public interface YeuCauTraHangService {

    /**
     * Kiểm tra đơn hàng có đủ điều kiện gửi yêu cầu trả hàng / hoàn tiền hay không.
     */
    boolean isEligibleForReturn(HoaDon hd, boolean alreadyRequested);

    /**
     * Lấy thông tin đơn hàng cho màn hình gửi yêu cầu (kiểm tra quyền sở hữu & điều kiện).
     */
    HoaDon getEligibleOrderForCustomer(Integer orderId, Integer khachHangId);

    /**
     * Khách hàng gửi yêu cầu trả hàng / hoàn tiền.
     */
    YeuCauTraHang submitReturnRequest(Integer orderId, Integer khachHangId, String lyDo, String moTa, List<MultipartFile> anhFiles);

    /**
     * Admin: lọc danh sách yêu cầu trả hàng.
     */
    Page<YeuCauTraHang> filterForAdmin(String trangThai, String lyDo, String keyword, int page, int size);

    /**
     * Admin: xem chi tiết yêu cầu kèm ảnh và chi tiết sản phẩm trong đơn.
     */
    YeuCauTraHang getDetailForAdmin(Integer id);

    long countPendingRequests();

    /**
     * Admin 1: Từ chối yêu cầu (bắt buộc nhập lý do) -> đơn quay về trạng thái trước đó.
     */
    YeuCauTraHang rejectRequest(Integer id, String ghiChuAdmin);

    /**
     * Admin 2a: Chấp nhận hướng hoàn tiền + khách trả hàng -> CHO_DUYET -> DA_CHAP_NHAN.
     */
    YeuCauTraHang acceptReturnAndRefund(Integer id, String ghiChuAdmin);

    /**
     * Admin 2b: Xác nhận đã nhận lại hàng -> DA_CHAP_NHAN -> DA_NHAN_LAI_HANG (tuỳ chọn nhập lại kho 1 lần).
     */
    YeuCauTraHang confirmGoodsReceived(Integer id, boolean nhapLaiKho, String ghiChuAdmin);

    /**
     * Admin 2c & 3: Hoàn tiền (từ DA_NHAN_LAI_HANG hoặc trực tiếp từ CHO_DUYET cho hướng không trả hàng).
     */
    YeuCauTraHang completeRefund(Integer id, BigDecimal soTienHoan, String ghiChuAdmin, boolean withoutReturn);

    /**
     * Admin 4: Gửi lại hàng mới -> CHO_DUYET -> DA_GUI_LAI, đơn -> Đang giao hàng.
     */
    YeuCauTraHang resendNewGoods(Integer id, String ghiChuAdmin);
}
