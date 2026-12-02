package com.luonvuituoi.shop.controller.client;

import com.luonvuituoi.shop.dto.CartDto;
import com.luonvuituoi.shop.service.GioHangService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class InfoPageController {

    private final GioHangService gioHangService;

    private String renderInfoPage(String pageKey, String title, String subtitle, HttpSession session, Model model) {
        CartDto cart = gioHangService.getGioHang(session);
        model.addAttribute("cartCount", cart != null ? cart.getTongSoLuong() : 0);
        model.addAttribute("pageKey", pageKey);
        model.addAttribute("pageTitle", title);
        model.addAttribute("pageSubtitle", subtitle);
        return "client/thong-tin";
    }

    @GetMapping("/gioi-thieu")
    public String gioiThieu(HttpSession session, Model model) {
        return renderInfoPage(
                "gioi-thieu",
                "Giới Thiệu Luôn Vui Tươi Shop",
                "Thương hiệu thời trang nam hiện đại, trẻ trung và chất lượng cao",
                session, model
        );
    }

    @GetMapping("/tuyen-dung")
    public String tuyenDung(HttpSession session, Model model) {
        return renderInfoPage(
                "tuyen-dung",
                "Tuyển Dụng",
                "Gia nhập đội ngũ trẻ trung, năng động tại Luôn Vui Tươi Shop",
                session, model
        );
    }

    @GetMapping("/tin-tuc")
    public String tinTuc(HttpSession session, Model model) {
        return renderInfoPage(
                "tin-tuc",
                "Tin Tức Thời Trang",
                "Xu hướng phối đồ nam & bộ sưu tập mới nhất 2026",
                session, model
        );
    }

    @GetMapping("/he-thong-cua-hang")
    public String heThongCuaHang(HttpSession session, Model model) {
        return renderInfoPage(
                "he-thong-cua-hang",
                "Hệ Thống Cửa Hàng",
                "Trải nghiệm mua sắm trực tiếp tại các showroom Luôn Vui Tươi Shop",
                session, model
        );
    }

    @GetMapping("/chinh-sach-doi-tra")
    public String chinhSachDoiTra(HttpSession session, Model model) {
        return renderInfoPage(
                "chinh-sach-doi-tra",
                "Chính Sách Đổi Trả 15 Ngày",
                "Mua sắm an tâm — hỗ trợ đổi size, đổi mẫu nhanh chóng trong 15 ngày",
                session, model
        );
    }

    @GetMapping("/chinh-sach-bao-hanh")
    public String chinhSachBaoHanh(HttpSession session, Model model) {
        return renderInfoPage(
                "chinh-sach-bao-hanh",
                "Chính Sách Bảo Hành Sản Phẩm",
                "Cam kết chất lượng đường may, hình in và phụ kiện trọn vẹn",
                session, model
        );
    }

    @GetMapping("/chinh-sach-van-chuyen")
    public String chinhSachVanChuyen(HttpSession session, Model model) {
        return renderInfoPage(
                "chinh-sach-van-chuyen",
                "Chính Sách Vận Chuyển & COD",
                "Giao hàng toàn quốc — miễn phí vận chuyển cho đơn từ 399.000đ",
                session, model
        );
    }

    @GetMapping("/huong-dan-chon-size")
    public String huongDanChonSize(HttpSession session, Model model) {
        return renderInfoPage(
                "huong-dan-chon-size",
                "Hướng Dẫn Chọn Size Áo Chuẩn",
                "Bảng thông số chiều cao & cân nặng chuẩn form nam Việt Nam",
                session, model
        );
    }
}
