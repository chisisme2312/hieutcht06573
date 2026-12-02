// @ts-check
const { test, expect } = require('@playwright/test');

const BASE_URL = process.env.E2E_BASE_URL || 'http://localhost:8080';
test.use({ baseURL: BASE_URL });

test.describe('Phần A & Phần B: Địa chỉ Checkout + Lịch sử & Hủy đơn', () => {

  test('Phần A & B: Đổi địa chỉ liên kết 3 cấp không reload -> Đặt hàng -> Xem tab & Hủy đơn', async ({ page }) => {
    const suffix = Date.now().toString().slice(-6);
    const phone = `0944${suffix}`;
    const email = `e2e_ab_${suffix}@example.com`;

    // 1. Đăng ký tài khoản mới
    await page.goto('/dang-ky');
    await page.fill('input[name="hoTen"]', 'Khách Hàng AB');
    await page.fill('input[name="soDienThoai"]', phone);
    await page.fill('input[name="email"]', email);
    await page.fill('input[name="diaChi"]', 'Số 10 Đường Láng, Đống Đa, Hà Nội');
    await page.fill('input[name="password"]', '123456');
    await page.fill('input[name="confirmPassword"]', '123456');

    await Promise.all([
      page.waitForURL(`${BASE_URL}/`),
      page.click('#btnSubmitRegister')
    ]);

    // 2. Thêm sản phẩm vào giỏ hàng
    await page.goto('/san-pham/1');
    await page.locator('.color-pill').first().click();
    await page.locator('.size-pill').first().click();
    await page.locator('#btnBuyNow').click();
    await page.waitForURL(/\/gio-hang/);

    // 3. Vào trang thanh toán
    await page.click('a.btn-checkout');
    await page.waitForURL(/\/(dat-hang|checkout)/);

    // Đánh dấu biến trên window để xác nhận AJAX không reload trang
    await page.evaluate(() => { window.__noReloadMarker = true; });

    // 4. Mở modal sửa địa chỉ nhận hàng
    await page.click('[data-bs-target="#modalThayDoiDiaChi"]');
    await expect(page.locator('#modalThayDoiDiaChi')).toBeVisible();

    // Đợi danh sách Tỉnh/Thành phố tải từ JSON cục bộ
    await expect(page.locator('#modalSelectTinh option')).not.toHaveCount(1, { timeout: 10000 });

    await page.fill('#modalInputHoTen', 'Nguyễn Văn E2E');
    await page.fill('#modalInputSoDienThoai', '0988777666');
    await page.selectOption('#modalSelectTinh', { label: 'Thành phố Hà Nội' });

    // Đợi Quận/Huyện tải theo Tỉnh
    await expect(page.locator('#modalSelectQuan option')).not.toHaveCount(1, { timeout: 10000 });
    await page.selectOption('#modalSelectQuan', { label: 'Quận Cầu Giấy' });

    // Đợi Phường/Xã tải theo Quận
    await expect(page.locator('#modalSelectPhuong option')).not.toHaveCount(1, { timeout: 10000 });
    await page.selectOption('#modalSelectPhuong', { label: 'Phường Dịch Vọng' });

    await page.fill('#modalInputDuong', 'Số 88, Đường Xuân Thủy');

    // Lưu địa chỉ bằng AJAX
    await page.click('#btnSaveCheckoutAddress');

    // Xác minh UI cập nhật không reload và không thừa dấu phẩy
    await expect(page.locator('#ajaxSuccessAlert')).toBeVisible({ timeout: 10000 });
    await expect(page.locator('#displayHoTen')).toContainText('Nguyễn Văn E2E');
    await expect(page.locator('#displayDiaChi')).toContainText('Số 88, Đường Xuân Thủy, Phường Dịch Vọng, Quận Cầu Giấy, Thành phố Hà Nội');
    const addrText = await page.locator('#displayDiaChi').innerText();
    expect(addrText).not.toContain(',,');

    const stillSamePage = await page.evaluate(() => window.__noReloadMarker === true);
    expect(stillSamePage).toBe(true);

    // 5. Đặt hàng
    await page.click('button.btn-order');
    await page.waitForURL(/\/dat-hang\/thanh-cong\/\d+/);

    // 6. Vào Lịch sử đơn hàng (/don-hang-cua-toi)
    await page.goto('/don-hang-cua-toi');
    await expect(page.locator('.order-card')).toHaveCount(1);

    // Chuyển tab Chờ xác nhận
    await page.click('.order-tabs a[href*="cho-xac-nhan"]');
    await page.waitForURL(/trangThai=cho-xac-nhan/);
    await expect(page.locator('.order-card')).toHaveCount(1);

    // Mở modal Hủy đơn
    await page.locator('button[onclick="openCancelOrderModal(this)"]').first().click();
    await expect(page.locator('#modalHuyDon')).toBeVisible();

    await page.locator('#modalHuyDon input[name="lyDoChon"][value="Đổi ý không muốn mua nữa"]').check();
    await page.click('#btnConfirmCancelOrder');

    // Xác minh chuyển về tab Đã hủy, có lý do hủy và không còn nút Hủy đơn
    await page.waitForURL(/trangThai=da-huy/);
    await expect(page.locator('.order-card')).toHaveCount(1);
    await expect(page.locator('.order-card').first()).toContainText('Đổi ý không muốn mua nữa');
    await expect(page.locator('button[onclick="openCancelOrderModal(this)"]')).toHaveCount(0);
  });
});
