import { test, expect } from '@playwright/test';

const widths = [320, 360, 430, 600, 768, 1023, 1024, 1280, 1920];

async function firstBot(request) {
  const { data } = await (await request.get('/api/bots')).json();
  return `/bots/${encodeURIComponent(data[0].name)}`;
}

for (const js of ['on', 'off']) {
  for (const width of widths) {
    test(`pack lists fit a ${width} pixel screen, JavaScript ${js}`, async ({ page, request, context, baseURL }) => {
      await context.addCookies([{ name: 'nibl_js', value: js, url: baseURL }]);
      await page.setViewportSize({ width, height: 800 });

      for (const path of ['/', '/search?query=1080p', await firstBot(request)]) {
        await page.goto(path);
        await expect(page.locator('.pack-name').first()).toBeVisible();

        const result = await page.evaluate(() => {
          const right = document.documentElement.clientWidth;
          const names = [...document.querySelectorAll('.pack-name span')];
          const actions = [...document.querySelectorAll('.pack-actions button, .pack-command input')];
          return {
            sideways: document.documentElement.scrollWidth - right,
            cutNames: names.filter((e) => e.clientWidth < 100 || e.scrollWidth > e.clientWidth).length,
            hiddenActions: actions.filter((e) => e.getBoundingClientRect().right > right).length,
            actions: actions.length > 0,
          };
        });

        expect(result, path).toEqual({ sideways: 0, cutNames: 0, hiddenActions: 0, actions: true });
      }
    });
  }
}

test('a phone can sort, open the menu and change the theme', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 800 });
  await page.goto('/search?query=1080p');

  await page.getByLabel('Sort').selectOption('name:asc');
  await expect(page).toHaveURL(/sort=name&direction=asc/);

  const menu = page.getByRole('button', { name: 'Main menu' });
  await expect(menu).toHaveAttribute('aria-expanded', 'false');
  await menu.click();
  await expect(menu).toHaveAttribute('aria-expanded', 'true');
  await expect(page.locator('#mobile-menu').getByText('#nibl @ irc.rizon.net')).toBeVisible();

  const dark = () => page.evaluate(() => document.documentElement.classList.contains('dark'));
  const before = await dark();
  await page.locator('#mobile-menu').getByRole('button', { name: 'Toggle dark mode' }).click();
  expect(await dark()).toBe(!before);
});
