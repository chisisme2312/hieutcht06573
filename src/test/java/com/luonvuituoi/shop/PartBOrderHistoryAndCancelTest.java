package com.luonvuituoi.shop;

import com.luonvuituoi.shop.dto.AuthUser;
import com.luonvuituoi.shop.entity.*;
import com.luonvuituoi.shop.repository.*;
import com.luonvuituoi.shop.service.OrderHistoryService;
import com.luonvuituoi.shop.service.impl.AuthServiceImpl;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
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
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("Phần B: Kiểm thử Lịch sử đơn hàng (Tab lọc) & Hủy đơn trên DB test")
public class PartBOrderHistoryAndCancelTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private EntityManagerFactory emf;
    @Autowired private OrderHistoryService orderHistoryService;
    @Autowired private KhachHangRepository khachHangRepository;
    @Autowired private HoaDonRepository hoaDonRepository;
    @Autowired private HoaDonChiTietRepository hoaDonChiTietRepository;
    @Autowired private SanPhamRepository sanPhamRepository;
    @Autowired private SanPhamChiTietRepository sanPhamChiTietRepository;
    @Autowired private GiamGiaRepository giamGiaRepository;
    @Autowired private LoaiSanPhamRepository loaiSanPhamRepository;
    @Autowired private NhaCungCapRepository nhaCungCapRepository;
    @Autowired private ChatLieuRepository chatLieuRepository;
    @Autowired private CoAoRepository coAoRepository;
    @Autowired private MauSacRepository mauSacRepository;
    @Autowired private KichThuocRepository kichThuocRepository;

    private KhachHang khA;
    private KhachHang khB;
    private SanPhamChiTiet spct;
    private GiamGia voucher;
    private HoaDon hdPending;
    private HoaDon hdShipping;
    private HoaDon hdCompleted;
    private HoaDon hdOtherUser;

    @BeforeEach
    void setup() {
        khA = khachHangRepository.save(KhachHang.builder()
                .maKhachHang("PB_A").hoTen("Khách A").soDienThoai("0977111222").email("pba@test.com").matKhau("h").trangThai(true).build());
        khB = khachHangRepository.save(KhachHang.builder()
                .maKhachHang("PB_B").hoTen("Khách B").soDienThoai("0977333444").email("pbb@test.com").matKhau("h").trangThai(true).build());

        LoaiSanPham lsp = loaiSanPhamRepository.save(LoaiSanPham.builder().tenLoaiSanPham("Áo").trangThai(true).build());
        NhaCungCap ncc = nhaCungCapRepository.save(NhaCungCap.builder().tenNhaCungCap("LVT").trangThai(true).build());
        ChatLieu cl = chatLieuRepository.save(ChatLieu.builder().tenChatLieu("Cotton").trangThai(true).build());
        CoAo ca = coAoRepository.save(CoAo.builder().tenCoAo("Tròn").trangThai(true).build());
        MauSac ms = mauSacRepository.save(MauSac.builder().tenMauSac("Đen").trangThai(true).build());
        KichThuoc kt = kichThuocRepository.save(KichThuoc.builder().tenKichThuoc("L").trangThai(true).build());

        SanPham sp = sanPhamRepository.save(SanPham.builder()
                .maSanPham("PB_SP").tenSanPham("Áo PB")
                .loaiSanPham(lsp).nhaCungCap(ncc).chatLieu(cl).coAo(ca).trangThai(true).build());

        spct = sanPhamChiTietRepository.save(SanPhamChiTiet.builder()
                .sanPham(sp).mauSac(ms).kichThuoc(kt)
                .maSanPhamChiTiet("PB_SP-D-L")
                .giaBan(BigDecimal.valueOf(200000)).giaBanBanDau(BigDecimal.valueOf(200000))
                .soLuongTon(5).trangThai(true).build());

        voucher = giamGiaRepository.save(GiamGia.builder()
                .maGiamGia("PB_VC")
                .tenGiamGia("VC PB")
                .loaiGiamGia(2)
                .giaTriGiam(BigDecimal.valueOf(20000))
                .giaTriToiThieu(BigDecimal.valueOf(100000))
                .soLuong(10)
                .ngayBatDau(LocalDateTime.now().minusDays(1))
                .ngayKetThuc(LocalDateTime.now().plusDays(5))
                .trangThai(true).build());

        hdPending = createOrder("ONL_PEND", khA, "Chờ xác nhận", true, voucher, 2);
        hdShipping = createOrder("ONL_SHIP", khA, "Đang giao hàng", false, null, 1);
        hdCompleted = createOrder("ONL_DONE", khA, "Đã hoàn thành", false, null, 1);
        hdOtherUser = createOrder("ONL_OTHER", khB, "Chờ xác nhận", false, null, 1);
    }

    private HoaDon createOrder(String code, KhachHang kh, String status, boolean banking, GiamGia gg, int qty) {
        HoaDon hd = hoaDonRepository.save(HoaDon.builder()
                .maHoaDon(code)
                .khachHang(kh)
                .giamGia(gg)
                .tienTruocGiam(BigDecimal.valueOf(200000L * qty))
                .phiGiaoHang(BigDecimal.ZERO)
                .tongTien(BigDecimal.valueOf(200000L * qty))
                .phuongThucThanhToan(banking)
                .hinhThucMuaHang(false)
                .diaChiGiaoHang("Số 10, Hà Nội")
                .trangThai(status)
                .ngayTao(LocalDateTime.now())
                .build());
        hoaDonChiTietRepository.save(HoaDonChiTiet.builder()
                .hoaDon(hd)
                .sanPhamChiTiet(spct)
                .maHoaDonChiTiet(code + "-1")
                .donGia(BigDecimal.valueOf(200000))
                .soLuong(qty)
                .build());
        return hd;
    }

    private MockHttpSession sessionOf(KhachHang kh) {
        MockHttpSession s = new MockHttpSession();
        s.setAttribute(AuthServiceImpl.SESSION_USER_KEY, AuthUser.builder()
                .id(kh.getId()).hoTen(kh.getHoTen()).vaiTro("CUSTOMER").build());
        return s;
    }

    @Test
    @DisplayName("1. Chưa đăng nhập truy cập /don-hang-cua-toi -> Chuyển hướng về /login")
    void testUnauthenticatedRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/don-hang-cua-toi"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?redirect=/don-hang-cua-toi"));
    }

    @Test
    @DisplayName("2. Các tab lọc đúng trạng thái, tab trống có thông báo, Khách A không thấy đơn Khách B")
    void testTabsFilterCorrectlyAndIsolateByCustomer() throws Exception {
        MockHttpSession sA = sessionOf(khA);

        String allHtml = mockMvc.perform(get("/don-hang-cua-toi").session(sA))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(allHtml.contains("ONL_PEND"));
        assertTrue(allHtml.contains("ONL_SHIP"));
        assertTrue(allHtml.contains("ONL_DONE"));
        assertFalse(allHtml.contains("ONL_OTHER")); // Không thấy đơn của Khách B

        String pendHtml = mockMvc.perform(get("/don-hang-cua-toi").param("trangThai", "cho-xac-nhan").session(sA))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(pendHtml.contains("ONL_PEND"));
        assertFalse(pendHtml.contains("ONL_SHIP"));

        String emptyCancelHtml = mockMvc.perform(get("/don-hang-cua-toi").param("trangThai", "da-huy").session(sA))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertFalse(emptyCancelHtml.contains("ONL_PEND"));
        assertTrue(emptyCancelHtml.contains("Chưa có đơn hàng nào"));
    }

    @Test
    @DisplayName("3. Hủy đơn Chờ xác nhận thành công: hoàn tồn kho, hoàn voucher, đánh dấu cần hoàn tiền, bấm 2 lần không hoàn 2 lần")
    void testCancelPendingOrderRestoresStockAndVoucherOnce() throws Exception {
        MockHttpSession sA = sessionOf(khA);

        // Lần 1: Hủy đơn ONL_PEND (SL=2, có voucher PB_VC, banking=true)
        mockMvc.perform(post("/don-hang-cua-toi/huy/" + hdPending.getId()).session(sA).with(csrf())
                        .param("lyDoChon", "Đổi ý không muốn mua nữa"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/don-hang-cua-toi?trangThai=da-huy"))
                .andExpect(flash().attributeExists("thongBaoThanhCong"));

        // Tồn kho 5 + 2 = 7
        assertEquals(7, sanPhamChiTietRepository.findById(spct.getId()).orElseThrow().getSoLuongTon());
        // Voucher 10 + 1 = 11
        assertEquals(11, giamGiaRepository.findById(voucher.getId()).orElseThrow().getSoLuong());

        HoaDon cancelled = hoaDonRepository.findById(hdPending.getId()).orElseThrow();
        assertEquals("Đã hủy", cancelled.getTrangThai());
        assertTrue(Boolean.TRUE.equals(cancelled.getCanHoanTien()));
        assertNotNull(cancelled.getNgayHuy());

        // Lần 2: Bấm hủy lại đơn đã hủy -> Bị từ chối, KHÔNG hoàn kho/voucher lần 2
        mockMvc.perform(post("/don-hang-cua-toi/huy/" + hdPending.getId()).session(sA).with(csrf())
                        .param("lyDoChon", "Bấm lại lần 2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("thongBaoLoi"));

        assertEquals(7, sanPhamChiTietRepository.findById(spct.getId()).orElseThrow().getSoLuongTon());
        assertEquals(11, giamGiaRepository.findById(voucher.getId()).orElseThrow().getSoLuong());
    }

    @Test
    @DisplayName("4. Từ chối hủy đơn Đang giao / Đã hoàn thành / đơn của người khác / lý do rỗng / quá dài")
    void testCancelValidationAndAuthorization() throws Exception {
        MockHttpSession sA = sessionOf(khA);

        // Hủy đơn Đang giao hàng
        mockMvc.perform(post("/don-hang-cua-toi/huy/" + hdShipping.getId()).session(sA).with(csrf())
                        .param("lyDoChon", "Không thích"))
                .andExpect(flash().attributeExists("thongBaoLoi"));
        assertEquals("Đang giao hàng", hoaDonRepository.findById(hdShipping.getId()).orElseThrow().getTrangThai());

        // Hủy đơn Đã hoàn thành
        mockMvc.perform(post("/don-hang-cua-toi/huy/" + hdCompleted.getId()).session(sA).with(csrf())
                        .param("lyDoChon", "Không thích"))
                .andExpect(flash().attributeExists("thongBaoLoi"));

        // Hủy đơn của Khách B
        mockMvc.perform(post("/don-hang-cua-toi/huy/" + hdOtherUser.getId()).session(sA).with(csrf())
                        .param("lyDoChon", "Phá"))
                .andExpect(flash().attributeExists("thongBaoLoi"));
        assertEquals("Chờ xác nhận", hoaDonRepository.findById(hdOtherUser.getId()).orElseThrow().getTrangThai());

        // Lý do rỗng & quá dài (> 300 ký tự)
        mockMvc.perform(post("/don-hang-cua-toi/huy/" + hdPending.getId()).session(sA).with(csrf())
                        .param("lyDoChon", "Khác")
                        .param("lyDoKhac", "   "))
                .andExpect(flash().attributeExists("thongBaoLoi"));

        mockMvc.perform(post("/don-hang-cua-toi/huy/" + hdPending.getId()).session(sA).with(csrf())
                        .param("lyDoChon", "Khác")
                        .param("lyDoKhac", "A".repeat(301)))
                .andExpect(flash().attributeExists("thongBaoLoi"));
    }

    @Test
    @DisplayName("5. Lý do hủy chứa <script> được escape XSS và Admin không thể duyệt đơn đã hủy")
    void testXssInCancelReasonAndAdminBlockedFromConfirmingCancelled() throws Exception {
        MockHttpSession sA = sessionOf(khA);

        mockMvc.perform(post("/don-hang-cua-toi/huy/" + hdPending.getId()).session(sA).with(csrf())
                        .param("lyDoChon", "Khác")
                        .param("lyDoKhac", "<script>alert('xss-cancel')</script>"))
                .andExpect(status().is3xxRedirection());

        String html = mockMvc.perform(get("/don-hang-cua-toi").param("trangThai", "da-huy").session(sA))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertFalse(html.contains("<script>alert('xss-cancel')</script>"));

        // Admin cố cập nhật đơn đã hủy sang Đã xác nhận -> bị chặn
        MockHttpSession adminSession = new MockHttpSession();
        adminSession.setAttribute(AuthServiceImpl.SESSION_USER_KEY, AuthUser.builder()
                .id(1).hoTen("Admin").vaiTro("ADMIN").build());
        mockMvc.perform(post("/admin/don-hang/cap-nhat-trang-thai").session(adminSession).with(csrf())
                        .param("id", hdPending.getId().toString())
                        .param("trangThaiMoi", "Đã xác nhận"))
                .andExpect(flash().attributeExists("error"));
        assertEquals("Đã hủy", hoaDonRepository.findById(hdPending.getId()).orElseThrow().getTrangThai());
    }

    @Test
    @DisplayName("6. Đo số câu SQL khi tải nhiều đơn hàng -> Đảm bảo không bị N+1")
    void testOrderHistoryQueryCountNoNPlusOne() {
        for (int i = 1; i <= 6; i++) {
            createOrder("ONL_BATCH_" + i, khA, "Chờ xác nhận", false, null, 1);
        }

        SessionFactory sf = emf.unwrap(SessionFactory.class);
        Statistics stats = sf.getStatistics();
        stats.clear();

        var page = orderHistoryService.getCustomerOrderHistory(khA.getId(), "tat-ca", 0, 10);
        long queryCount = stats.getPrepareStatementCount();

        assertTrue(page.getContent().size() >= 8);
        // Chỉ tốn 4-5 câu SQL cố định (count + page + batch items + batch images), KHÔNG tăng theo N đơn!
        assertTrue(queryCount <= 6, "Quá nhiều câu SQL (" + queryCount + "), có dấu hiệu N+1!");
    }
}
