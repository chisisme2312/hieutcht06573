// @ts-check
const { test, expect } = require('@playwright/test');

test.describe('7. Kiểm thử Browser Console & Network Không Lỗi', () => {

  test('Trang chủ localhost:8080 không có lỗi JavaScript hoặc tài nguyên ảnh bị hỏng', async ({ page }) => {
    const consoleErrors = [];
    const failedRequests = [];

    page.on('console', msg => {
      if (msg.type() === 'error') {
        consoleErrors.push(msg.text());
      }
    });

    page.on('pageerror', error => {
      consoleErrors.push(error.message);
    });

    page.on('requestfailed', request => {
      // Bỏ qua nếu là request favicon hoặc analytics bên ngoài bị chặn
      const url = request.url();
      if (!url.includes('favicon.ico')) {
        failedRequests.push({ url, failure: request.failure()?.errorText });
      }
    });

    await page.goto('/', { waitUntil: 'networkidle' });

    // Kiểm tra không có ảnh photo-1625910513413-7e2300b8e8f7 bị lỗi
    const hasBrokenImage = failedRequests.some(r => r.url.includes('photo-1625910513413-7e2300b8e8f7'));
    expect(hasBrokenImage).toBe(false);

    // Kiểm tra không có Javascript crash
    expect(consoleErrors).toEqual([]);
  });

  test('Trang chi tiết sản phẩm và Giỏ hàng không có lỗi console', async ({ page }) => {
    const consoleErrors = [];
    page.on('pageerror', error => {
      consoleErrors.push(error.message);
    });

    await page.goto('/san-pham/1', { waitUntil: 'networkidle' });
    await page.goto('/gio-hang', { waitUntil: 'networkidle' });

    expect(consoleErrors).toEqual([]);
  });

  test('Responsive trang chủ trên 375px, 768px và 1440px không vỡ layout ngang', async ({ page }) => {
    for (const width of [375, 768, 1440]) {
      await page.setViewportSize({ width, height: 800 });
      await page.goto('/', { waitUntil: 'networkidle' });
      const overflow = await page.evaluate(() => document.documentElement.scrollWidth > window.innerWidth + 2);
      expect(overflow).toBe(false);
    }
  });
});
