import { describe, expect, it } from 'vitest';

import { normalizeLanguageIds } from '@vocabulary/language';

class TestContext {
  readonly underTest = normalizeLanguageIds;
}

describe('normalizeLanguageIds', () => {
  it('given_mixed_language_ids_when_normalized_then_returns_sorted_unique_uppercase_ids', () => {
    const context = new TestContext();

    const result = context.underTest([' fr ', 'EN', 'fr', '', ' de']);

    expect(result).toEqual(['DE', 'EN', 'FR']);
  });
});
