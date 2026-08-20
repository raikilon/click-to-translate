import { expect, Page, test } from '@playwright/test';

class TestContext {
  readonly underTest: Page;

  constructor(page: Page) {
    this.underTest = page;
  }
}

test('given_anonymous_user_when_preview_login_opens_then_login_page_is_ready', async ({ page }) => {
  const context = new TestContext(page);

  await context.underTest.goto('/login');

  await expect(context.underTest.getByText('Vocabulary Login')).toBeVisible();
  await expect(context.underTest.getByRole('button', { name: 'Login' })).toBeEnabled();
});
