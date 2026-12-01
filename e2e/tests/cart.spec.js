// @ts-check
const { test, expect } = require('@playwright/test');

test.describe('2. Kiểm thử Giỏ hàng', () => {

  test('Giỏ hàng trống khi chưa thêm sản phẩm', async ({ page }) => {
    await page.goto('/gio-hang');
    const content = await page.content();
    expect(content).toMatch(/Giỏ hàng của bạn đang trống|Bạn chưa có sản phẩm nào/i);
  });

  test('Thêm sản phẩm vào giỏ hàng từ trang chi tiết sản phẩm', async ({ page }) => {
    await page.goto('/san-pham/1');
    await expect(page).toHaveTitle(/Áo Thun Cotton Basic Luôn Vui Tươi/i);

    // Chọn màu và size đầu tiên
    await page.locator('.color-pill').first().click();
    await page.locator('.size-pill').first().click();

    // Nút Mua Ngay (chuyển hướng thẳng sang giỏ hàng)
    const btnBuy = page.locator('#btnBuyNow');
    await expect(btnBuy).toBeEnabled();
    await Promise.all([
      page.waitForURL(/\/gio-hang/),
      btnBuy.click()
    ]);

    await expect(page.locator('.cart-item-title')).toContainText('Áo Thun Cotton Basic Luôn Vui Tươi');
    await expect(page.locator('#displayTongTien')).not.toHaveText('0đ');
  });

  test('Thay đổi số lượng sản phẩm trong giỏ hàng', async ({ page }) => {
    await page.goto('/san-pham/1');
    await page.locator('.color-pill').first().click();
    await page.locator('.size-pill').first().click();
    await page.locator('#btnBuyNow').click();
    await page.waitForURL(/\/gio-hang/);

    const oldTotal = await page.locator('#displayTongTien').innerText();

    // Tăng số lượng lên bằng nút '+'
    const btnPlus = page.locator('.qty-btn').filter({ hasText: '+' }).first();
    if (await btnPlus.isEnabled()) {
      await btnPlus.click();
      await page.waitForTimeout(600); // Đợi backend tính lại tiền

      const newTotal = await page.locator('#displayTongTien').innerText();
      expect(newTotal).not.toEqual(oldTotal);
    }
  });

  test('Tải lại trang giỏ hàng (reload) -> Giữ nguyên dữ liệu', async ({ page }) => {
    await page.goto('/san-pham/1');
    await page.locator('.color-pill').first().click();
    await page.locator('.size-pill').first().click();
    await page.locator('#btnBuyNow').click();
    await page.waitForURL(/\/gio-hang/);

    const totalBeforeReload = await page.locator('#displayTongTien').innerText();
    expect(totalBeforeReload).not.toBe('0đ');

    await page.reload();
    const totalAfterReload = await page.locator('#displayTongTien').innerText();
    expect(totalAfterReload).toBe(totalBeforeReload);
    await expect(page.locator('.cart-item-title')).toBeVisible();
  });

  test('Xóa sản phẩm khỏi giỏ hàng', async ({ page }) => {
    await page.goto('/san-pham/1');
    await page.locator('.color-pill').first().click();
    await page.locator('.size-pill').first().click();
    await page.locator('#btnBuyNow').click();
    await page.waitForURL(/\/gio-hang/);

    page.on('dialog', async dialog => {
      await dialog.accept();
    });

    const removeBtn = page.locator('.btn-remove-item').first();
    await removeBtn.click();
    await page.waitForTimeout(500);

    await expect(page.locator('body')).toContainText(/Giỏ hàng của bạn đang trống|Bạn chưa có sản phẩm nào/i);
  });
});
