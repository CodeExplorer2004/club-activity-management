import { describe, expect, it } from 'vitest'
import { isValidStudentNo } from './studentNo'

describe('isValidStudentNo', () => {
  it('accepts exactly ten digits and preserves leading-zero student numbers', () => {
    expect(isValidStudentNo('2026010001')).toBe(true)
    expect(isValidStudentNo('0123456789')).toBe(true)
  })

  it('rejects wrong length, letters, whitespace, and non-string values', () => {
    expect(isValidStudentNo('123456789')).toBe(false)
    expect(isValidStudentNo('12345678901')).toBe(false)
    expect(isValidStudentNo('2026A10001')).toBe(false)
    expect(isValidStudentNo(' 202601001')).toBe(false)
    expect(isValidStudentNo(2026010001)).toBe(false)
  })
})
