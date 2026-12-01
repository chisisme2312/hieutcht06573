package com.luonvuituoi.shop;

import com.luonvuituoi.shop.dto.CartDto;
import com.luonvuituoi.shop.dto.CartItemDto;
import com.luonvuituoi.shop.entity.GiamGia;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Unit Test: Logic Tính Tiền và Áp Dụng Voucher")
public class VoucherCalculationTest {

    private GiamGia voucher200kFixed;
    private GiamGia voucher200kPercent;
    private GiamGia voucherBigDiscount;
    private GiamGia voucherExpired;
    private GiamGia voucherZeroQuantity;

    @BeforeEach
    void setUp() {
        // Voucher giảm 50.000đ cho đơn từ 200.000đ
        voucher200kFixed = GiamGia.builder()
                .id(1)
                .maGiamGia("GIAM50K")
                .tenGiamGia("Giảm 50.000đ đơn từ 200k")
                .loaiGiamGia(2) // Giảm số tiền cố định
                .giaTriGiam(BigDecimal.valueOf(50000))
                .giaTriToiThieu(BigDecimal.valueOf(200000))
                .toiDaGiamGia(BigDecimal.valueOf(50000))
                .soLuong(10)
                .ngayBatDau(LocalDateTime.now().minusDays(1))
                .ngayKetThuc(LocalDateTime.now().plusDays(10))
                .trangThai(true)
                .build();

        // Voucher giảm 20% cho đơn từ 200.000đ, tối đa 100.000đ
        voucher200kPercent = GiamGia.builder()
                .id(2)
                .maGiamGia("GIAM20PT")
                .tenGiamGia("Giảm 20% đơn từ 200k")
                .loaiGiamGia(1) // Phần trăm
                .giaTriGiam(BigDecimal.valueOf(20))
                .giaTriToiThieu(BigDecimal.valueOf(200000))
                .toiDaGiamGia(BigDecimal.valueOf(100000))
                .soLuong(10)
                .ngayBatDau(LocalDateTime.now().minusDays(1))
                .ngayKetThuc(LocalDateTime.now().plusDays(10))
                .trangThai(true)
                .build();

        // Voucher giảm 1.000.000đ (lớn hơn giá trị đơn hàng)
        voucherBigDiscount = GiamGia.builder()
                .id(3)
                .maGiamGia("SUPER1M")
                .tenGiamGia("Giảm 1 triệu")
                .loaiGiamGia(2)
                .giaTriGiam(BigDecimal.valueOf(1000000))
                .giaTriToiThieu(BigDecimal.valueOf(200000))
                .soLuong(5)
                .ngayBatDau(LocalDateTime.now().minusDays(1))
                .ngayKetThuc(LocalDateTime.now().plusDays(10))
                .trangThai(true)
                .build();

        // Voucher hết hạn
        voucherExpired = GiamGia.builder()
                .id(4)
                .maGiamGia("EXPIRED")
                .tenGiamGia("Voucher đã hết hạn")
                .loaiGiamGia(2)
                .giaTriGiam(BigDecimal.valueOf(30000))
                .giaTriToiThieu(BigDecimal.valueOf(200000))
                .soLuong(10)
                .ngayBatDau(LocalDateTime.now().minusDays(10))
                .ngayKetThuc(LocalDateTime.now().minusDays(1))
                .trangThai(true)
                .build();

        // Voucher hết số lượng
        voucherZeroQuantity = GiamGia.builder()
                .id(5)
                .maGiamGia("HETLUOT")
                .tenGiamGia("Voucher hết lượt")
                .loaiGiamGia(2)
                .giaTriGiam(BigDecimal.valueOf(30000))
                .giaTriToiThieu(BigDecimal.valueOf(200000))
                .soLuong(0)
                .ngayBatDau(LocalDateTime.now().minusDays(1))
                .ngayKetThuc(LocalDateTime.now().plusDays(10))
                .trangThai(true)
                .build();
    }

    private CartItemDto createItem(int id, String name, BigDecimal price, int quantity) {
        return CartItemDto.builder()
                .sanPhamChiTietId(id)
                .tenSanPham(name)
                .giaBan(price)
                .soLuong(quantity)
                .build();
    }

