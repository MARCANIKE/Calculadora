// Misma lógica que la app de Android (Evaluator, Calculator y Formatter).
// Calcula con fracciones exactas de BigInt, así que 0.1+0.2 es 0.3.

const MAX_DIGITS = 15;
const MAX_LENGTH = 200;
const MAX_EXPONENT = 1000;
const LAST_NUMBER = /\d+(\.\d*)?(E-?\d+)?$/;
const PLAIN_NUMBER = /^-?\d+(\.\d*)?(E-?\d+)?$/;

/** No se puede calcular: división entre cero o número desbordado. */
export class CalculationError extends Error {}

const power = (exponent) => 10n ** BigInt(exponent);
const isOperator = (c) => c !== '' && '+-*/'.includes(c);
const isDigit = (c) => c >= '0' && c <= '9';

function evaluate(text) {
  let pos = 0;
  // Si el último término leído es un porcentaje simple, como el 10% de 200+10%.
  let percentTerm = false;
  const peek = () => text.charAt(pos);
  const multiply = (a, b) => ({ n: a.n * b.n, d: a.d * b.d });

  function sum() {
    let left = product();
    while (peek() === '+' || peek() === '-') {
      const sign = text[pos++] === '+' ? 1n : -1n;
      let right = product();
      // 200+10% suma el 10% de 200, como en cualquier calculadora de móvil.
      if (percentTerm) right = multiply(left, right);
      left = { n: left.n * right.d + sign * right.n * left.d, d: left.d * right.d };
    }
    percentTerm = false;
    return left;
  }

  function product() {
    let left = factor();
    while (peek() === '*' || peek() === '/') {
      const divide = text[pos++] === '/';
      let right = factor();
      if (divide) {
        if (right.n === 0n) throw new CalculationError();
        right = { n: right.d, d: right.n };
      }
      left = multiply(left, right);
      percentTerm = false;
    }
    return left;
  }

  function factor() {
    if (peek() === '-') {
      pos++;
      const value = factor();
      return { n: -value.n, d: value.d };
    }
    let value;
    if (peek() === '(') {
      pos++;
      value = sum();
      pos++;
    } else {
      value = number();
    }
    percentTerm = peek() === '%';
    if (percentTerm) {
      pos++;
      value = { n: value.n, d: value.d * 100n };
    }
    return value;
  }

  function number() {
    const [all, integer, decimals = '', exponent = '0'] =
      /^(\d+)\.?(\d*)(?:E(-?\d+))?/.exec(text.slice(pos));
    pos += all.length;
    const scale = Number(exponent) - decimals.length;
    const digits = BigInt(integer + decimals);
    return scale >= 0 ? { n: digits * power(scale), d: 1n } : { n: digits, d: power(-scale) };
  }

  return sum();
}

/** Redondea a 15 cifras y pasa a texto; usa 1E20 para lo muy grande o pequeño. */
function toText({ n, d }) {
  if (n === 0n) return '0';
  const sign = n < 0n !== d < 0n ? '-' : '';
  if (n < 0n) n = -n;
  if (d < 0n) d = -d;

  let exponent = String(n).length - String(d).length;
  if (exponent >= 0 ? n < d * power(exponent) : n * power(-exponent) < d) exponent--;
  const shift = MAX_DIGITS - 1 - exponent;
  if (shift >= 0) n *= power(shift);
  else d *= power(-shift);
  let digits = String((2n * n + d) / (2n * d));
  if (digits.length > MAX_DIGITS) exponent++;
  if (Math.abs(exponent) > MAX_EXPONENT) throw new CalculationError();
  digits = digits.replace(/0+$/, '');

  const point = (whole) => {
    const padded = digits.padEnd(whole, '0');
    return padded.slice(0, whole) + (padded.length > whole ? '.' + padded.slice(whole) : '');
  };
  if (exponent >= MAX_DIGITS || exponent < -9) return `${sign}${point(1)}E${exponent}`;
  return sign + (exponent < 0 ? '0.' + '0'.repeat(-exponent - 1) + digits : point(exponent + 1));
}

function openParentheses(text) {
  return text.split('(').length - text.split(')').length;
}

/** Lo que se va escribiendo. Las pulsaciones que no tienen sentido se ignoran. */
export class Calculator {
  constructor(expression = '', showingResult = false) {
    this.expression = expression;
    // Tras pulsar =, el siguiente dígito empieza una cuenta nueva.
    this.showingResult = showingResult;
  }

