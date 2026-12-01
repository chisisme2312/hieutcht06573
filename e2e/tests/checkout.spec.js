// @ts-check
const { test, expect } = require('@playwright/test');

test.describe('4. Kiểm thử Thanh toán & Đặt hàng Online', () => {

  test('Giỏ hàng trống truy cập /checkout -> Chuyển hướng về /gio-hang hoặc /login', async ({ page }) => {
    // Đăng ký tài khoản khách hàng mới
    const randomSuffix = Date.now().toString().slice(-6);
    const phone = `0922${randomSuffix}`;
    const email = `buyer_${randomSuffix}@example.com`;

    await page.goto('/dang-ky');
    await page.fill('input[name="hoTen"]', 'Khách Mua Hàng');
    await page.fill('input[name="soDienThoai"]', phone);
    await page.fill('input[name="email"]', email);
    await page.fill('input[name="password"]', '123456');
    await page.fill('input[name="confirmPassword"]', '123456');

    await Promise.all([
      page.waitForURL('http://localhost:8080/'),
      page.click('#btnSubmitRegister')
    ]);

    // Truy cập checkout khi giỏ trống
    await page.goto('/checkout');
    await expect(page).toHaveURL(/\/gio-hang/);
    await expect(page.locator('body')).toContainText(/Giỏ hàng của bạn đang trống/i);
  });

  test('Đặt hàng thành công với thông tin hợp lệ -> Chuyển hướng tới trang hoàn thành đơn hàng', async ({ page }) => {
    // 1. Đăng ký tài khoản có địa chỉ mặc định
    const randomSuffix = Date.now().toString().slice(-6);
    const phone = `0933${randomSuffix}`;
    const email = `buyer_ok_${randomSuffix}@example.com`;

    await page.goto('/dang-ky');
    await page.fill('input[name="hoTen"]', 'Trần Thị Thu');
    await page.fill('input[name="soDienThoai"]', phone);
    await page.fill('input[name="email"]', email);
    await page.fill('input[name="diaChi"]', 'Số 55 Giải Phóng, Hai Bà Trưng, Hà Nội');
    await page.fill('input[name="password"]', '123456');
    await page.fill('input[name="confirmPassword"]', '123456');

    await Promise.all([
      page.waitForURL('http://localhost:8080/'),
      page.click('#btnSubmitRegister')
    ]);

    // 2. Thêm sản phẩm vào giỏ hàng
    await page.goto('/san-pham/1');
    await page.locator('.color-pill').first().click();
    await page.locator('.size-pill').first().click();
    await page.locator('#btnBuyNow').click();
    await page.waitForURL(/\/gio-hang/);

    // 3. Tiến hành đặt hàng
    await page.click('a.btn-checkout');
    await page.waitForURL(/\/(dat-hang|checkout)/);

    // Kiểm tra thông tin người nhận đã tự điền
    await expect(page.locator('#displayHoTen')).toContainText('Trần Thị Thu');
    await expect(page.locator('#displayDiaChi')).toContainText('Giải Phóng');

    // 4. Nhấn nút Đặt Hàng Ngay
    const btnSubmitOrder = page.locator('button.btn-order');
    await Promise.all([
      page.waitForURL(/\/dat-hang\/thanh-cong\/\d+/),
      btnSubmitOrder.click()
    ]);

    // 5. Kiểm tra thông tin đơn hàng thành công
    await expect(page.locator('body')).toContainText(/Đặt Hàng Thành Công|Cảm Ơn Bạn/i);
  });

  test('Đặt hàng khi thiếu địa chỉ nhận hàng -> Báo lỗi và ở lại trang thanh toán', async ({ page }) => {
    const randomSuffix = Date.now().toString().slice(-6);
    await page.goto('/dang-ky');
    await page.fill('input[name="hoTen"]', 'Khách Thiếu Địa Chỉ');
    await page.fill('input[name="soDienThoai"]', `0955${randomSuffix}`);
    await page.fill('input[name="email"]', `no_addr_${randomSuffix}@example.com`);
    // Không nhập địa chỉ
    await page.fill('input[name="password"]', '123456');
    await page.fill('input[name="confirmPassword"]', '123456');
    await Promise.all([
      page.waitForURL('http://localhost:8080/'),
      page.click('#btnSubmitRegister')
    ]);

    await page.goto('/san-pham/1');
    await page.locator('.color-pill').first().click();
    await page.locator('.size-pill').first().click();
    await page.locator('#btnBuyNow').click();
    await page.waitForURL(/\/gio-hang/);

    await page.click('a.btn-checkout');
    await page.waitForURL(/\/(dat-hang|checkout)/);

    // Nhấn Đặt hàng ngay khi chưa có địa chỉ
    await page.locator('button.btn-order').click();
    await page.waitForTimeout(500);

    // Chuyển hướng lại /checkout hoặc hiển thị thông báo lỗi thiếu địa chỉ
    await expect(page).toHaveURL(/\/(dat-hang|checkout)/);
    await expect(page.locator('body')).toContainText(/chưa có địa chỉ nhận hàng hợp lệ|Chưa thiết lập/i);
  });
});
