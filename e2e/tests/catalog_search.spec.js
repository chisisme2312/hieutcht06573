// @ts-check
const { test, expect } = require('@playwright/test');

test.describe('6. Kiểm thử Lọc Danh mục & Tìm kiếm sản phẩm', () => {

  test('Tất cả sản phẩm (/san-pham)', async ({ page }) => {
    await page.goto('/san-pham');
    await expect(page).toHaveTitle(/Sản Phẩm|Luôn Vui Tươi/i);
    const productCards = page.locator('.product-card');
    await expect(productCards.first()).toBeVisible();
    const count = await productCards.count();
    expect(count).toBeGreaterThan(0);
  });

  test('Hàng mới về (/san-pham?sort=moi-nhat)', async ({ page }) => {
    await page.goto('/san-pham?sort=moi-nhat');
    await expect(page.locator('.product-card').first()).toBeVisible();
  });

  test('Lọc theo Áo Thun (/san-pham?loaiSanPhamId=1)', async ({ page }) => {
    await page.goto('/san-pham?loaiSanPhamId=1');
    const productTitles = await page.locator('.product-title').allInnerTexts();
    expect(productTitles.length).toBeGreaterThan(0);
    expect(productTitles.some(t => /Áo Thun/i.test(t))).toBe(true);
  });

  test('Lọc theo Áo Polo (/san-pham?loaiSanPhamId=2)', async ({ page }) => {
    await page.goto('/san-pham?loaiSanPhamId=2');
    const productTitles = await page.locator('.product-title').allInnerTexts();
    expect(productTitles.length).toBeGreaterThan(0);
    expect(productTitles.some(t => /Polo/i.test(t))).toBe(true);
  });

  test('Lọc theo Áo Sơ Mi (/san-pham?loaiSanPhamId=3)', async ({ page }) => {
    await page.goto('/san-pham?loaiSanPhamId=3');
    const productTitles = await page.locator('.product-title').allInnerTexts();
    expect(productTitles.length).toBeGreaterThan(0);
    expect(productTitles.some(t => /Sơ Mi/i.test(t))).toBe(true);
  });

  test('Lọc sản phẩm Dưới 200K (/san-pham?mucGia=duoi-200k)', async ({ page }) => {
    await page.goto('/san-pham?mucGia=duoi-200k');
    const productCards = page.locator('.product-card');
    await expect(productCards.first()).toBeVisible();
  });

  test('Tìm kiếm sản phẩm theo từ khóa (/san-pham?keyword=Cotton)', async ({ page }) => {
    await page.goto('/san-pham?keyword=Cotton');
    const productTitles = await page.locator('.product-title').allInnerTexts();
    expect(productTitles.length).toBeGreaterThan(0);
    expect(productTitles.every(t => /Cotton/i.test(t))).toBe(true);
  });
});
