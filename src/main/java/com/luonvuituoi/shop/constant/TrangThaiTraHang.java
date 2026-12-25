package com.luonvuituoi.shop.constant;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Chuẩn trạng thái & quy tắc chuyển trạng thái chặt chẽ (10 bước) cho luồng Trả hàng / Hoàn tiền.
 */
public final class TrangThaiTraHang {

    private TrangThaiTraHang() {
    }

    public static final String CHO_XAC_NHAN = "CHO_XAC_NHAN";
    public static final String CHO_DUYET = "CHO_DUYET";
    public static final String DA_CHAP_NHAN = "DA_CHAP_NHAN";
    public static final String CHO_GUI_HANG = "CHO_GUI_HANG";
    public static final String DANG_VAN_CHUYEN = "DANG_VAN_CHUYEN";
    public static final String DA_NHAN_HANG = "DA_NHAN_HANG";
    public static final String DANG_KIEM_TRA = "DANG_KIEM_TRA";
    public static final String CHO_HOAN_TIEN = "CHO_HOAN_TIEN";
    public static final String DA_HOAN_TIEN = "DA_HOAN_TIEN";
    public static final String DA_TAO_DON_DOI = "DA_TAO_DON_DOI";
    public static final String TU_CHOI = "TU_CHOI";

    public static final List<String> ALL_STATES = List.of(
            CHO_XAC_NHAN, CHO_DUYET, DA_CHAP_NHAN, CHO_GUI_HANG, DANG_VAN_CHUYEN,
            DA_NHAN_HANG, DANG_KIEM_TRA, CHO_HOAN_TIEN, DA_HOAN_TIEN, DA_TAO_DON_DOI, TU_CHOI
    );

    public static final Set<String> VALID_REASONS = Set.of(
            "SAN_PHAM_LOI", "GIAO_SAI_SAN_PHAM", "KHONG_DUNG_MO_TA", "SAN_PHAM_HU_HONG", "DOI_SIZE_MAU", "LY_DO_KHAC"
    );

    public static final Set<String> VALID_REFUND_METHODS = Set.of(
            "CHUYEN_KHOAN", "VI_DIEN_TU", "TIEN_MAT", "DOI_HANG"
    );

    private static final Map<String, Set<String>> NORMAL_TRANSITIONS = Map.of(
            CHO_XAC_NHAN, Set.of(CHO_DUYET, TU_CHOI),
            CHO_DUYET, Set.of(DA_CHAP_NHAN, CHO_HOAN_TIEN, DA_TAO_DON_DOI, TU_CHOI),
            DA_CHAP_NHAN, Set.of(CHO_GUI_HANG, DANG_VAN_CHUYEN),
            CHO_GUI_HANG, Set.of(DANG_VAN_CHUYEN),
            DANG_VAN_CHUYEN, Set.of(DA_NHAN_HANG),
            DA_NHAN_HANG, Set.of(DANG_KIEM_TRA),
            DANG_KIEM_TRA, Set.of(CHO_HOAN_TIEN, DA_TAO_DON_DOI, TU_CHOI),
            CHO_HOAN_TIEN, Set.of(DA_HOAN_TIEN)
    );

    public static boolean canTransition(String from, String to, boolean hoanTienKhongTraHang) {
        if (from == null || to == null) return false;
        if (CHO_DUYET.equals(from) && CHO_HOAN_TIEN.equals(to)) {
            return hoanTienKhongTraHang;
        }
        return NORMAL_TRANSITIONS.getOrDefault(from, Set.of()).contains(to);
    }

    public static String label(String status) {
        if (status == null) return "";
        return switch (status) {
            case CHO_XAC_NHAN -> "Chờ xác nhận";
            case CHO_DUYET -> "Chờ duyệt";
            case DA_CHAP_NHAN -> "Đã chấp nhận";
            case CHO_GUI_HANG -> "Chờ gửi hàng";
            case DANG_VAN_CHUYEN -> "Đang vận chuyển";
            case DA_NHAN_HANG -> "Đã nhận hàng";
            case DANG_KIEM_TRA -> "Đang kiểm tra";
            case CHO_HOAN_TIEN -> "Chờ hoàn tiền";
            case DA_HOAN_TIEN -> "Đã hoàn tiền";
            case DA_TAO_DON_DOI -> "Đã tạo đơn đổi mới";
            case TU_CHOI -> "Từ chối";
            default -> status;
        };
    }

    public static String reasonLabel(String reason) {
        if (reason == null) return "";
        return switch (reason) {
            case "SAN_PHAM_LOI" -> "Sản phẩm bị lỗi";
            case "GIAO_SAI_SAN_PHAM" -> "Giao sai sản phẩm";
            case "KHONG_DUNG_MO_TA" -> "Sản phẩm không đúng mô tả";
            case "SAN_PHAM_HU_HONG" -> "Sản phẩm bị hư hỏng";
            case "DOI_SIZE_MAU" -> "Khách muốn đổi size / đổi màu";
            case "LY_DO_KHAC" -> "Lý do khác";
            default -> reason;
        };
    }

    public static String refundMethodLabel(String method) {
        if (method == null) return "";
        return switch (method) {
            case "CHUYEN_KHOAN" -> "Chuyển khoản ngân hàng";
            case "VI_DIEN_TU" -> "Ví điện tử";
            case "TIEN_MAT" -> "Tiền mặt tại cửa hàng";
            case "DOI_HANG" -> "Đổi sang sản phẩm/size/màu khác";
            default -> method;
        };
    }
}
