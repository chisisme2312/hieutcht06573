package com.luonvuituoi.shop;

import com.luonvuituoi.shop.dto.AuthUser;
import com.luonvuituoi.shop.entity.*;
import com.luonvuituoi.shop.repository.*;
import com.luonvuituoi.shop.service.AuthService;
import com.luonvuituoi.shop.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("Giai đoạn 4: Kiểm thử Bảo mật (BCrypt, Phân quyền, CSRF, POST-only, XSS)")
public class Phase4SecurityIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private AuthService authService;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private NhanVienRepository nhanVienRepository;
    @Autowired private VaiTroRepository vaiTroRepository;
    @Autowired private SanPhamRepository sanPhamRepository;
    @Autowired private LoaiSanPhamRepository loaiSanPhamRepository;
    @Autowired private NhaCungCapRepository nhaCungCapRepository;
    @Autowired private ChatLieuRepository chatLieuRepository;
    @Autowired private CoAoRepository coAoRepository;

    private SanPham xssProduct;

    @BeforeEach
    void setup() {
        VaiTro staffRole = vaiTroRepository.save(VaiTro.builder().tenVaiTro("STAFF").build());
        nhanVienRepository.save(NhanVien.builder()
                .maNhanVien("NV_PLAIN")
                .tenDangNhap("staff_plain")
                .matKhau("123456") // legacy plain-text
                .hoVaTen("Nhân Viên Cũ")
                .vaiTro(staffRole)
                .trangThai(true)
                .build());

        LoaiSanPham lsp = loaiSanPhamRepository.save(LoaiSanPham.builder().tenLoaiSanPham("Áo").trangThai(true).build());
        NhaCungCap ncc = nhaCungCapRepository.save(NhaCungCap.builder().tenNhaCungCap("LVT").trangThai(true).build());
        ChatLieu cl = chatLieuRepository.save(ChatLieu.builder().tenChatLieu("Cotton").trangThai(true).build());
        CoAo ca = coAoRepository.save(CoAo.builder().tenCoAo("Tròn").trangThai(true).build());

        xssProduct = sanPhamRepository.save(SanPham.builder()
                .maSanPham("XSS01")
                .tenSanPham("<script>alert('xss-title')</script>")
                .moTa("<script>alert('xss-desc')</script>")
                .loaiSanPham(lsp)
                .nhaCungCap(ncc)
                .chatLieu(cl)
                .coAo(ca)
                .trangThai(true)
                .build());
    }

    @Test
    @DisplayName("1. Đăng nhập tự động nâng cấp mật khẩu plain-text cũ sang BCrypt hash")
    void testLoginUpgradesPlainTextPasswordToBcrypt() {
        AuthUser user = authService.login("staff_plain", "123456");
        assertNotNull(user);
        assertEquals("STAFF", user.getVaiTro());

        NhanVien updated = nhanVienRepository.findByTenDangNhap("staff_plain").orElseThrow();
        assertTrue(updated.getMatKhau().startsWith("$2a$") || updated.getMatKhau().startsWith("$2b$"));
        assertTrue(passwordEncoder.matches("123456", updated.getMatKhau()));
    }

    @Test
    @DisplayName("2. Phân quyền: Chưa đăng nhập / Khách hàng / STAFF không vào được /admin/nhan-vien")
    void testRoleBasedAccessControl() throws Exception {
        // Chưa đăng nhập -> redirect /login
        mockMvc.perform(get("/admin"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/login*"));

        // Khách hàng -> redirect /?error=access_denied
        MockHttpSession customerSession = new MockHttpSession();
        customerSession.setAttribute(AuthServiceImpl.SESSION_USER_KEY,
                AuthUser.builder().id(99).vaiTro("CUSTOMER").build());
        mockMvc.perform(get("/admin").session(customerSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/?error=access_denied"));

        // STAFF -> được vào /admin nhưng bị chặn ở /admin/nhan-vien
        MockHttpSession staffSession = new MockHttpSession();
        staffSession.setAttribute(AuthServiceImpl.SESSION_USER_KEY,
                AuthUser.builder().id(2).vaiTro("STAFF").build());
        mockMvc.perform(get("/admin/nhan-vien").session(staffSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin?error=access_denied"));
    }

    @Test
    @DisplayName("3. CSRF bảo vệ: POST không có CSRF token bị từ chối 403, có CSRF token thành công")
    void testCsrfProtectionAndPostOnlyDelete() throws Exception {
        MockHttpSession adminSession = new MockHttpSession();
        adminSession.setAttribute(AuthServiceImpl.SESSION_USER_KEY,
                AuthUser.builder().id(1).vaiTro("ADMIN").build());

        // POST không có CSRF -> 403 Forbidden
        mockMvc.perform(post("/admin/san-pham/xoa/" + xssProduct.getId()).session(adminSession))
                .andExpect(status().isForbidden());

        // POST có CSRF -> 302 Redirect thành công
        mockMvc.perform(post("/admin/san-pham/xoa/" + xssProduct.getId()).session(adminSession).with(csrf()))
                .andExpect(status().is3xxRedirection());

        // GET vào endpoint xóa -> không còn cho phép (405 Method Not Allowed)
        mockMvc.perform(get("/admin/san-pham/xoa/" + xssProduct.getId()).session(adminSession))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    @DisplayName("4. Chống XSS: <script> trong tên và mô tả sản phẩm phải được escape khi render")
    void testXssEscapingInProductDetail() throws Exception {
        String html = mockMvc.perform(get("/san-pham/" + xssProduct.getId()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertFalse(html.contains("<script>alert('xss-title')</script>"));
        assertFalse(html.contains("<script>alert('xss-desc')</script>"));
        assertTrue(html.contains("&lt;script&gt;alert(&#39;xss-desc&#39;)&lt;/script&gt;")
                || html.contains("&lt;script&gt;alert(&apos;xss-desc&apos;)&lt;/script&gt;"));
    }
}
