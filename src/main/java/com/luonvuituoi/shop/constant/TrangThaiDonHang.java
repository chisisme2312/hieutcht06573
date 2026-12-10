package com.luonvuituoi.shop.constant;

/**
 * Hằng số trạng thái đơn hàng, giữ nguyên toàn bộ giá trị cũ trong CSDL
 * và bổ sung 2 trạng thái mới cho luồng Trả hàng / Hoàn tiền.
 */
public final class TrangThaiDonHang {

    private TrangThaiDonHang() {
    }

    public static final String CHO_XAC_NHAN = "Chờ xác nhận";
    public static final String DA_XAC_NHAN = "Đã xác nhận";
    public static final String DANG_GIAO_HANG = "Đang giao hàng";
    public static final String DA_HOAN_THANH = "Đã hoàn thành";
    public static final String DA_HUY = "Đã hủy";
    public static final String CHO_THANH_TOAN = "Chờ thanh toán";

    // Giá trị mới cho Phần C
    public static final String YEU_CAU_TRA_HANG = "Yêu cầu trả hàng";
    public static final String DA_HOAN_TIEN = "Đã hoàn tiền";
}
