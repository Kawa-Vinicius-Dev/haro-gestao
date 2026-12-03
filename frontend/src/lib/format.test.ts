import { addDays, formatBRL, inicioSemanaPagamento, variacaoPercentual } from './format'

describe('format', () => {
  it('semana de pagamento começa na quinta-feira', () => {
    expect(inicioSemanaPagamento('2027-01-07')).toBe('2027-01-07') // quinta
    expect(inicioSemanaPagamento('2027-01-10')).toBe('2027-01-07') // domingo
    expect(inicioSemanaPagamento('2027-01-13')).toBe('2027-01-07') // quarta
    expect(inicioSemanaPagamento('2027-01-14')).toBe('2027-01-14') // quinta seguinte
  })

  it('soma dias sem erro de fuso', () => {
    expect(addDays('2027-02-28', 1)).toBe('2027-03-01')
  })

  it('formata moeda em reais', () => {
    expect(formatBRL(1234.5).replace(/\s/g, ' ')).toBe('R$ 1.234,50')
  })

  it('calcula variação percentual', () => {
    expect(variacaoPercentual(150, 100)).toBe(50)
    expect(variacaoPercentual(10, 0)).toBeNull()
  })
})
