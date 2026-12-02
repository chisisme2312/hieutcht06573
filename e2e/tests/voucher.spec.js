// @ts-check
const { test, expect } = require('@playwright/test');

test.describe('3. Kiểm thử Voucher Giảm Giá Chi Tiết', () => {

  test('Voucher yêu cầu đơn 200k: Đơn dưới 200.000đ -> BÁO LỖI không đủ điều kiện', async ({ page }) => {
    // Thêm 1 sản phẩm Áo Thun Cotton (160.000đ < 200.000đ)
    await page.goto('/san-pham/1');
    await page.locator('.color-pill').first().click();
    await page.locator('.size-pill').first().click();
    await page.locator('#btnBuyNow').click();
    await page.waitForURL(/\/gio-hang/);

    let alertMessage = '';
    page.on('dialog', async dialog => {
      alertMessage = dialog.message();
      await dialog.accept();
    });

    // Chọn voucher VUITUOI10 (yêu cầu đơn >= 200.000đ)
    await page.selectOption('#selectVoucher', 'VUITUOI10');
    await page.waitForTimeout(600);

    // Kiểm tra thông báo lỗi
    expect(alertMessage).toMatch(/chưa đạt giá trị tối thiểu/i);
    // Voucher không được áp dụng
    const badgeText = await page.locator('#voucherBadge').innerText();
    expect(badgeText).toMatch(/Chưa chọn/i);
  });

  test('Voucher yêu cầu đơn 200k: Đơn từ 200.000đ -> ÁP DỤNG THÀNH CÔNG, tính đúng tổng tiền', async ({ page }) => {
    // Thêm 2 sản phẩm Áo Thun Cotton (2 x 160.000 = 320.000đ >= 200.000đ)
    await page.goto('/san-pham/1');
    await page.locator('.color-pill').first().click();
    await page.locator('.size-pill').first().click();
    await page.locator('#inputQuantity').fill('2');
    await page.locator('#btnBuyNow').click();
    await page.waitForURL(/\/gio-hang/);

    // Áp dụng voucher VUITUOI10 (giảm 10%)
    await page.selectOption('#selectVoucher', 'VUITUOI10');
    await page.waitForTimeout(600);

    // Trạng thái đã áp dụng
    await expect(page.locator('#voucherBadge')).toHaveText('VUITUOI10');
    await expect(page.locator('#voucherDetailBox')).toBeVisible();

    // Tạm tính: 320.000đ, Giảm 10%: 32.000đ, Ship (<399k): 30.000đ
    // Tổng thanh toán = 320.000 + 30.000 - 32.000 = 318.000đ
    await expect(page.locator('#displayGiamGiaVoucher')).toHaveText('-32.000đ');
    await expect(page.locator('#displayTongTien')).toHaveText('318.000đ');
  });

  test('Voucher với đơn trên 500.000đ -> Áp dụng thành công, Freeship, tổng tiền đúng', async ({ page }) => {
    // Dùng /san-pham/9 (169.000đ, tồn kho lớn) x 4 = 676.000đ > 500.000đ
    await page.goto('/san-pham/9');
    await page.locator('.color-pill').first().click();
    await page.locator('.size-pill').first().click();
    await page.locator('#inputQuantity').fill('4');
    await page.locator('#btnBuyNow').click();
    await page.waitForURL(/\/gio-hang/);

    // Áp dụng VUITUOI10 (giảm 10% = 67.600đ, tối đa 50.000đ). Đơn >= 399.000đ được freeship (0đ ship)
    // Tổng = 676.000 - 50.000 = 626.000đ
    await page.selectOption('#selectVoucher', 'VUITUOI10');
    await page.waitForTimeout(600);

    await expect(page.locator('#voucherBadge')).toHaveText('VUITUOI10');
    await expect(page.locator('#displayGiamGiaVoucher')).toHaveText(/-50[.,]000đ/);
    await expect(page.locator('#displayTongTien')).toHaveText(/626[.,]000đ/);
  });

  test('Áp voucher rồi TẢI LẠI TRANG (Reload) -> Tổng tiền KHÔNG bị về 0đ', async ({ page }) => {
    await page.goto('/san-pham/1');
    await page.locator('.color-pill').first().click();
    await page.locator('.size-pill').first().click();
    await page.locator('#inputQuantity').fill('2');
    await page.locator('#btnBuyNow').click();
    await page.waitForURL(/\/gio-hang/);

    await page.selectOption('#selectVoucher', 'VUITUOI10');
    await page.waitForTimeout(600);

    const totalBefore = await page.locator('#displayTongTien').innerText();
    expect(totalBefore).toMatch(/318[.,]000đ/);

    // Reload trang
    await page.reload();

    const totalAfter = await page.locator('#displayTongTien').innerText();
    expect(totalAfter).toMatch(/318[.,]000đ/);
    expect(totalAfter).not.toBe('0đ');
    await expect(page.locator('#voucherBadge')).toHaveText('VUITUOI10');
  });

  test('Áp voucher rồi XÓA BỚT SẢN PHẨM xuống dưới 200k -> Voucher TỰ ĐỘNG BỊ GỠ', async ({ page }) => {
    await page.goto('/san-pham/1');
    await page.locator('.color-pill').first().click();
    await page.locator('.size-pill').first().click();
    await page.locator('#inputQuantity').fill('2');
    await page.locator('#btnBuyNow').click();
    await page.waitForURL(/\/gio-hang/);

    await page.selectOption('#selectVoucher', 'VUITUOI10');
    await page.waitForTimeout(600);
    await expect(page.locator('#voucherBadge')).toHaveText('VUITUOI10');

    // Giảm số lượng từ 2 xuống 1 bằng nút '-'
    const btnMinus = page.locator('.qty-btn').filter({ hasText: '-' }).first();
    await btnMinus.click();
    await page.waitForTimeout(600);

    // Đơn hàng còn 160.000đ < 200.000đ -> Voucher phải tự động bị gỡ bỏ
    const badgeText = await page.locator('#voucherBadge').innerText();
    expect(badgeText).toMatch(/Chưa chọn/i);
    // Tổng tiền = 160.000 + 30.000 ship = 190.000đ (KHÔNG PHẢI 0đ)
    await expect(page.locator('#displayTongTien')).toHaveText(/190[.,]000đ/);
  });

  test('Áp dụng mã voucher không tồn tại / sai -> Báo lỗi rõ ràng qua API', async ({ page }) => {
    await page.goto('/gio-hang');
    const cookies = await page.context().cookies();
    const xsrf = cookies.find(c => c.name === 'XSRF-TOKEN')?.value || '';

    const res = await page.request.post('/gio-hang/voucher/ap-dung', {
      form: { maVoucher: 'MA_KHONG_TON_TAI' },
      headers: {
        'X-Requested-With': 'XMLHttpRequest',
        'X-XSRF-TOKEN': decodeURIComponent(xsrf)
      }
    });
    const data = await res.json();
    expect(data.success).toBe(false);
    expect(data.message).toMatch(/không tồn tại|ngừng hoạt động/i);
  });
});
