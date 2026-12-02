package com.luonvuituoi.shop;

import com.luonvuituoi.shop.dto.AuthUser;
import com.luonvuituoi.shop.dto.CartDto;
import com.luonvuituoi.shop.dto.CartItemDto;
import com.luonvuituoi.shop.entity.*;
import com.luonvuituoi.shop.repository.*;
import com.luonvuituoi.shop.service.GioHangService;
import com.luonvuituoi.shop.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("Giai đoạn 5: Kiểm thử đầy đủ Voucher, Freeship & Thanh toán trên DB test")
public class Phase5VoucherAndCheckoutTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private GioHangService gioHangService;
    @Autowired private GiamGiaRepository giamGiaRepository;
    @Autowired private KhachHangRepository khachHangRepository;
    @Autowired private HoaDonRepository hoaDonRepository;
    @Autowired private SanPhamRepository sanPhamRepository;
    @Autowired private SanPhamChiTietRepository sanPhamChiTietRepository;
    @Autowired private LoaiSanPhamRepository loaiSanPhamRepository;
    @Autowired private NhaCungCapRepository nhaCungCapRepository;
    @Autowired private ChatLieuRepository chatLieuRepository;
    @Autowired private CoAoRepository coAoRepository;
    @Autowired private MauSacRepository mauSacRepository;
    @Autowired private KichThuocRepository kichThuocRepository;

    private GiamGia vc200k;
    private GiamGia vcFixed30k;
    private GiamGia vcExpired;
    private GiamGia vcOneUse;
    private KhachHang khachHang;
    private SanPhamChiTiet spct;

    @BeforeEach
    void setup() {
        vc200k = giamGiaRepository.save(GiamGia.builder()
                .maGiamGia("VUITUOI10")
                .tenGiamGia("Giảm 10% đơn từ 200k")
                .loaiGiamGia(1)
                .giaTriGiam(BigDecimal.valueOf(10))
                .giaTriToiThieu(BigDecimal.valueOf(200000))
                .toiDaGiamGia(BigDecimal.valueOf(50000))
                .soLuong(10)
                .ngayBatDau(LocalDateTime.now().minusDays(1))
                .ngayKetThuc(LocalDateTime.now().plusDays(5))
                .trangThai(true)
                .build());

        vcFixed30k = giamGiaRepository.save(GiamGia.builder()
                .maGiamGia("GIAM30K")
                .tenGiamGia("Giảm 30k")
                .loaiGiamGia(2)
                .giaTriGiam(BigDecimal.valueOf(30000))
                .giaTriToiThieu(BigDecimal.valueOf(200000))
                .toiDaGiamGia(BigDecimal.valueOf(30000))
                .soLuong(5)
                .ngayBatDau(LocalDateTime.now().minusDays(1))
                .ngayKetThuc(LocalDateTime.now().plusDays(5))
                .trangThai(true)
                .build());

        vcExpired = giamGiaRepository.save(GiamGia.builder()
                .maGiamGia("HETHAN")
                .tenGiamGia("Hết hạn")
                .loaiGiamGia(2)
                .giaTriGiam(BigDecimal.valueOf(20000))
                .giaTriToiThieu(BigDecimal.valueOf(100000))
                .soLuong(5)
                .ngayBatDau(LocalDateTime.now().minusDays(10))
                .ngayKetThuc(LocalDateTime.now().minusDays(1))
                .trangThai(true)
                .build());

        vcOneUse = giamGiaRepository.save(GiamGia.builder()
                .maGiamGia("ONETIME")
                .tenGiamGia("Còn 1 lượt")
                .loaiGiamGia(2)
                .giaTriGiam(BigDecimal.valueOf(25000))
                .giaTriToiThieu(BigDecimal.valueOf(200000))
                .soLuong(1)
                .ngayBatDau(LocalDateTime.now().minusDays(1))
                .ngayKetThuc(LocalDateTime.now().plusDays(5))
                .trangThai(true)
                .build());

        khachHang = khachHangRepository.save(KhachHang.builder()
                .maKhachHang("KH_P5")
                .hoTen("Nguyễn Thanh Toán")
                .soDienThoai("0901234567")
                .email("p5@test.com")
                .matKhau("hashed")
                .trangThai(true)
                .build());

        LoaiSanPham lsp = loaiSanPhamRepository.save(LoaiSanPham.builder().tenLoaiSanPham("Áo").trangThai(true).build());
        NhaCungCap ncc = nhaCungCapRepository.save(NhaCungCap.builder().tenNhaCungCap("LVT").trangThai(true).build());
        ChatLieu cl = chatLieuRepository.save(ChatLieu.builder().tenChatLieu("Cotton").trangThai(true).build());
        CoAo ca = coAoRepository.save(CoAo.builder().tenCoAo("Tròn").trangThai(true).build());
        MauSac ms = mauSacRepository.save(MauSac.builder().tenMauSac("Trắng").trangThai(true).build());
        KichThuoc kt = kichThuocRepository.save(KichThuoc.builder().tenKichThuoc("L").trangThai(true).build());

        SanPham sp = sanPhamRepository.save(SanPham.builder()
                .maSanPham("P5_SP1")
                .tenSanPham("Áo Thun P5")
                .loaiSanPham(lsp)
                .nhaCungCap(ncc)
                .chatLieu(cl)
                .coAo(ca)
                .trangThai(true)
                .build());

        spct = sanPhamChiTietRepository.save(SanPhamChiTiet.builder()
                .sanPham(sp)
                .mauSac(ms)
                .kichThuoc(kt)
                .maSanPhamChiTiet("P5_SP1-T-L")
                .giaBan(BigDecimal.valueOf(250000))
                .giaBanBanDau(BigDecimal.valueOf(250000))
                .soLuongTon(10)
                .trangThai(true)
                .build());
    }

    private CartDto cartWithAmount(long amount) {
        CartDto cart = new CartDto();
        if (amount > 0) {
            cart.getItems().add(CartItemDto.builder()
                    .sanPhamChiTietId(1)
                    .tenSanPham("SP Test")
                    .giaBan(BigDecimal.valueOf(amount))
                    .soLuong(1)
                    .build());
        }
        return cart;
    }

    @Test
    @DisplayName("Ca biên giá trị đơn hàng: 0đ, 199.999đ, 200.000đ, 200.001đ, 500.000đ")
    void testVoucherBoundaryAmounts() {
        // 0đ -> không áp dụng
        assertThrows(IllegalArgumentException.class, () -> cartWithAmount(0).apDungVoucher(vc200k));
        // 199.999đ -> không áp dụng
        assertThrows(IllegalArgumentException.class, () -> cartWithAmount(199999).apDungVoucher(vc200k));

        // 200.000đ -> áp dụng (giảm 10% = 20.000đ, ship 30.000đ -> tổng 210.000đ)
        CartDto c200 = cartWithAmount(200000);
        c200.apDungVoucher(vc200k);
        assertEquals(0, BigDecimal.valueOf(20000).compareTo(c200.getTienGiam()));
        assertEquals(0, BigDecimal.valueOf(210000).compareTo(c200.getTongTien()));

        // 200.001đ -> áp dụng (giảm 10% làm tròn = 20.000đ)
        CartDto c200_1 = cartWithAmount(200001);
        c200_1.apDungVoucher(vc200k);
        assertEquals("VUITUOI10", c200_1.getMaVoucher());

        // 500.000đ -> áp dụng (10% = 50.000đ, freeship -> tổng 450.000đ)
        CartDto c500 = cartWithAmount(500000);
        c500.apDungVoucher(vc200k);
        assertEquals(0, BigDecimal.valueOf(50000).compareTo(c500.getTienGiam()));
        assertEquals(0, BigDecimal.valueOf(450000).compareTo(c500.getTongTien()));
    }

    @Test
    @DisplayName("Freeship biên 398.999đ (ship 30k) và 399.000đ (ship 0đ)")
    void testFreeshipBoundary() {
        CartDto cUnder = cartWithAmount(398999);
        assertEquals(0, BigDecimal.valueOf(30000).compareTo(cUnder.getPhiVanChuyen()));

        CartDto cExact = cartWithAmount(399000);
        assertEquals(0, BigDecimal.ZERO.compareTo(cExact.getPhiVanChuyen()));
    }

    @Test
    @DisplayName("Áp hai voucher cùng lúc -> Voucher mới thay thế voucher cũ, không cộng dồn")
    void testOnlyOneVoucherAppliedAtATime() {
        CartDto cart = cartWithAmount(300000);
        cart.apDungVoucher(vc200k);
        assertEquals("VUITUOI10", cart.getMaVoucher());

        cart.apDungVoucher(vcFixed30k);
        assertEquals("GIAM30K", cart.getMaVoucher());
        assertEquals(0, BigDecimal.valueOf(30000).compareTo(cart.getTienGiam()));
    }

    @Test
    @DisplayName("Mã có khoảng trắng và sai hoa-thường vẫn áp dụng được qua Service")
    void testVoucherWhitespaceAndCaseInsensitive() {
        MockHttpSession session = new MockHttpSession();
        gioHangService.themSanPham(session, spct.getId(), 1); // 250.000đ

        CartDto cart = gioHangService.apDungVoucher(session, "  vuituoi10  ");
        assertEquals("VUITUOI10", cart.getMaVoucher());
        assertEquals(0, BigDecimal.valueOf(25000).compareTo(cart.getTienGiam()));
    }

    @Test
    @DisplayName("Đặt hàng thành công trừ tồn kho, trừ lượt voucher, và bấm đặt hàng 2 lần không tạo đơn trùng")
    void testCheckoutDeductsStockAndPreventsDoubleSubmit() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthServiceImpl.SESSION_USER_KEY, AuthUser.builder()
                .id(khachHang.getId())
                .hoTen(khachHang.getHoTen())
                .vaiTro("CUSTOMER")
                .build());

        gioHangService.themSanPham(session, spct.getId(), 2); // 2 x 250.000 = 500.000đ (freeship)
        gioHangService.apDungVoucher(session, "ONETIME");

        long orderCountBefore = hoaDonRepository.count();

        // Lần bấm 1 -> Đặt hàng thành công
        mockMvc.perform(post("/dat-hang/xac-nhan")
                        .session(session).with(csrf())
                        .param("hoTen", "Nguyễn Thanh Toán")
                        .param("soDienThoai", "0901234567")
                        .param("diaChi", "Số 1 Đại Cồ Việt, Hà Nội")
                        .param("phuongThucThanhToan", "COD"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/dat-hang/thanh-cong/*"));

        assertEquals(orderCountBefore + 1, hoaDonRepository.count());

        // Tồn kho đã bị trừ từ 10 xuống 8
        SanPhamChiTiet updatedSpct = sanPhamChiTietRepository.findById(spct.getId()).orElseThrow();
        assertEquals(8, updatedSpct.getSoLuongTon());

        // Lượt voucher ONETIME giảm từ 1 xuống 0
        GiamGia updatedVc = giamGiaRepository.findById(vcOneUse.getId()).orElseThrow();
        assertEquals(0, updatedVc.getSoLuong());

        // Lần bấm 2 (double-submit) -> Giỏ hàng đã trống, bị chuyển hướng về /gio-hang, KHÔNG tạo đơn trùng!
        mockMvc.perform(post("/dat-hang/xac-nhan")
                        .session(session).with(csrf())
                        .param("hoTen", "Nguyễn Thanh Toán")
                        .param("soDienThoai", "0901234567")
                        .param("diaChi", "Số 1 Đại Cồ Việt, Hà Nội")
                        .param("phuongThucThanhToan", "COD"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/gio-hang"));

        assertEquals(orderCountBefore + 1, hoaDonRepository.count());

        // Dùng lại voucher ONETIME lần 2 (đã hết lượt) -> báo lỗi
        gioHangService.themSanPham(session, spct.getId(), 1);
        assertThrows(IllegalArgumentException.class, () -> gioHangService.apDungVoucher(session, "ONETIME"));
    }
}
