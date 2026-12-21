import { Calculator, CalculationError, Formatter } from './calculator.js';

const STORAGE_KEY = 'calculadora';
const MAX_HISTORY = 50;
const LONG_PRESS_MS = 500;
const MAX_FONT = 60;
const MIN_FONT = 32;

const scroll = document.getElementById('scroll');
const display = document.getElementById('display');
const preview = document.getElementById('preview');
const historyList = document.getElementById('history');
const install = document.getElementById('install');

const saved = load();
const calculator = new Calculator(saved.expression, saved.showingResult);
let history = saved.history ?? [];
const formatter = new Formatter(navigator.language);

function load() {
  try {
    return JSON.parse(localStorage.getItem(STORAGE_KEY)) ?? {};
  } catch {
    return {};
  }
}

function save() {
  const { expression, showingResult } = calculator;
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify({ expression, showingResult, history }));
  } catch {
    // En navegación privada puede no haber almacenamiento; la calculadora funciona igual.
  }
}

function press(key) {
  if (key === 'clear') calculator.clear();
  else if (key === 'backspace') calculator.backspace();
  else if (key === '=') return solve();
  else calculator.press(key);
  refresh();
}

function solve() {
  try {
    const solved = calculator.solve();
    if (solved !== null) {
      history = [...history, [solved, calculator.expression]].slice(-MAX_HISTORY);
      showHistory();
    }
    refresh();
  } catch (error) {
    if (!(error instanceof CalculationError)) throw error;
    preview.textContent = 'No se puede calcular';
  }
}

function longPress(key) {
  if (key === 'clear') {
    history = [];
    showHistory();
  }
  press('clear');
}

function refresh() {
  display.textContent = formatter.format(calculator.expression) || '0';
  const result = calculator.preview();
  preview.textContent = result === null ? '' : formatter.format(result);
  fitDisplay();
  save();
}

/** Encoge el texto hasta que quepa; si ni así cabe, se desplaza y muestra el final. */
function fitDisplay() {
  display.style.fontSize = `${MAX_FONT}px`;
  const style = getComputedStyle(display);
  const padding = parseFloat(style.paddingLeft) + parseFloat(style.paddingRight);
  const ratio = (scroll.clientWidth - padding) / (display.scrollWidth - padding);
  if (ratio < 1) display.style.fontSize = `${Math.max(MIN_FONT, Math.floor(MAX_FONT * ratio))}px`;
  scroll.scrollLeft = scroll.scrollWidth;
}

function showHistory() {
  historyList.replaceChildren(...history.map(([expression, result]) => {
    const row = document.createElement('button');
    row.textContent = `${formatter.format(expression)} = ${formatter.format(result)}`;
    row.addEventListener('click', () => {
      calculator.insert(result);
      refresh();
    });
    return row;
  }));
  historyList.scrollTop = historyList.scrollHeight;
}

for (const button of document.querySelectorAll('[data-key]')) {
  const { key } = button.dataset;
  let timer;
  let held = false;
  if (key === 'clear' || key === 'backspace') {
    button.addEventListener('pointerdown', () => {
      held = false;
      timer = setTimeout(() => {
        held = true;
        longPress(key);
      }, LONG_PRESS_MS);
    });
    for (const end of ['pointerup', 'pointercancel', 'pointerleave']) {
      button.addEventListener(end, () => clearTimeout(timer));
    }
  }
  button.addEventListener('click', () => {
    if (!held) press(key);
    held = false;
  });
}

document.addEventListener('keydown', (event) => {
  if (event.ctrlKey || event.metaKey || event.altKey) return;
  const aliases = { Backspace: 'backspace', Escape: 'clear', Enter: '=', ',': '.', ')': '(' };
  const key = aliases[event.key] ?? event.key;
  if (event.key === 'Enter' && document.activeElement.matches('button:focus-visible')) return;
  if (!document.querySelector(`[data-key="${CSS.escape(key)}"]`)) return;
  event.preventDefault();
  press(key);
});

// iOS solo aplica :active si hay algún escuchador táctil.
document.addEventListener('touchstart', () => {}, { passive: true });
window.addEventListener('resize', fitDisplay);

const isIphone = /iPhone|iPad|iPod/.test(navigator.userAgent);
install.hidden = !isIphone || matchMedia('(display-mode: standalone)').matches || navigator.standalone === true;

document.querySelector('[data-key="."]').textContent = formatter.decimal;
showHistory();
refresh();

navigator.serviceWorker?.register('sw.js');
