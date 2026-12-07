import { dataIso, somarMeses } from './mes';

describe('mes', () => {
  it('usa a data local mesmo perto da meia-noite', () => {
    expect(dataIso(new Date(2026, 0, 31, 23, 59))).toBe('2026-01-31');
  });

  it('atravessa a virada do ano', () => {
    expect(somarMeses('2026-12', 1)).toBe('2027-01');
    expect(somarMeses('2026-01', -1)).toBe('2025-12');
  });
});
