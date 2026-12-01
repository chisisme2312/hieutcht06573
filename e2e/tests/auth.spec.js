// @ts-check
const { test, expect } = require('@playwright/test');

test.describe('1. Kiểm thử Đăng ký & Đăng nhập', () => {

  test('Đăng ký tài khoản mới thành công và chuyển hướng về giao diện chính', async ({ page }) => {
    const randomSuffix = Date.now().toString().slice(-6);
    const phone = `0912${randomSuffix}`;
    const email = `testuser_${randomSuffix}@example.com`;

    await page.goto('/dang-ky');
    await expect(page).toHaveTitle(/Đăng Ký/i);

    await page.fill('input[name="hoTen"]', 'Nguyễn Văn Test');
    await page.fill('input[name="soDienThoai"]', phone);
    await page.fill('input[name="email"]', email);
    await page.fill('input[name="diaChi"]', 'Số 10 Tràng Thi, Hà Nội');
    await page.fill('input[name="password"]', '123456');
    await page.fill('input[name="confirmPassword"]', '123456');

    await Promise.all([
      page.waitForURL('http://localhost:8080/'),
      page.click('#btnSubmitRegister')
    ]);

    await expect(page.locator('body')).toContainText('Nguyễn Văn Test');
  });

  test('Đăng ký để trống họ tên -> Hiển thị thông báo lỗi', async ({ page }) => {
    await page.goto('/dang-ky');
    await page.fill('input[name="soDienThoai"]', '0988776655');
    await page.fill('input[name="password"]', '123456');
    await page.fill('input[name="confirmPassword"]', '123456');

    await page.evaluate(() => document.querySelector('form').noValidate = true);
    await page.click('#btnSubmitRegister');

    await expect(page.locator('.alert-danger, .alert')).toBeVisible();
    await expect(page.locator('.alert-danger, .alert')).toContainText(/họ và tên/i);
  });

  test('Đăng ký mật khẩu không khớp -> Hiển thị thông báo lỗi', async ({ page }) => {
    await page.goto('/dang-ky');
    await page.fill('input[name="hoTen"]', 'Test Pass');
    await page.fill('input[name="soDienThoai"]', '0988112233');
    await page.fill('input[name="password"]', '123456');
    await page.fill('input[name="confirmPassword"]', '654321');

    await page.evaluate(() => document.querySelector('form').noValidate = true);
    await page.click('#btnSubmitRegister');

    await expect(page.locator('.alert-danger, .alert')).toBeVisible();
    await expect(page.locator('.alert-danger, .alert')).toContainText(/Xác nhận mật khẩu không khớp/i);
  });

  test('Đăng nhập thành công với tài khoản Admin', async ({ page }) => {
    await page.goto('/login');
    await page.fill('input[name="usernameOrAccount"]', 'admin');
    await page.fill('input[name="password"]', '123456');

    await Promise.all([
      page.waitForURL('http://localhost:8080/admin'),
      page.click('button[type="submit"]')
    ]);

    await expect(page.locator('body')).toContainText(/Quản Trị Viên|Admin/i);
  });

  test('Đăng nhập với mật khẩu sai -> Hiển thị thông báo lỗi', async ({ page }) => {
    await page.goto('/login');
    await page.fill('input[name="usernameOrAccount"]', 'admin');
    await page.fill('input[name="password"]', 'sai_mat_khau_123');
    await page.click('button[type="submit"]');

    await expect(page.locator('.alert-danger, .alert')).toBeVisible();
    await expect(page.locator('.alert-danger, .alert')).toContainText(/Mật khẩu không chính xác/i);
  });

  test('Đăng nhập để trống thông tin -> Hiển thị thông báo lỗi', async ({ page }) => {
    await page.goto('/login');
    await page.evaluate(() => document.querySelector('form').noValidate = true);
    await page.click('button[type="submit"]');

    await expect(page.locator('.alert-danger, .alert')).toBeVisible();
    await expect(page.locator('.alert-danger, .alert')).toContainText(/Vui lòng nhập/i);
  });
});
