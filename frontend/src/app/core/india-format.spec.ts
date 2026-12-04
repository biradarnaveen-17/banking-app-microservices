import { formatIndianDateTime, formatInr } from './india-format';

describe('India formatting', () => {
  it('formats rupees with Indian digit grouping', () => {
    expect(formatInr(1234567.89)).toBe('₹12,34,567.89');
  });

  it('formats dates with the Indian English locale', () => {
    expect(formatIndianDateTime('2026-08-01T10:00:00Z')).toContain('1 Aug 2026');
  });

  it('preserves an invalid date string rather than displaying Invalid Date', () => {
    expect(formatIndianDateTime('not-a-date')).toBe('not-a-date');
  });
});
