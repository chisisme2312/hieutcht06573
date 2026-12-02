package com.luonvuituoi.shop;

import com.luonvuituoi.shop.dto.AuthUser;
import com.luonvuituoi.shop.entity.*;
import com.luonvuituoi.shop.repository.*;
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
@DisplayName("Giai đoạn 3: Kiểm thử tích hợp Admin & Trang chủ trên DB test")
public class Phase3AdminAndCatalogIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private LoaiSanPhamRepository loaiSanPhamRepository;
    @Autowired private NhaCungCapRepository nhaCungCapRepository;
    @Autowired private ChatLieuRepository chatLieuRepository;
    @Autowired private CoAoRepository coAoRepository;
    @Autowired private MauSacRepository mauSacRepository;
    @Autowired private KichThuocRepository kichThuocRepository;
    @Autowired private SanPhamRepository sanPhamRepository;
    @Autowired private SanPhamChiTietRepository sanPhamChiTietRepository;
    @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager entityManager;

    private MockHttpSession adminSession;
    private MauSac mauDen;
    private KichThuoc sizeM;
    private LoaiSanPham loaiAoThun;
    private SanPham spUnder200;
    private SanPham spExact200;

    @BeforeEach
    void setupData() {
        adminSession = new MockHttpSession();
        adminSession.setAttribute(AuthServiceImpl.SESSION_USER_KEY, AuthUser.builder()
                .id(1)
                .hoTen("Admin Test")
                .vaiTro("ADMIN")
                .build());

        loaiAoThun = loaiSanPhamRepository.save(LoaiSanPham.builder().tenLoaiSanPham("Áo Thun").trangThai(true).build());
        NhaCungCap ncc = nhaCungCapRepository.save(NhaCungCap.builder().tenNhaCungCap("Luôn Vui Tươi").trangThai(true).build());
        ChatLieu cl = chatLieuRepository.save(ChatLieu.builder().tenChatLieu("Cotton 100%").trangThai(true).build());
        CoAo co = coAoRepository.save(CoAo.builder().tenCoAo("Cổ Tròn").trangThai(true).build());
        mauDen = mauSacRepository.save(MauSac.builder().tenMauSac("Đen").trangThai(true).build());
        sizeM = kichThuocRepository.save(KichThuoc.builder().tenKichThuoc("M").trangThai(true).build());

        spUnder200 = sanPhamRepository.save(SanPham.builder()
                .maSanPham("SP199")
                .tenSanPham("Áo Thun Giá Rẻ 199K")
                .loaiSanPham(loaiAoThun)
                .nhaCungCap(ncc)
                .chatLieu(cl)
                .coAo(co)
                .trangThai(true)
                .build());

        sanPhamChiTietRepository.save(SanPhamChiTiet.builder()
                .sanPham(spUnder200)
                .mauSac(mauDen)
                .kichThuoc(sizeM)
                .maSanPhamChiTiet("SP199-DEN-M")
                .giaBan(BigDecimal.valueOf(199000))
                .giaBanBanDau(BigDecimal.valueOf(220000))
                .soLuongTon(10)
                .trangThai(true)
                .build());

        spExact200 = sanPhamRepository.save(SanPham.builder()
                .maSanPham("SP200")
                .tenSanPham("Áo Thun Đúng 200K")
                .loaiSanPham(loaiAoThun)
                .nhaCungCap(ncc)
                .chatLieu(cl)
                .coAo(co)
                .trangThai(true)
                .build());

        sanPhamChiTietRepository.save(SanPhamChiTiet.builder()
                .sanPham(spExact200)
                .mauSac(mauDen)
                .kichThuoc(sizeM)
                .maSanPhamChiTiet("SP200-DEN-M")
                .giaBan(BigDecimal.valueOf(200000))
                .giaBanBanDau(BigDecimal.valueOf(200000))
                .soLuongTon(10)
                .trangThai(true)
                .build());

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    @DisplayName("Trang chủ render DTO thành công với HTTP 200")
    void testHomePageRendersSuccessfully() throws Exception {
        String html = mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(html.contains("199K"));
        assertTrue(html.contains("200K"));
    }

    @Test
    @DisplayName("Bộ lọc Dưới 200K không được chứa sản phẩm từ 200.000đ trở lên")
    void testFilterUnder200kExcludes200k() throws Exception {
        String html = mockMvc.perform(get("/san-pham").param("mucGia", "duoi-200k"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(html.contains("/san-pham/" + spUnder200.getId()));
        assertFalse(html.contains("/san-pham/" + spExact200.getId()));
    }

    @Test
    @DisplayName("Admin validate: Không cho lưu sản phẩm rỗng mã hoặc giá âm")
    void testAdminProductValidation() throws Exception {
        mockMvc.perform(post("/admin/san-pham/luu")
                        .session(adminSession).with(csrf())
                        .param("maSanPham", "   ")
                        .param("tenSanPham", "Áo Test"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("loi", containsString("Mã sản phẩm không được để trống")));

        mockMvc.perform(post("/admin/san-pham/luu")
                        .session(adminSession).with(csrf())
                        .param("maSanPham", "NEG01")
                        .param("tenSanPham", "Áo Giá Âm")
                        .param("giaBan", "-50000"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("loi", containsString("Giá bán không được nhỏ hơn 0")));
    }

    @Test
    @DisplayName("Admin validate biến thể: Không cho nhập giá âm hoặc URL ảnh không hợp lệ")
    void testAdminVariantAndImageValidation() throws Exception {
        mockMvc.perform(post("/admin/san-pham/bien-the/luu")
                        .session(adminSession).with(csrf())
                        .param("sanPhamId", spUnder200.getId().toString())
                        .param("mauSac.id", mauDen.getId().toString())
                        .param("kichThuoc.id", sizeM.getId().toString())
                        .param("giaBan", "-10000")
                        .param("soLuongTon", "5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("loi", containsString("Giá bán không được âm")));

        mockMvc.perform(post("/admin/san-pham/anh/them")
                        .session(adminSession).with(csrf())
                        .param("sanPhamId", spUnder200.getId().toString())
                        .param("anhUrl", "javascript:alert(1)"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("loi", containsString("URL ảnh không hợp lệ")));
    }

    @Test
    @DisplayName("Xóa thuộc tính đang được sản phẩm sử dụng -> Báo lỗi rõ ràng, không văng 500")
    void testDeleteAttributeInUseShowsFriendlyError() throws Exception {
        mockMvc.perform(post("/admin/thuoc-tinh/mau-sac/delete/" + mauDen.getId())
                        .session(adminSession).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("loi"));
    }

    @Test
    @DisplayName("Xuất Excel sản phẩm trả về HTTP 200 với định dạng xlsx")
    void testExportExcel() throws Exception {
        mockMvc.perform(get("/admin/san-pham/xuat-excel").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("spreadsheetml.sheet")));
    }

    @Test
    @DisplayName("Trang Tạo mã giảm giá mới render đầy đủ nội dung form")
    void testAdminCreateVoucherFormRenders() throws Exception {
        mockMvc.perform(get("/admin/giam-gia/them-moi").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lưu Mã Giảm Giá")))
                .andExpect(content().string(containsString("Tạo Mã Giảm Giá Mới")));
    }
}
