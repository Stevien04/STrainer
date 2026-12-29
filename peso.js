// Sección Peso: guarda los datos en el teléfono (localStorage) y alimenta la tarjeta del Dashboard.
(() => {
  const KEY = 'gym.peso'; // { height: m, goal: kg, entries: [{ date: 'AAAA-MM-DD', kg }] } ordenado por fecha
  const DAY = 86400000;

  /* ---------- Datos ---------- */
  const load = () => {
    try { return JSON.parse(localStorage.getItem(KEY)); } catch { return null; }
  };
  let profile = load();

  const save = (next) => {
    profile = next;
    localStorage.setItem(KEY, JSON.stringify(profile));
    renderCard();
  };

  const iso = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  const parse = (s) => { const [y, m, d] = s.split('-').map(Number); return new Date(y, m - 1, d); };
  const daysAgo = (s) => Math.round((parse(iso(new Date())) - parse(s)) / DAY);
  const fmt = (d, options) => d.toLocaleDateString('es', options).replace('.', '');
  const kg = (n) => `${n.toFixed(1)} kg`;
  const signed = (n) => `${n.toFixed(1) === '0.0' || n.toFixed(1) === '-0.0' ? '' : n < 0 ? '-' : '+'}${Math.abs(n).toFixed(1)} kg`;
  const number = (text) => { const t = text.trim().replace(',', '.'); return /^\d+(\.\d+)?$/.test(t) ? Number(t) : NaN; };
  // Se pide en metros; si escriben 175 se entiende como centímetros.
  const meters = (text) => { const n = number(text); return n > 3 ? n / 100 : n; };

  /* ---------- Cálculos ---------- */
  const STATES = [
    { max: 18.5, name: 'Bajo peso', key: 'low' },
    { max: 25, name: 'Peso saludable', key: 'ok' },
    { max: 30, name: 'Sobrepeso', key: 'over' },
    { max: Infinity, name: 'Obesidad', key: 'high' },
  ];
  const bmi = (w, h) => Math.round((w / (h * h)) * 10) / 10;
  const stateOf = (value) => STATES.find((s) => value < s.max);
  const ideal = (h) => ({ min: 18.5 * h * h, max: 24.9 * h * h, mid: 22 * h * h });

  // Ritmo semanal según el peso y el IMC de la persona.
  const pace = (current, goal, h) => {
    if (Math.abs(current - goal) < 0.05) return null;
    const losing = goal < current;
    const [a, b] = !losing ? [0.0025, 0.005] : bmi(current, h) >= 25 ? [0.005, 0.01] : [0.0025, 0.005];
    const min = Math.max(0.1, Math.round(current * a * 10) / 10);
    const max = Math.max(min, Math.min(1, Math.round(current * b * 10) / 10));
    const left = Math.abs(current - goal);
    return { losing, min, max, left, weeks: [Math.ceil(left / max), Math.ceil(left / min)] };
  };
  const span = (a, b) => (a === b ? `${a}` : `${a} a ${b}`);

  const group = (keyOf, labelOf, titleOf) => {
    const map = new Map();
    for (const e of profile.entries) {
      const k = keyOf(parse(e.date));
      if (!map.has(k)) map.set(k, []);
      map.get(k).push(e.kg);
    }
    return [...map].map(([k, v]) => ({ label: labelOf(parse(k)), title: titleOf(parse(k)), kg: v.reduce((x, y) => x + y) / v.length }));
  };
  const monday = (d) => iso(new Date(d.getFullYear(), d.getMonth(), d.getDate() - ((d.getDay() + 6) % 7)));
  const PERIODS = {
    day: () => group(iso, (d) => `${'DLMXJVS'[d.getDay()]} ${d.getDate()}`, (d) => fmt(d, { weekday: 'long', day: 'numeric', month: 'short' })),
    week: () => group(monday, (d) => fmt(d, { day: 'numeric', month: 'short' }), (d) => `Semana del ${fmt(d, { day: 'numeric', month: 'short' })}`),
    month: () => group((d) => iso(new Date(d.getFullYear(), d.getMonth(), 1)), (d) => fmt(d, { month: 'short' }), (d) => fmt(d, { month: 'long', year: 'numeric' })),
  };

  /* ---------- Gráfica: curva monótona, no inventa picos entre registros ---------- */
  const drawChart = (svg, labelsEl, values, labels) => {
    const id = svg.id;
    const min = Math.min(...values);
    const range = Math.max(...values) - min;
    const step = 380 / values.length;
    const points = values.map((v, i) => [(i + 0.5) * step, range ? 78 - ((v - min) / range) * 50 : 56]);
    const slopes = points.slice(1).map(([, y], i) => (y - points[i][1]) / step);
    const tangents = points.map((_, i) => {
      const a = slopes[i - 1] ?? slopes[i], b = slopes[i] ?? slopes[i - 1];
      return a * b > 0 ? (2 * a * b) / (a + b) : 0;
    });
    const curve = points.slice(1).map(([x, y], i) => {
      const [px, py] = points[i];
      return `C${px + step / 3} ${py + (tangents[i] * step) / 3} ${x - step / 3} ${y - (tangents[i + 1] * step) / 3} ${x} ${y}`;
    }).join('');
    const [fx, fy] = points[0];
    const [lx, ly] = points.at(-1);
    svg.setAttribute('aria-label', `Registros: ${values.map((v) => v.toFixed(1)).join(', ')} kg`);
    svg.innerHTML = `
      <defs>
        <linearGradient id="${id}-shade" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="var(--chart)" stop-opacity=".45"/><stop offset="1" stop-color="var(--chart)" stop-opacity="0"/></linearGradient>
        <linearGradient id="${id}-edges"><stop offset="0" stop-color="#000"/><stop offset=".09" stop-color="#fff"/><stop offset=".92" stop-color="#fff"/><stop offset="1" stop-color="#000"/></linearGradient>
        <mask id="${id}-mask" maskUnits="userSpaceOnUse" x="0" y="0" width="380" height="104"><path fill="url(#${id}-edges)" d="M0 0H380V104H0Z"/></mask>
      </defs>
      <path class="area" fill="url(#${id}-shade)" mask="url(#${id}-mask)" d="M0 104V${fy}H${fx}${curve}H380V104Z"/>
      ${curve ? `<path class="line" d="M${fx} ${fy}${curve}"/>` : ''}
      <circle class="halo" cx="${lx}" cy="${ly}" r="13"/>
      <g class="last"><circle class="today" cx="${lx}" cy="${ly}" r="6"/><text x="${lx}" y="${ly - 20}">${values.at(-1).toFixed(1)}</text></g>`;
    labelsEl.style.gridTemplateColumns = `repeat(${values.length}, 1fr)`;
    labelsEl.innerHTML = labels.map((l) => `<span>${l}</span>`).join('');
  };

  /* ---------- Tarjeta del Dashboard ---------- */
  const renderCard = () => {
    $('weight-empty').hidden = !!profile;
    $('weight-full').hidden = !profile;
    if (!profile) return;
    const { entries, goal } = profile;
    const start = entries[0].kg;
    const last = entries.at(-1);
    const current = last.kg;

    $('weight').textContent = current.toFixed(1);
    const week = entries.filter((e) => daysAgo(e.date) <= 7);
    const delta = week.length > 1 ? current - week[0].kg : null;
    const shown = delta === null ? '' : signed(delta);
    $('trend').hidden = delta === null;
    $('trend').classList.toggle('up', delta > 0);
    $('trend').innerHTML = (/^[+-]/.test(shown) ? '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 5v14M6 13l6 6 6-6"/></svg>' : '') + shown;
    $('trend-label').textContent = delta !== null ? 'esta semana' : daysAgo(last.date) === 0 ? 'registrado hoy' : `el ${fmt(parse(last.date), { day: 'numeric', month: 'short' })}`;

    const recent = entries.slice(-7);
    drawChart($('spark'), $('days'), recent.map((e) => e.kg), recent.map((e) => 'DLMXJVS'[parse(e.date).getDay()]));

    const change = start - current;
    const done = start === goal ? 1 : change / (start - goal);
    $('goal').textContent = `${current.toFixed(1)} / ${+goal.toFixed(1)} kg`;
    $('progress').textContent = Math.abs(change) < 0.05 ? 'Aún sin cambios' : `${kg(Math.abs(change))} ${change > 0 ? 'menos' : 'más'} desde el inicio`;
    $('goal-start').textContent = `Inicio ${+start.toFixed(1)} kg`;
    $('goal-end').textContent = `Meta ${+goal.toFixed(1)} kg`;
    $('goal-fill').style.width = $('goal-marker').style.width = `${Math.min(1, Math.max(0, done)) * 100}%`;
  };

  /* ---------- Pantalla: IMC ---------- */
  const bmiCard = (w, h) => {
    const value = bmi(w, h);
    const state = stateOf(value);
    const range = ideal(h);
    const at = (Math.min(40, Math.max(15, value)) - 15) / 25;
    return `
      <div class="row"><h2>Tu IMC</h2><span class="state" data-state="${state.key}"><i class="swatch"></i>${state.name}</span></div>
      <p class="figure">${value.toFixed(1)}</p>
      <div class="scale" aria-hidden="true"><i data-state="low"></i><i data-state="ok"></i><i data-state="over"></i><i data-state="high"></i><b style="left:${at * 100}%"></b></div>
      <div class="ticks" aria-hidden="true"><span style="left:14%">18.5</span><span style="left:40%">25</span><span style="left:60%">30</span></div>
      <dl class="facts">
        <div><dt>Peso indicado para tu altura</dt><dd>${range.min.toFixed(1)} a ${kg(range.max)}</dd></div>
        <div><dt>Peso ideal de referencia</dt><dd>${kg(range.mid)}</dd></div>
      </dl>`;
  };

  /* ---------- Pantalla: formulario inicial / edición ---------- */
  const setup = $('setup');
  let editing = false;

  const readSetup = () => ({
    current: editing ? profile.entries.at(-1).kg : number(setup.current.value),
    height: meters(setup.height.value),
    goal: number(setup.goal.value),
  });
  const validWeight = (n) => n >= 30 && n <= 300;
  const validHeight = (n) => n >= 1.2 && n <= 2.3;

  const setError = (input, message) => {
    input.setAttribute('aria-invalid', !!message);
    $(`${input.id}-error`).textContent = message;
  };
  const goalError = ({ current, height, goal }) => {
    if (!validWeight(goal)) return 'Escribe un peso entre 30 y 300 kg.';
    const { min } = ideal(height);
    return validHeight(height) && goal < current && goal < min - 0.05
      ? `Es un peso demasiado bajo para tu altura. Elige ${kg(Math.ceil(min * 10) / 10)} o más.` : '';
  };

  const preview = () => {
    const { current, height } = readSetup();
    const ready = validWeight(current) && validHeight(height);
    $('setup-bmi').hidden = !ready;
    if (ready) $('setup-bmi').innerHTML = bmiCard(current, height);
  };

  setup.addEventListener('input', (e) => {
    if (e.target.getAttribute('aria-invalid') === 'true') setError(e.target, '');
    preview();
  });

  setup.addEventListener('submit', (e) => {
    e.preventDefault();
    const v = readSetup();
    if (!editing) setError(setup.current, validWeight(v.current) ? '' : 'Escribe un peso entre 30 y 300 kg.');
    setError(setup.height, validHeight(v.height) ? '' : 'Escribe tu altura en metros, por ejemplo 1.75.');
    setError(setup.goal, goalError(v));
    const wrong = setup.querySelector('[aria-invalid="true"]');
    if (wrong) { wrong.focus(); return; }
    save({
      height: v.height,
      goal: v.goal,
      entries: editing ? profile.entries : [{ date: iso(new Date()), kg: v.current }],
    });
    editing = false;
    document.activeElement?.blur();
    renderScreen();
    $('peso').scrollTop = 0;
  });

  $('edit').addEventListener('click', () => {
    editing = true;
    setup.height.value = profile.height.toFixed(2);
    setup.goal.value = +profile.goal.toFixed(1);
    renderScreen();
    $('peso').scrollTop = 0;
  });
  $('cancel').addEventListener('click', () => { editing = false; renderScreen(); });

  /* ---------- Pantalla: registrar peso ---------- */
  const entry = $('entry');
  entry.addEventListener('submit', (e) => {
    e.preventDefault();
    const value = number(entry.kg.value);
    const today = iso(new Date());
    const date = entry.date.value;
    const message = !validWeight(value) ? 'Escribe un peso entre 30 y 300 kg.' : !date || date > today ? 'Elige una fecha que no sea futura.' : '';
    entry.kg.setAttribute('aria-invalid', !validWeight(value));
    $('entry-error').textContent = message;
    $('entry-ok').textContent = '';
    if (message) return;
    const replaced = profile.entries.some((x) => x.date === date);
    save({
      ...profile,
      entries: [...profile.entries.filter((x) => x.date !== date), { date, kg: value }].sort((a, b) => a.date.localeCompare(b.date)),
    });
    renderScreen();
    entry.kg.value = '';
    document.activeElement?.blur();
    $('entry-ok').textContent = `${replaced ? 'Actualizado' : 'Guardado'}: ${kg(value)}, ${date === today ? 'hoy' : fmt(parse(date), { day: 'numeric', month: 'long' })}`;
  });
  entry.addEventListener('input', () => { $('entry-error').textContent = ''; $('entry-ok').textContent = ''; });

  /* ---------- Pantalla: progreso ---------- */
  const tabs = $('period');
  const renderProgress = () => {
    const kind = tabs.querySelector(':checked').value;
    const all = PERIODS[kind]();
    const visible = all.slice(-7);
    drawChart($('history'), $('history-labels'), visible.map((p) => p.kg), visible.map((p) => p.label));
    $('history-note').textContent = kind === 'day' ? 'Tus últimos registros' : kind === 'week' ? 'Promedio de cada semana' : 'Promedio de cada mes';
    const first = all.length - visible.length;
    $('history-list').innerHTML = visible.map((p, i) => {
      const before = all[first + i - 1];
      return `<li><span>${p.title}</span><b>${kg(p.kg)}</b><span class="soft">${before ? signed(p.kg - before.kg) : 'Inicio'}</span></li>`;
    }).reverse().join('');
  };
  tabs.addEventListener('change', renderProgress);

  const renderPlan = (current) => {
    const p = pace(current, profile.goal, profile.height);
    if (!p) {
      $('plan').innerHTML = '<h2>Recomendado por semana</h2><p class="figure small">Mantener tu peso</p><p class="soft">Ya estás en tu peso destinado.</p>';
      return;
    }
    const verb = p.losing ? 'Bajar' : 'Subir';
    $('plan').innerHTML = `
      <h2>Recomendado por semana</h2>
      <p class="figure small">${verb} ${span(p.min.toFixed(1), p.max.toFixed(1))} kg</p>
      <dl class="facts">
        <div><dt>Al mes</dt><dd>${span((p.min * 4).toFixed(1), (p.max * 4).toFixed(1))} kg</dd></div>
        <div><dt>Te falta para tu peso destinado</dt><dd>${kg(p.left)}</dd></div>
        <div><dt>Tiempo estimado</dt><dd>${span(...p.weeks)} ${p.weeks[1] === 1 ? 'semana' : 'semanas'}</dd></div>
      </dl>`;
  };

  const renderScreen = () => {
    const form = !profile || editing;
    setup.hidden = !form;
    $('detail').hidden = form;
    $('peso-title').textContent = !profile ? 'Tus datos iniciales' : editing ? 'Editar mis datos' : 'Mi peso';
    if (form) {
      $('current-field').hidden = editing;
      $('cancel').hidden = !editing;
      ['height', 'goal', 'current'].forEach((n) => setError(setup[n], ''));
      preview();
      return;
    }
    const current = profile.entries.at(-1).kg;
    $('now-current').textContent = kg(current);
    $('now-goal').textContent = kg(profile.goal);
    $('now-height').textContent = `${profile.height.toFixed(2)} m`;
    $('detail-bmi').innerHTML = bmiCard(current, profile.height);
    entry.date.value = entry.date.max = iso(new Date());
    $('entry-ok').textContent = $('entry-error').textContent = '';
    renderPlan(current);
    renderProgress();
  };

  /* ---------- Navegación ---------- */
  const route = (first) => {
    const peso = location.hash === '#/peso';
    const show = peso ? $('peso') : $('home');
    const hide = peso ? $('home') : $('peso');
    if (!first && !show.hidden) return;
    hide.hidden = true;
    show.hidden = false;
    if (peso) { editing = false; renderScreen(); show.scrollTop = 0; }
    if (first === true) return;
    $('home').classList.remove('intro'); // la entrada del Dashboard se ve una sola vez
    show.classList.add('swap');
  };
  addEventListener('hashchange', () => route());

  renderCard();
  route(true);
})();
