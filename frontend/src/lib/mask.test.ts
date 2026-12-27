import { describe, expect, it } from 'vitest'
import {
  centavosDeTexto, formatarDecimal, formatarMoeda, mascararDecimal, mascararInteiro, mascararTelefone,
  parseDecimal, parseMoeda, telefoneValido,
} from './mask'

describe('moeda', () => {
  it('digita como maquininha', () => {
    expect(formatarMoeda(parseMoeda('1'))).toBe('0,01')
    expect(formatarMoeda(parseMoeda('123'))).toBe('1,23')
    expect(formatarMoeda(parseMoeda('123456'))).toBe('1.234,56')
  })
  it('apaga e reaproveita o texto formatado', () => {
    expect(parseMoeda('1.234,5')).toBe(123.45)
    expect(parseMoeda('')).toBeNull()
    expect(parseMoeda('0,00')).toBe(0)
  })
  it('limita ao máximo aceito pela API', () => {
    expect(centavosDeTexto('999999999999')).toBe(9_999_999_999)
  })
  it('formata valores vindos da API', () => {
    expect(formatarMoeda(60)).toBe('60,00')
    expect(formatarMoeda(1234567.8)).toBe('1.234.567,80')
    expect(formatarMoeda(null)).toBe('')
  })
})

describe('decimal', () => {
  it('aceita vírgula ou ponto e limita casas', () => {
    expect(mascararDecimal('11,5')).toBe('11,5')
    expect(mascararDecimal('11.5')).toBe('11,5')
    expect(mascararDecimal('3,12345')).toBe('3,123')
    expect(mascararDecimal(',5')).toBe('0,5')
    expect(mascararDecimal('11,')).toBe('11,')
  })
  it('ignora letras e uma segunda vírgula', () => {
    expect(mascararDecimal('1234')).toBe('1234')
    expect(mascararDecimal('12a,5,5')).toBe('12,55')
    expect(mascararDecimal('007')).toBe('7')
  })
  it('converte para número', () => {
    expect(parseDecimal('1234,5')).toBe(1234.5)
    expect(parseDecimal('0,25')).toBe(0.25)
    expect(parseDecimal('')).toBeNull()
    expect(formatarDecimal(11.5)).toBe('11,5')
  })
  it('sem casas decimais vira inteiro', () => {
    expect(mascararDecimal('12,5', 0)).toBe('12')
  })
})

describe('inteiro e telefone', () => {
  it('inteiro sem zeros à esquerda e com teto', () => {
    expect(mascararInteiro('007')).toBe('7')
    expect(mascararInteiro('abc')).toBe('')
    expect(mascararInteiro('999', 500)).toBe('500')
  })
  it('telefone celular e fixo', () => {
    expect(mascararTelefone('11988887777')).toBe('(11) 98888-7777')
    expect(mascararTelefone('1133334444')).toBe('(11) 3333-4444')
    expect(mascararTelefone('119')).toBe('(11) 9')
    expect(telefoneValido('(11) 98888-7777')).toBe(true)
    expect(telefoneValido('(11) 9888')).toBe(false)
    expect(telefoneValido('')).toBe(true)
  })
})
