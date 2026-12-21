// node --test tests/*.mjs (Node 22 o posterior)
import assert from 'node:assert/strict';
import test from 'node:test';
import { CalculationError, Calculator, Formatter } from '../docs/calculator.js';

// Teclas: p = paréntesis, < = borrar.
function press(calculator, key) {
  if (key === '<') calculator.backspace();
  else calculator.press(key === 'p' ? '(' : key);
}

function typed(keys) {
  const calculator = new Calculator();
  for (const key of keys) press(calculator, key);
  return calculator;
}

for (const [keys, expected] of [
  ["0.1+0.2", "0.3"],
  ["2+3*4", "14"],
  ["8/4/2", "1"],
  ["10-3-2", "5"],
  ["1/3*3", "1"],
  ["2*-3", "-6"],
  ["-5+2", "-3"],
  ["p2+3p*4", "20"],
  ["2p3+4", "14"],
  ["p1+2p3", "9"],
  ["50%", "0.5"],
  ["200+10%", "220"],
  ["200-10%", "180"],
  ["200*10%", "20"],
  ["200+10%*2", "200.2"],
  ["200+p10%p", "200.1"],
  ["999999999999999*999999999999999", "9.99999999999998E29"],
  ["1/3", "0.333333333333333"],
  ["1/1000000000000", "1E-12"],
  ["999999999999999+1", "1E15"],
  ["0*5", "0"],
]) {
  test(`${keys} = ${expected}`, () => {
    const calculator = typed(keys);
    calculator.solve();
    assert.equal(calculator.expression, expected);
  });
}

for (const [keys, expected] of [
  ["5+*3", "5*3"],
  ["5*-+3", "5+3"],
  ["+5", "5"],
  ["007", "7"],
  ["1.2.3", "1.23"],
  [".5", "0.5"],
  ["5%%", "5%"],
  ["p-+", "("],
  ["12<", "1"],
  ["<", ""],
  ["1234567890123456", "123456789012345"],
]) {
  test(`escribir ${keys} deja "${expected}"`, () => assert.equal(typed(keys).expression, expected));
}

test('dividir entre cero falla y no cambia la cuenta', () => {
  for (const keys of ['5/0', '0/0', '5/p3-3']) {
    const calculator = typed(keys);
    const before = calculator.expression;
    assert.throws(() => calculator.solve(), CalculationError);
    assert.equal(calculator.expression, before);
    assert.equal(calculator.preview(), null);
  }
});

test('tras = un operador continúa y un dígito empieza de nuevo', () => {
  const calculator = typed('2+3');
  assert.equal(calculator.solve(), '2+3');
  assert.equal(calculator.solve(), null);
  calculator.press('*');
  assert.equal(calculator.expression, '5*');
  const other = typed('2+3');
  other.solve();
  other.press('7');
  assert.equal(other.expression, '7');
});

test('reutilizar resultados del historial', () => {
  const calculator = typed('8-');
  calculator.insert('-3');
  assert.equal(calculator.expression, '8-(-3)');
  assert.equal(calculator.preview(), '11');
  calculator.insert('4');
  assert.equal(calculator.expression, '4');
});

test('los números con exponente se tratan enteros', () => {
  const calculator = new Calculator('2*1E-20');
  calculator.backspace();
  assert.equal(calculator.expression, '2*');
});

test('elevar al cuadrado sin parar acaba en error, no en bloqueo', () => {
  const calculator = new Calculator('999999999');
  assert.throws(() => {
    for (let i = 0; i < 100; i++) {
      const value = calculator.expression;
      calculator.press('*');
      calculator.insert(value);
      calculator.solve();
    }
  }, CalculationError);
});

test('formato según el idioma', () => {
  const spanish = new Formatter('es-ES');
  assert.equal(spanish.format('1234567.8912*-2'), '1.234.567,8912\u2009×\u2009−2');
  assert.equal(spanish.format('1.5E-1234'), '1,5E−1234');
  assert.equal(spanish.format('999-(-1000)'), '999\u2009−\u2009(−1.000)');
  assert.equal(new Formatter('en-US').format('1234.5'), '1,234.5');
});
