package com.luonvuituoi.shop;

import com.luonvuituoi.shop.dto.AuthUser;
import com.luonvuituoi.shop.entity.*;
import com.luonvuituoi.shop.repository.*;
import com.luonvuituoi.shop.service.DiaChiService;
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
import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("Phần A: Kiểm thử Địa chỉ nhận hàng tại trang thanh toán trên DB test")
public class PartACheckoutAddressIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private KhachHangRepository khachHangRepository;
    @Autowired private Dcrepository dcrepository;
    @Autowired private HoaDonRepository hoaDonRepository;
    @Autowired private GioHangService gioHangService;
    @Autowired private SanPhamRepository sanPhamRepository;
    @Autowired private SanPhamChiTietRepository sanPhamChiTietRepository;
    @Autowired private LoaiSanPhamRepository loaiSanPhamRepository;
    @Autowired private NhaCungCapRepository nhaCungCapRepository;
    @Autowired private ChatLieuRepository chatLieuRepository;
    @Autowired private CoAoRepository coAoRepository;
    @Autowired private MauSacRepository mauSacRepository;
    @Autowired private KichThuocRepository kichThuocRepository;

    private KhachHang khA;
    private KhachHang khB;
    private DiaChi dcA;
    private DiaChi dcB;
    private SanPhamChiTiet spct;

    @BeforeEach
    void setup() {
        khA = khachHangRepository.save(KhachHang.builder()
                .maKhachHang("KH_A")
                .hoTen("Khách A")
                .soDienThoai("0989111222")
                .email("a@test.com")
                .matKhau("hash")
                .trangThai(true)
                .build());

        khB = khachHangRepository.save(KhachHang.builder()
                .maKhachHang("KH_B")
                .hoTen("Khách B")
                .soDienThoai("0989333444")
                .email("b@test.com")
                .matKhau("hash")
                .trangThai(true)
                .build());

        dcA = dcrepository.save(DiaChi.builder()
                .khachHang(khA)
                .duong("Số 10")
                .xaPhuong("Phường Dịch Vọng")
                .quanHuyen("Quận Cầu Giấy")
                .tinhThanhPho("Thành phố Hà Nội")
                .macDinh(true)
                .build());

        dcB = dcrepository.save(DiaChi.builder()
                .khachHang(khB)
                .duong("Số 20")
                .xaPhuong("Phường Bến Nghé")
                .quanHuyen("Quận 1")
                .tinhThanhPho("Thành phố Hồ Chí Minh")
                .macDinh(true)
                .build());

        LoaiSanPham lsp = loaiSanPhamRepository.save(LoaiSanPham.builder().tenLoaiSanPham("Áo").trangThai(true).build());
        NhaCungCap ncc = nhaCungCapRepository.save(NhaCungCap.builder().tenNhaCungCap("LVT").trangThai(true).build());
        ChatLieu cl = chatLieuRepository.save(ChatLieu.builder().tenChatLieu("Cotton").trangThai(true).build());
        CoAo ca = coAoRepository.save(CoAo.builder().tenCoAo("Tròn").trangThai(true).build());
        MauSac ms = mauSacRepository.save(MauSac.builder().tenMauSac("Đen").trangThai(true).build());
        KichThuoc kt = kichThuocRepository.save(KichThuoc.builder().tenKichThuoc("M").trangThai(true).build());
        SanPham sp = sanPhamRepository.save(SanPham.builder()
                .maSanPham("PA_SP1").tenSanPham("Áo PA")
                .loaiSanPham(lsp).nhaCungCap(ncc).chatLieu(cl).coAo(ca).trangThai(true).build());
        spct = sanPhamChiTietRepository.save(SanPhamChiTiet.builder()
                .sanPham(sp).mauSac(ms).kichThuoc(kt)
                .maSanPhamChiTiet("PA_SP1-D-M")
                .giaBan(BigDecimal.valueOf(200000))
                .giaBanBanDau(BigDecimal.valueOf(200000))
                .soLuongTon(10).trangThai(true).build());
    }

    private MockHttpSession sessionOf(KhachHang kh) {
        MockHttpSession s = new MockHttpSession();
        s.setAttribute(AuthServiceImpl.SESSION_USER_KEY, AuthUser.builder()
                .id(kh.getId())
                .hoTen(kh.getHoTen())
                .soDienThoai(kh.getSoDienThoai())
                .email(kh.getEmail())
                .vaiTro("CUSTOMER")
                .build());
        return s;
    }

    @Test
    @DisplayName("1. Hàm ghép chuỗi địa chỉ dùng chung loại bỏ dấu phẩy thừa và phần rỗng")
    void testSharedAddressFormatter() {
        String formatted = DiaChiService.formatFullAddress(
                "tôi đẹp trai,, ",
                "Phường Dịch Vọng",
                "   ",
                "Thành phố Hà Nội,"
        );
        assertEquals("tôi đẹp trai, Phường Dịch Vọng, Thành phố Hà Nội", formatted);
        assertFalse(formatted.contains(",,"));
    }

    @Test
    @DisplayName("2. Validate server: sđt sai, email sai, địa chỉ toàn khoảng trắng, quận không thuộc tỉnh đều bị từ chối")
    void testServerValidationRejectsInvalidInputs() throws Exception {
        MockHttpSession s = sessionOf(khA);

        mockMvc.perform(post("/api/tai-khoan/dia-chi/cap-nhat").session(s).with(csrf())
                        .param("hoTen", "   ")
                        .param("soDienThoai", "123")
                        .param("email", "bad-email")
                        .param("tinhThanhPho", "Thành phố Hà Nội")
                        .param("quanHuyen", "Quận 1") // Không thuộc Hà Nội
                        .param("xaPhuong", "Phường Bến Nghé")
                        .param("duong", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errors.hoTen").exists())
                .andExpect(jsonPath("$.errors.soDienThoai").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.duong").exists())
                .andExpect(jsonPath("$.errors.quanHuyen", containsString("không thuộc")));
    }

    @Test
    @DisplayName("3. Kiểm tra quyền sở hữu: Khách A sửa diaChiId của Khách B -> 403 Forbidden")
    void testOwnershipCheckBlocksEditingOtherUserAddress() throws Exception {
        MockHttpSession sA = sessionOf(khA);

        mockMvc.perform(post("/api/tai-khoan/dia-chi/cap-nhat").session(sA).with(csrf())
                        .param("diaChiId", dcB.getId().toString())
                        .param("hoTen", "Hacker")
                        .param("soDienThoai", "0989111222")
                        .param("tinhThanhPho", "Thành phố Hà Nội")
                        .param("quanHuyen", "Quận Cầu Giấy")
                        .param("xaPhuong", "Phường Dịch Vọng")
                        .param("duong", "Số 99"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("4. Cập nhật địa chỉ hợp lệ -> Lưu vào địa chỉ mặc định và không thừa dấu phẩy")
    void testValidAddressUpdateSavesToDefault() throws Exception {
        MockHttpSession sA = sessionOf(khA);

        mockMvc.perform(post("/api/tai-khoan/dia-chi/cap-nhat").session(sA).with(csrf())
                        .param("hoTen", "Nguyễn Văn Mới")
                        .param("soDienThoai", "0989777888")
                        .param("email", "moi@test.com")
                        .param("tinhThanhPho", "Thành phố Hồ Chí Minh")
                        .param("quanHuyen", "Quận 1")
                        .param("xaPhuong", "Phường Bến Nghé")
                        .param("duong", "Số 55 Lê Lợi,"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.diaChi").value("Số 55 Lê Lợi, Phường Bến Nghé, Quận 1, Thành phố Hồ Chí Minh"));

        DiaChi updated = dcrepository.findById(dcA.getId()).orElseThrow();
        assertEquals("Thành phố Hồ Chí Minh", updated.getTinhThanhPho());
        assertEquals("Quận 1", updated.getQuanHuyen());
        assertEquals("Phường Bến Nghé", updated.getXaPhuong());
    }

    @Test
    @DisplayName("5. Đặt hàng xong rồi đổi địa chỉ mặc định -> Đơn cũ vẫn giữ nguyên snapshot địa chỉ lúc đặt")
    void testOrderSnapshotPreservedWhenDefaultAddressChanges() throws Exception {
        MockHttpSession sA = sessionOf(khA);
        gioHangService.themSanPham(sA, spct.getId(), 1);

        mockMvc.perform(post("/dat-hang/xac-nhan").session(sA).with(csrf())
                        .param("hoTen", "Khách A")
                        .param("soDienThoai", "0989111222")
                        .param("diaChi", "Số 10, Phường Dịch Vọng, Quận Cầu Giấy, Thành phố Hà Nội")
                        .param("phuongThucThanhToan", "COD"))
                .andExpect(status().is3xxRedirection());

        HoaDon oldOrder = hoaDonRepository.findAll().get(0);
        String originalSnapshot = oldOrder.getDiaChiGiaoHang();
        assertTrue(originalSnapshot.contains("Số 10, Phường Dịch Vọng, Quận Cầu Giấy, Thành phố Hà Nội"));

        // Đổi địa chỉ mặc định sang TP.HCM
        mockMvc.perform(post("/api/tai-khoan/dia-chi/cap-nhat").session(sA).with(csrf())
                        .param("hoTen", "Khách A Mới")
                        .param("soDienThoai", "0989999000")
                        .param("tinhThanhPho", "Thành phố Hồ Chí Minh")
                        .param("quanHuyen", "Quận 1")
                        .param("xaPhuong", "Phường Bến Nghé")
                        .param("duong", "Số 88 Đồng Khởi"))
                .andExpect(status().isOk());

        HoaDon reloadedOrder = hoaDonRepository.findById(oldOrder.getId()).orElseThrow();
        assertEquals(originalSnapshot, reloadedOrder.getDiaChiGiaoHang());
    }

    @Test
    @DisplayName("6. Địa chỉ chứa <script> -> Không gây XSS khi render trang thanh toán")
    void testAddressWithScriptTagIsEscaped() throws Exception {
        MockHttpSession sA = sessionOf(khA);
        gioHangService.themSanPham(sA, spct.getId(), 1);

        mockMvc.perform(post("/api/tai-khoan/dia-chi/cap-nhat").session(sA).with(csrf())
                        .param("hoTen", "Khách A")
                        .param("soDienThoai", "0989111222")
                        .param("tinhThanhPho", "Thành phố Hà Nội")
                        .param("quanHuyen", "Quận Cầu Giấy")
                        .param("xaPhuong", "Phường Dịch Vọng")
                        .param("duong", "<script>alert('xss')</script>"))
                .andExpect(status().isOk());

        String html = mockMvc.perform(get("/checkout").session(sA))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertFalse(html.contains("<script>alert('xss')</script>"));
    }
}
