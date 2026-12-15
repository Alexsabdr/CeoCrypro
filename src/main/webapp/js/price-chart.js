$(function () {
    var chartBox = $('#chart-box');
    var chartSelect = $('#coinId');
    if (chartBox.length === 0 || chartSelect.find('option').length === 0) return;

    const SVG_NS = 'http://www.w3.org/2000/svg';

    let WIDTH = 800;
    const HEIGHT = 260;
    const PAD = { top: 12, right: 78, bottom: 24, left: 8 };
    const CANDLE_SLOTS = 30;
    const GREEN = '#10b981';
    const RED = '#ef4444';

    const titleEl = $('#chart-title');
    const priceEl = $('#chart-price');
    const changeEl = $('#chart-change');
    const legendEl = $('#chart-legend');
    const periodEl = $('#chart-period');
    const modeButtons = $('[data-chart-mode]');

    let mode = '60';
    let points = [];
    let candles = [];
    let lines = [];
    let markers = [];

    const svg = (tag, attrs) => {
        const el = document.createElementNS(SVG_NS, tag);
        for (const name in attrs) {
            el.setAttribute(name, attrs[name]);
        }
        return el;
    }

    const fmt = (value) => {
        const digits = value >= 100 ? 2 : (value >= 1 ? 4 : 6);
        return value.toFixed(digits);
    }

    const fmtTime = (ms) => {
        const d = new Date(ms);
        return String(d.getHours()).padStart(2, '0') + ':' + String(d.getMinutes()).padStart(2, '0');
    }

    const selectedSymbol = () => chartSelect.find('option:selected').attr('data-symbol');
    const isCandles = () => mode !== 'line';

    const collectPositionLines = () => {
        const result = [];
        $('[data-position-row]').each(function () {
            const row = $(this);
            if (row.attr('data-symbol') !== selectedSymbol()) return;
            const side = row.attr('data-side') === 'LONG' ? 'Long' : 'Short';
            result.push({ price: parseFloat(row.attr('data-entry')), label: 'Вход ' + side, color: '#60a5fa' });
            result.push({ price: parseFloat(row.attr('data-liq')), label: 'Ликвидация', color: RED });
        });
        return result;
    }

    const collectOpenMarkers = () => {
        const result = [];
        $('[data-position-row]').each(function () {
            const row = $(this);
            if (row.attr('data-symbol') !== selectedSymbol()) return;
            result.push({
                time: Number(row.attr('data-opened')),
                price: parseFloat(row.attr('data-entry')),
                side: row.attr('data-side'),
                leverage: row.attr('data-leverage')
            });
        });
        return result;
    }

    const draw = () => {
        WIDTH = Math.max(320, chartBox.innerWidth() || 800);
        chartBox.empty();

        const count = isCandles() ? candles.length : points.length;
        if (count < (isCandles() ? 1 : 2)) {
            chartBox.html('<p class="empty">Собираем историю цен… Первые точки появятся через несколько секунд.</p>');
            return;
        }

        const lows = isCandles() ? candles.map((c) => c.low) : points.map((p) => p.price);
        const highs = isCandles() ? candles.map((c) => c.high) : points.map((p) => p.price);
        let min = Math.min(...lows);
        let max = Math.max(...highs);

        const first = isCandles() ? candles[0].open : points[0].price;
        const last = isCandles() ? candles[candles.length - 1].close : points[points.length - 1].price;

        const span0 = Math.max(max - min, max * 0.002);
        const visible = [];
        const hidden = [];
        for (let i = 0; i < lines.length; i++) {
            const l = lines[i];
            if (l.price >= min - span0 * 2 && l.price <= max + span0 * 2) {
                visible.push(l);
                min = Math.min(min, l.price);
                max = Math.max(max, l.price);
            } else {
                hidden.push(l);
            }
        }

        const span = Math.max(max - min, max * 0.002);
        min -= span * 0.08;
        max += span * 0.08;

        const plotW = WIDTH - PAD.left - PAD.right;
        const plotH = HEIGHT - PAD.top - PAD.bottom;
        const bottom = PAD.top + plotH;

        const y = (price) => PAD.top + (max - price) / (max - min) * plotH;

        const root = svg('svg', { viewBox: '0 0 ' + WIDTH + ' ' + HEIGHT, class: 'chart-svg' });

        for (let i = 0; i <= 4; i++) {
            const value = min + (max - min) * i / 4;
            const gy = y(value);
            root.appendChild(svg('line', { x1: PAD.left, x2: WIDTH - PAD.right, y1: gy, y2: gy, class: 'chart-grid' }));
            const label = svg('text', { x: WIDTH - PAD.right + 6, y: gy + 4, class: 'chart-axis' });
            label.textContent = fmt(value);
            root.appendChild(label);
        }

        const t0 = isCandles() ? candles[0].time : points[0].time;
        const t1 = isCandles() ? candles[candles.length - 1].time : points[points.length - 1].time;
        const left = svg('text', { x: PAD.left, y: HEIGHT - 6, class: 'chart-axis' });
        left.textContent = fmtTime(t0);
        root.appendChild(left);
        const rightX = isCandles()
            ? PAD.left + plotW * candles.length / Math.max(candles.length, CANDLE_SLOTS)
            : WIDTH - PAD.right;
        if (!isCandles() || candles.length >= 4) {
            const right = svg('text', { x: rightX, y: HEIGHT - 6, class: 'chart-axis', 'text-anchor': 'end' });
            right.textContent = fmtTime(t1);
            root.appendChild(right);
        }

        const up = last >= first;
        const color = up ? GREEN : RED;

        const view = isCandles()
            ? drawCandles(root, y, plotW)
            : drawLine(root, y, plotW, bottom, color);
        const hover = view.hover;

        const earlier = [];
        for (let i = 0; i < markers.length; i++) {
            const m = markers[i];
            const mx = view.xAt(m.time);
            if (mx === null) {
                earlier.push(m);
                continue;
            }
            const long = m.side === 'LONG';
            const mColor = long ? GREEN : RED;
            const my = Math.min(bottom, Math.max(PAD.top, y(m.price)));
            root.appendChild(svg('line', {
                x1: mx, x2: mx, y1: PAD.top, y2: bottom,
                stroke: mColor, 'stroke-width': 1.2, 'stroke-dasharray': '3 3'
            }));
            root.appendChild(svg('circle', { cx: mx, cy: my, r: 5, fill: mColor, stroke: '#fff', 'stroke-width': 2 }));
            const nearRight = mx > WIDTH - PAD.right - 110;
            const label = svg('text', {
                x: nearRight ? mx - 6 : mx + 6, y: PAD.top + 26,
                fill: mColor, class: 'chart-axis', 'text-anchor': nearRight ? 'end' : 'start'
            });
            label.textContent = (long ? '▲ Long' : '▼ Short') + ' x' + m.leverage + ' ' + fmtTime(m.time);
            root.appendChild(label);
        }

        for (let i = 0; i < visible.length; i++) {
            const l = visible[i];
            const ly = y(l.price);
            root.appendChild(svg('line', {
                x1: PAD.left, x2: WIDTH - PAD.right, y1: ly, y2: ly,
                stroke: l.color, 'stroke-width': 1.2, 'stroke-dasharray': '6 4'
            }));
            const text = svg('text', { x: PAD.left + 4, y: ly - 4, fill: l.color, class: 'chart-axis' });
            text.textContent = l.label + ' ' + fmt(l.price);
            root.appendChild(text);
        }

        const cross = svg('line', { y1: PAD.top, y2: bottom, class: 'chart-cross', visibility: 'hidden' });
        const dot = svg('circle', { r: 4, fill: color, visibility: 'hidden' });
        const tip = svg('text', { class: 'chart-tip', visibility: 'hidden' });
        root.appendChild(cross);
        root.appendChild(dot);
        root.appendChild(tip);

        $(root).on('mousemove', function (e) {
            const rect = root.getBoundingClientRect();
            const mx = (e.clientX - rect.left) / rect.width * WIDTH;
            const h = hover(mx);
            cross.setAttribute('x1', h.x);
            cross.setAttribute('x2', h.x);
            tip.textContent = h.text;
            if (isCandles()) {
                tip.setAttribute('x', PAD.left + 4);
                tip.setAttribute('y', PAD.top + 12);
            } else {
                dot.setAttribute('cx', h.x);
                dot.setAttribute('cy', h.y);
                dot.setAttribute('visibility', 'visible');
                tip.setAttribute('x', Math.min(h.x + 8, WIDTH - PAD.right - 120));
                tip.setAttribute('y', Math.max(h.y - 10, PAD.top + 12));
            }
            cross.setAttribute('visibility', 'visible');
            tip.setAttribute('visibility', 'visible');
        });
        $(root).on('mouseleave', function () {
            cross.setAttribute('visibility', 'hidden');
            dot.setAttribute('visibility', 'hidden');
            tip.setAttribute('visibility', 'hidden');
        });

        chartBox.append(root);

        const changePct = (last - first) / first * 100;
        priceEl.text(fmt(last) + ' USDT');
        changeEl.text((changePct >= 0 ? '+' : '') + changePct.toFixed(2) + '%');
        changeEl.attr('class', 'chart-change mono ' + (up ? 'pnl-positive' : 'pnl-negative'));

        const notes = [];
        if (hidden.length > 0) {
            notes.push('За пределами графика: ' + hidden.map((l) => l.label + ' ' + fmt(l.price)).join(', '));
        }
        if (earlier.length > 0) {
            notes.push('Открыты раньше начала графика: '
                + earlier.map((m) => (m.side === 'LONG' ? 'Long' : 'Short') + ' x' + m.leverage + ' в ' + fmtTime(m.time)).join(', '));
        }
        legendEl.text(notes.join('. '));
    }

    const drawLine = (root, y, plotW, bottom, color) => {
        const t0 = points[0].time;
        const t1 = points[points.length - 1].time;
        const x = (time) => PAD.left + (time - t0) / Math.max(1, t1 - t0) * plotW;

        const coords = points.map((p) => x(p.time).toFixed(1) + ',' + y(p.price).toFixed(1)).join(' ');

        const gradId = 'chart-fill';
        const defs = svg('defs', {});
        const grad = svg('linearGradient', { id: gradId, x1: 0, y1: 0, x2: 0, y2: 1 });
        grad.appendChild(svg('stop', { offset: '0%', 'stop-color': color, 'stop-opacity': 0.28 }));
        grad.appendChild(svg('stop', { offset: '100%', 'stop-color': color, 'stop-opacity': 0 }));
        defs.appendChild(grad);
        root.appendChild(defs);

        root.appendChild(svg('polygon', {
            points: x(t0) + ',' + bottom + ' ' + coords + ' ' + x(t1) + ',' + bottom,
            fill: 'url(#' + gradId + ')'
        }));
        root.appendChild(svg('polyline', { points: coords, fill: 'none', stroke: color, 'stroke-width': 2 }));

        return {
            hover: (mx) => {
                let best = points[0];
                for (let i = 1; i < points.length; i++) {
                    if (Math.abs(x(points[i].time) - mx) < Math.abs(x(best.time) - mx)) best = points[i];
                }
                return { x: x(best.time), y: y(best.price), text: fmtTime(best.time) + '  ' + fmt(best.price) };
            },
            xAt: (time) => time < t0 ? null : x(Math.min(time, t1))
        }
    }

    const drawCandles = (root, y, plotW) => {
        const slots = Math.max(candles.length, CANDLE_SLOTS);
        const step = plotW / slots;
        const bodyW = Math.max(2, step * 0.7);
        const cx = (i) => PAD.left + step * i + step / 2;

        candles.forEach((c, i) => {
            const color = c.close >= c.open ? GREEN : RED;

            root.appendChild(svg('line', { x1: cx(i), x2: cx(i), y1: y(c.high), y2: y(c.low), stroke: color, 'stroke-width': 1 }));

            const top = y(Math.max(c.open, c.close));
            const height = Math.max(1, Math.abs(y(c.open) - y(c.close)));
            root.appendChild(svg('rect', { x: cx(i) - bodyW / 2, y: top, width: bodyW, height: height, fill: color }));
        });

        const intervalMs = Number(mode) * 1000;
        return {
            hover: (mx) => {
                const i = Math.min(candles.length - 1, Math.max(0, Math.floor((mx - PAD.left) / step)));
                const c = candles[i];
                return {
                    x: cx(i),
                    y: y(c.close),
                    text: fmtTime(c.time) + '  O ' + fmt(c.open) + '  H ' + fmt(c.high) + '  L ' + fmt(c.low) + '  C ' + fmt(c.close)
                };
            },
            xAt: (time) => {
                if (time < candles[0].time) return null;
                const bucket = Math.floor(time / intervalMs) * intervalMs;
                let i = candles.findIndex((c) => c.time === bucket);
                if (i === -1) i = candles.length - 1;
                const inside = Math.min(1, (time - candles[i].time) / intervalMs);
                return PAD.left + step * i + step * inside;
            }
        }
    }

    const load = () => {
        if (document.hidden) return;
        let url = '/prices/history?coinId=' + encodeURIComponent(chartSelect.val());
        if (isCandles()) {
            url += '&interval=' + mode;
        }
        $.ajax({
            url: appUrl(url),
            type: 'GET',
            success: function (data) {
                if (isCandles()) {
                    candles = data.map((c) => ({
                        time: c.time,
                        open: parseFloat(c.open),
                        high: parseFloat(c.high),
                        low: parseFloat(c.low),
                        close: parseFloat(c.close)
                    }));
                } else {
                    points = data.map((p) => ({ time: p.time, price: parseFloat(p.price) }));
                }
                lines = collectPositionLines();
                markers = collectOpenMarkers();
                draw();
            },
            error: function () {
                chartBox.html('<p class="empty">Не удалось загрузить график</p>');
            }
        });
    }

    const PERIOD_TEXT = {
        line: 'последние 30 минут, точка каждые 5 секунд',
        '60': 'свеча = 1 минута, последние 30 минут',
        '300': 'свеча = 5 минут, последние 30 минут'
    };
    const setMode = (newMode) => {
        mode = newMode;
        modeButtons.each(function () {
            $(this).toggleClass('active', $(this).attr('data-chart-mode') === mode);
        });
        periodEl.text(PERIOD_TEXT[mode]);
        load();
    }
    modeButtons.on('click', function () {
        setMode($(this).attr('data-chart-mode'));
    });

    chartSelect.on('change', function () {
        titleEl.text('График ' + selectedSymbol());
        load();
    });

    $(window).on('resize', draw);

    titleEl.text('График ' + selectedSymbol());
    setMode(mode);
    setInterval(load, 5000);
});
