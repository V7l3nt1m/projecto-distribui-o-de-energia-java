/* ═══════════════════════════════════════
   DistEnergia — pages.js
   Funções de renderização de cada página
   ═══════════════════════════════════════ */

const Pages = {

  /* ── Visão Geral ── */
  renderOverview() {
    const totalProd = State.nodes.reduce((s, n) => s + State.getNodeBalance(n).prod, 0);
    const totalCons = State.nodes.reduce((s, n) => s + State.getNodeBalance(n).cons, 0);

    const elProd = document.getElementById('ov-prod');
    const elCons = document.getElementById('ov-cons');
    if (elProd) elProd.textContent = totalProd.toFixed(1) + ' kW';
    if (elCons) elCons.textContent = totalCons.toFixed(1) + ' kW';

    /* balanço por nó */
    const bl = document.getElementById('balance-list');
    if (bl) {
      bl.innerHTML = State.nodes.map(n => {
        const { balance } = State.getNodeBalance(n);
        const color = balance >= 0 ? 'var(--green-mid)' : 'var(--red)';
        return `<div class="detail-row">
          <span class="label">${n.name}</span>
          <span style="color:${color};font-weight:600">${balance >= 0 ? '+' : ''}${balance.toFixed(1)} kWh</span>
        </div>`;
      }).join('') + `<div class="detail-row" style="font-weight:600">
        <span>Balanço Líquido</span>
        <span style="color:var(--green-mid)">+${(totalProd - totalCons).toFixed(1)} kWh</span>
      </div>`;
    }

    this.renderOvEvents();
  },

  renderOvEvents() {
    const el = document.getElementById('ov-events-list');
    if (!el) return;
    el.innerHTML = State.events.slice(0, 4).map(ev => `
      <div class="event-item">
        <div class="event-dot" style="background:${ev.color}"></div>
        <div>
          <span class="event-time" style="margin-right:8px;">${ev.time}</span>
          <span class="event-desc">${ev.desc}</span>
        </div>
      </div>`).join('');
  },

  /* ── Topologia ── */
  renderTopoEvents() {
    const el = document.getElementById('topo-events');
    if (!el) return;
    el.innerHTML = State.events.slice(0, 3).map(ev => `
      <div class="event-item">
        <div class="event-dot" style="background:${ev.color}"></div>
        <div>
          <div style="display:flex;gap:10px;align-items:baseline;">
            <span class="event-time">${ev.time}</span>
            <span class="event-desc">${ev.desc}</span>
          </div>
          <div style="font-size:11px;color:var(--text-muted);margin-top:2px;">${ev.from}</div>
        </div>
      </div>`).join('');

    /* nós activos */
    const na = document.getElementById('topo-nodes-active');
    if (na) na.textContent = State.nodes.filter(n => n.status === 'online').length;
  },

  /* ── Consumer Nodes ── */
  renderNodes() {
    const grid = document.getElementById('nodes-grid');
    if (!grid) return;
    grid.innerHTML = State.nodes.map(node => Nodes.cardHTML(node)).join('');
  },

  /* ── Eventos Kafka ── */
  renderEventsTable(filter) {
    const tbody = document.getElementById('events-tbody');
    if (!tbody) return;
    const list = filter ? State.events.filter(e => e.type === filter) : State.events;
    tbody.innerHTML = list.map(ev => `<tr>
      <td style="font-variant-numeric:tabular-nums;color:var(--text-muted)">${ev.time}</td>
      <td><span class="badge ${eventBadgeClass(ev.type)}" style="font-size:10px;">${ev.type}</span></td>
      <td style="color:var(--text-secondary)">${ev.from}</td>
      <td>${ev.desc}</td>
      <td><span class="badge badge-green" style="font-size:10px;">Processado</span></td>
    </tr>`).join('');
  }
};

/* filtro da tabela de eventos */
function filterEvents(val) {
  Pages.renderEventsTable(val || undefined);
}