  press(key) {
    if (this.expression.length >= MAX_LENGTH) return;
    if (isDigit(key)) this.#digit(key);
    else if (key === '.') this.#point();
    else if (key === '(') this.#parenthesis();
    else if (key === '%') {
      if (this.#endsWithOperand() && this.#last() !== '%') this.expression += key;
    } else this.#operator(key);
    this.showingResult = false;
  }

  backspace() {
    const number = this.#lastNumber();
    // Un número como 1E20 se borra entero: "1E" no significa nada.
    this.expression = this.expression.slice(0, number.includes('E') ? -number.length : -1);
    this.showingResult = false;
  }

  clear() {
    this.expression = '';
    this.showingResult = false;
  }

  /** Reutiliza un resultado del historial: completa la cuenta o empieza otra. */
  insert(value) {
    if (this.expression === '' || this.#endsWithOperand()) {
      this.expression = value;
      this.showingResult = true;
    } else if (this.expression.length + value.length + 2 <= MAX_LENGTH) {
      this.expression += value.startsWith('-') ? `(${value})` : value;
      this.showingResult = false;
    }
  }

  /** Resultado provisional, o null si aún no hay nada que calcular. */
  preview() {
    const complete = this.#completed();
    if (complete === null) return null;
    try {
      return toText(evaluate(complete));
    } catch (error) {
      if (error instanceof CalculationError) return null;
      throw error;
    }
  }

  /**
   * Deja el resultado como nueva expresión y devuelve la cuenta resuelta, o
   * null si no había ninguna. Si lanza CalculationError, nada cambia.
   */
  solve() {
    const complete = this.#completed();
    if (complete === null) return null;
    this.expression = toText(evaluate(complete));
    this.showingResult = true;
    return complete;
  }

  #digit(key) {
    if (this.showingResult) this.expression = '';
    const number = this.#lastNumber();
    if (this.#endsClosed(number)) this.expression += '*' + key;
    else if (number === '0') this.expression = this.expression.slice(0, -1) + key;
    else if (number.replace('.', '').length < MAX_DIGITS) this.expression += key;
  }

  #point() {
    if (this.showingResult) this.expression = '';
    const number = this.#lastNumber();
    if (this.#endsClosed(number)) this.expression += '*0.';
    else if (number === '') this.expression += '0.';
    else if (!number.includes('.')) this.expression += '.';
  }

  #parenthesis() {
    if (!this.#endsWithOperand()) this.expression += '(';
    else this.expression += openParentheses(this.expression) > 0 ? ')' : '*(';
  }

  #operator(key) {
    if (key === '-' && ['', '(', '*', '/'].includes(this.#last())) {
      this.expression += key;
      return;
    }
    while (isOperator(this.#last())) this.expression = this.expression.slice(0, -1);
    if (this.#endsWithOperand()) this.expression += key;
  }

  /** La cuenta sin lo que quedó a medias y con los paréntesis cerrados, o null. */
  #completed() {
    const text = this.expression.replace(/[-+*/(]+$/, '');
    if (text === '' || PLAIN_NUMBER.test(text)) return null;
    return text + ')'.repeat(openParentheses(text));
  }

  /** Tras 1E20, ")" o "%" no se pueden añadir cifras: hay que multiplicar. */
  #endsClosed(number) {
    return number.includes('E') || this.#last() === ')' || this.#last() === '%';
  }

  #lastNumber() {
    return LAST_NUMBER.exec(this.expression)?.[0] ?? '';
  }

  #endsWithOperand() {
    return this.expression !== '' && this.#last() !== '(' && !isOperator(this.#last());
  }

  #last() {
    return this.expression.slice(-1);
  }
}

/** Pasa una expresión interna (1234.5*2) a como se lee en pantalla (1.234,5 × 2). */
export class Formatter {
  constructor(locale) {
    const parts = new Intl.NumberFormat(locale, { numberingSystem: 'latn' }).formatToParts(1234567.5);
    const find = (type, fallback) => parts.find((part) => part.type === type)?.value ?? fallback;
    this.decimal = find('decimal', '.');
    this.grouping = find('group', '');
  }

  format(expression) {
    const symbols = { '*': '×', '/': '÷', '-': '−', '+': '+' };
    return expression.replace(/(\d+)(\.\d*)?(E-?\d+)?|[-+*/]/g, (token, integer, decimals, exponent, at) => {
      if (integer === undefined) {
        const unary = at === 0 || '(+-*/'.includes(expression[at - 1]);
        return unary ? symbols[token] : `\u2009${symbols[token]}\u2009`;
      }
      return integer.replace(/\B(?=(\d{3})+$)/g, () => this.grouping)
        + (decimals ?? '').replace('.', this.decimal)
        + (exponent ?? '').replace('-', '−');
    });
  }
}
