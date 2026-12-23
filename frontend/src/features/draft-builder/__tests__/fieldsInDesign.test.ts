import { describe, expect, it } from 'vitest';
import { fieldsInDesign } from '../fieldsInDesign';

const page = (body: string): string =>
  `<!DOCTYPE html><html xmlns="http://www.w3.org/1999/xhtml" xmlns:th="http://www.thymeleaf.org"><body>${body}</body></html>`;

describe('fieldsInDesign', () => {
  it.each([
    ['a value', '<p th:text="${customerName}">x</p>', ['customerName']],
    ['data-th attributes', '<p data-th-text="${customerName}">x</p>', ['customerName']],
    ['inline text', '<p>Dear [[${customerName}]]</p>', ['customerName']],
    [
      'joined values, without the text between them',
      `<p th:text="\${address.city + ' - state ' + address.pinCode}">x</p>`,
      ['address.city', 'address.pinCode'],
    ],
    [
      'helpers and method calls',
      `<p th:text="\${#temporals.format(periodFrom, 'dd MMMM yyyy')}">x</p><p th:text="\${amount.toPlainString()}">x</p>`,
      ['periodFrom', 'amount'],
    ],
    [
      'conditions, without keywords',
      '<p th:if="${address.country != null and not closed}">x</p>',
      ['address.country', 'closed'],
    ],
    [
      'a list and its rows',
      '<table th:unless="${#lists.isEmpty(transactions)}"><tr th:each="t, row : ${transactions}"><td th:text="${row.index}">1</td><td th:text="${t.amount}">0</td></tr></table>',
      ['transactions[].amount'],
    ],
    [
      'a list of plain values',
      '<p th:each="line : ${address.lines}" th:text="${line}">x</p>',
      ['address.lines'],
    ],
    [
      'a list inside a list',
      '<div th:each="a : ${accounts}"><p th:each="t : ${a.entries}" th:text="${t.date}">x</p></div>',
      ['accounts[].entries[].date'],
    ],
    [
      'th:object and th:with',
      '<div th:object="${customer}" th:with="total=${sum}"><p th:text="*{name}">x</p><p th:text="${total}">x</p></div>',
      ['sum', 'customer.name'],
    ],
  ])('finds %s', (_case, body, expected) => {
    expect(fieldsInDesign(page(body))).toEqual(expected);
  });

  it('forgets a row name after its list', () => {
    const body = '<p th:each="t : ${rows}" th:text="${t.a}">x</p><p th:text="${t}">x</p>';
    expect(fieldsInDesign(page(body))).toEqual(['rows[].a', 't']);
  });

  it('returns null when the HTML is not well formed', () => {
    expect(fieldsInDesign('<html><body><p></body></html>')).toBeNull();
  });
});