    @Test
    @DisplayName("Ca 1: Đơn 199.999đ -> KHÔNG áp dụng voucher yêu cầu tối thiểu 200.000đ")
    void testVoucherDon199kFails() {
        CartDto cart = new CartDto();
        cart.getItems().add(createItem(1, "Áo Thun", BigDecimal.valueOf(199999), 1));

        assertEquals(BigDecimal.valueOf(199999), cart.getTamTinh());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            cart.apDungVoucher(voucher200kFixed);
        });

        assertTrue(ex.getMessage().contains("chưa đạt giá trị tối thiểu"));
        assertNull(cart.getMaVoucher());
        assertEquals(BigDecimal.ZERO, cart.getTienGiam());
    }

    @Test
    @DisplayName("Ca 2: Đơn 200.000đ -> Áp dụng voucher thành công")
    void testVoucherDon200kSucceeds() {
        CartDto cart = new CartDto();
        cart.getItems().add(createItem(1, "Áo Polo", BigDecimal.valueOf(200000), 1));

        assertEquals(BigDecimal.valueOf(200000), cart.getTamTinh());

        assertDoesNotThrow(() -> cart.apDungVoucher(voucher200kFixed));

        assertEquals("GIAM50K", cart.getMaVoucher());
        assertEquals(BigDecimal.valueOf(50000), cart.getTienGiam());

        // Phí ship cho đơn < 399.000đ là 30.000đ
        // Tổng tiền = 200.000 + 30.000 - 50.000 = 180.000đ
        assertEquals(BigDecimal.valueOf(180000), cart.getTongTien());
    }

    @Test
    @DisplayName("Ca 3: Đơn 500.000đ -> Áp dụng voucher phần trăm, tổng tiền tính đúng")
    void testVoucherDon500kSucceeds() {
        CartDto cart = new CartDto();
        cart.getItems().add(createItem(1, "Áo Sơ Mi", BigDecimal.valueOf(250000), 2));

        assertEquals(BigDecimal.valueOf(500000), cart.getTamTinh());

        // Giảm 20% của 500.000đ = 100.000đ
        assertDoesNotThrow(() -> cart.apDungVoucher(voucher200kPercent));

        assertEquals("GIAM20PT", cart.getMaVoucher());
        assertEquals(BigDecimal.valueOf(100000), cart.getTienGiam());

        // Đơn >= 399.000đ được freeship (phí ship = 0)
        // Tổng tiền = 500.000 + 0 - 100.000 = 400.000đ
        assertEquals(BigDecimal.valueOf(400000), cart.getTongTien());
    }

    @Test
    @DisplayName("Ca 4: Giảm giá lớn hơn tổng tiền -> Tổng tiền = 0 (hoặc phí ship), không âm")
    void testVoucherDiscountGreaterThanSubtotal() {
        CartDto cart = new CartDto();
        cart.getItems().add(createItem(1, "Áo Khoác", BigDecimal.valueOf(400000), 1));

        // Áp dụng voucher 1.000.000đ
        cart.apDungVoucher(voucherBigDiscount);

        // Tiền giảm capped at tamTinh = 400.000đ
        assertEquals(BigDecimal.valueOf(400000), cart.getTienGiam());

        // Đơn 400.000 >= 399.000 freeship => tổng = 0đ, không âm
        assertEquals(BigDecimal.ZERO, cart.getTongTien());
        assertTrue(cart.getTongTien().compareTo(BigDecimal.ZERO) >= 0);
    }

    @Test
    @DisplayName("Ca 5: Áp voucher rồi xóa bớt sản phẩm xuống dưới 200k -> Voucher tự động bị gỡ")
    void testRemoveItemAutoRemovesVoucher() {
        CartDto cart = new CartDto();
        cart.getItems().add(createItem(1, "Áo Thun 1", BigDecimal.valueOf(150000), 1));
        cart.getItems().add(createItem(2, "Áo Thun 2", BigDecimal.valueOf(100000), 1));

        // Subtotal = 250.000đ -> Áp voucher
        cart.apDungVoucher(voucher200kFixed);
        assertEquals("GIAM50K", cart.getMaVoucher());
        assertEquals(BigDecimal.valueOf(50000), cart.getTienGiam());

        // Xóa bớt sản phẩm 2 (100.000đ) -> Subtotal còn 150.000đ < 200.000đ
        cart.getItems().remove(1);
        cart.tinhLaiTien();

        // Voucher phải tự gỡ
        assertNull(cart.getMaVoucher());
        assertEquals(BigDecimal.ZERO, cart.getTienGiam());

        // Tổng tiền = 150.000 + 30.000 ship = 180.000đ
        assertEquals(BigDecimal.valueOf(180000), cart.getTongTien());
    }

    @Test
    @DisplayName("Ca 6: Áp voucher rồi tính lại nhiều lần / tải lại -> Tổng tiền không về 0")
    void testVoucherReloadDoesNotBecomeZero() {
        CartDto cart = new CartDto();
        cart.getItems().add(createItem(1, "Áo Polo", BigDecimal.valueOf(250000), 1));

        cart.apDungVoucher(voucher200kFixed);
        BigDecimal expectedTongTien = BigDecimal.valueOf(230000); // 250k + 30k ship - 50k

        // Gọi tinhLaiTien() và getTongTien() nhiều lần mô phỏng reload trang
        for (int i = 0; i < 5; i++) {
            cart.tinhLaiTien();
            assertEquals("GIAM50K", cart.getMaVoucher());
            assertEquals(BigDecimal.valueOf(50000), cart.getTienGiam());
            assertEquals(expectedTongTien, cart.getTongTien());
            assertNotEquals(BigDecimal.ZERO, cart.getTongTien());
        }
    }

    @Test
    @DisplayName("Ca 7: Voucher hết hạn hoặc hết lượt -> Báo lỗi rõ ràng")
    void testVoucherExpiredOrOutOfStockFails() {
        CartDto cart = new CartDto();
        cart.getItems().add(createItem(1, "Áo Sơ Mi", BigDecimal.valueOf(300000), 1));

        // Hết hạn
        IllegalArgumentException exExpired = assertThrows(IllegalArgumentException.class, () -> {
            cart.apDungVoucher(voucherExpired);
        });
        assertTrue(exExpired.getMessage().contains("đã hết hạn"));

        // Hết lượt
        IllegalArgumentException exZero = assertThrows(IllegalArgumentException.class, () -> {
            cart.apDungVoucher(voucherZeroQuantity);
        });
        assertTrue(exZero.getMessage().contains("đã hết lượt"));
    }
}
