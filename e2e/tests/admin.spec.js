// @ts-check
const { test, expect } = require('@playwright/test');

test.describe('5. Kiểm thử Phân quyền & Quản trị Admin', () => {

  test('Người dùng chưa đăng nhập truy cập /admin -> Bị chuyển hướng về trang /login', async ({ page }) => {
    await page.goto('/admin');
    await expect(page).toHaveURL(/\/login.*login_required/);
    await expect(page.locator('.alert-danger, .alert')).toContainText(/đăng nhập tài khoản quản trị/i);
  });

  test('Tài khoản khách hàng thông thường truy cập /admin -> Bị chặn quyền access_denied', async ({ page }) => {
    // Đăng ký tài khoản khách hàng
    const randomSuffix = Date.now().toString().slice(-6);
    await page.goto('/dang-ky');
    await page.fill('input[name="hoTen"]', 'Khách Thường');
    await page.fill('input[name="soDienThoai"]', `0944${randomSuffix}`);
    await page.fill('input[name="email"]', `guest_${randomSuffix}@example.com`);
    await page.fill('input[name="password"]', '123456');
    await page.fill('input[name="confirmPassword"]', '123456');

    await Promise.all([
      page.waitForURL('http://localhost:8080/'),
      page.click('#btnSubmitRegister')
    ]);

    // Cố truy cập trang /admin
    await page.goto('/admin');
    await expect(page).toHaveURL(/\/\?error=access_denied/);
  });

  test('Tài khoản Quản trị viên (admin / 123456) -> Đăng nhập và truy cập thành công /admin', async ({ page }) => {
    await page.goto('/login');
    await page.fill('input[name="usernameOrAccount"]', 'admin');
    await page.fill('input[name="password"]', '123456');

    await Promise.all([
      page.waitForURL('http://localhost:8080/admin'),
      page.click('button[type="submit"]')
    ]);

    await expect(page.locator('body')).toContainText(/Quản Trị Viên/i);

    // Truy cập Quản lý sản phẩm
    await page.goto('/admin/san-pham');
    await expect(page).toHaveURL(/\/admin\/san-pham/);
    await expect(page.locator('body')).toContainText(/Danh Sách Sản Phẩm/i);
  });

  test('Admin thêm, sửa và xóa sản phẩm thành công', async ({ page }) => {
    // 1. Đăng nhập Admin
    await page.goto('/login');
    await page.fill('input[name="usernameOrAccount"]', 'admin');
    await page.fill('input[name="password"]', '123456');
    await Promise.all([
      page.waitForURL('http://localhost:8080/admin'),
      page.click('button[type="submit"]')
    ]);

    // 2. Thêm sản phẩm mới
    const code = `E2E${Date.now().toString().slice(-5)}`;
    const name = `Áo Thun Test E2E ${code}`;
    await page.goto('/admin/san-pham/them-moi');
    await page.fill('#inputMaSanPham', code);
    await page.fill('input[name="tenSanPham"]', name);
    await page.selectOption('select[name="loaiSanPham.id"]', { index: 1 });
    await page.selectOption('select[name="nhaCungCap.id"]', { index: 1 });
    await page.selectOption('select[name="chatLieu.id"]', { index: 1 });

    await Promise.all([
      page.waitForURL(/\/admin\/san-pham/),
      page.click('button[type="submit"]')
    ]);
    await expect(page.locator('body')).toContainText(name);

    // 3. Sửa sản phẩm vừa tạo
    const row = page.locator('tr', { hasText: code });
    const editLink = row.locator('a[href*="/admin/san-pham/chinh-sua/"]');
    await editLink.click();
    await expect(page).toHaveURL(/\/admin\/san-pham\/chinh-sua\/\d+/);

    const updatedName = `${name} Updated`;
    await page.fill('input[name="tenSanPham"]', updatedName);
    await Promise.all([
      page.waitForURL(/\/admin\/san-pham/),
      page.click('button[type="submit"]')
    ]);
    await expect(page.locator('body')).toContainText(updatedName);

    // 4. Xóa sản phẩm test để giữ sạch DB
    page.on('dialog', async dialog => await dialog.accept());
    const updatedRow = page.locator('tr', { hasText: code });
    const deleteBtn = updatedRow.locator('form[action*="/admin/san-pham/xoa/"] button');
    await deleteBtn.click();
    await page.waitForTimeout(500);
  });
});
