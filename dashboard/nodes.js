/* ═══════════════════════════════════════
   DistEnergia — nodes.js
   CRUD de Consumer Nodes e Dispositivos
   ═══════════════════════════════════════ */

const Nodes = {

  /* ── Adicionar nó ── */
  add() {
    const name = document.getElementById('new-node-name').value.trim();
    if (!name) { showToast('Introduza um nome para o nó!'); return; }

    const type = document.getElementById('new-node-type').value;
    const prod = parseFloat(document.getElementById('new-node-prod').value) || 0;
    const cons = parseFloat(document.getElementById('new-node-cons').value) || 0;
    const id   = State.nodes.length ? Math.max(...State.nodes.map(n => n.id)) + 1 : 1;

    State.nodes.push({
      id, name, type, status: 'online',
      devices: {
        consumption: cons ? [{ id: 1, name: 'Dispositivo inicial', power: cons, priority: 3, profile: 'Contínuo', state: 'Activo' }] : [],
        production:  prod ? [{ id: 1, name: 'Produção inicial', capacity: prod, actual: prod, state: 'Activo' }] : [],
        storage: []
      }
    });

    State.pushEvent('ENERGY_PRODUCTION_UPDATED', name, 'Novo nó adicionado à rede');
    closeModal('modal-add-node');
    Pages.renderNodes();
    Pages.renderTopoEvents();
    document.getElementById('new-node-name').value = '';
    showToast('Nó adicionado com sucesso!');
  },

  /* ── Remover nó ── */
  remove(id) {
    if (!confirm('Remover este nó da rede?')) return;
    const node = State.nodes.find(n => n.id === id);
    State.nodes = State.nodes.filter(n => n.id !== id);
    State.pushEvent('ENERGY_NODE_UNAVAILABLE', node.name, 'Nó removido da rede');
    Pages.renderNodes();
    Pages.renderTopoEvents();
    showToast('Nó removido.');
  },

  /* ── Activar / desactivar nó ── */
  toggleStatus(id) {
    const node = State.nodes.find(n => n.id === id);
    node.status = node.status === 'online' ? 'offline' : 'online';
    State.pushEvent(
      node.status === 'online' ? 'ENERGY_PRODUCTION_UPDATED' : 'ENERGY_NODE_UNAVAILABLE',
      node.name,
      node.status === 'online' ? 'Nó reconectado' : 'Nó desconectado'
    );
    Pages.renderNodes();
    Pages.renderTopoEvents();
    showToast(node.status === 'online' ? 'Nó activado.' : 'Nó desactivado.');
  },

  /* ── Abrir modal de dispositivo ── */
  openAddDevice(nodeId) {
    State.targetNodeId = nodeId;
    const node = State.nodes.find(n => n.id === nodeId);
    document.getElementById('modal-device-title').textContent = 'Adicionar Dispositivo — ' + node.name;
    document.getElementById('dev-name').value = '';
    document.getElementById('dev-type').value = 'consumption';
    Nodes.onDevTypeChange();
    openModal('modal-add-device');
  },

  /* ── Trocar campos do formulário de dispositivo ── */
  onDevTypeChange() {
    const v = document.getElementById('dev-type').value;
    document.getElementById('dev-fields-consumption').style.display = v === 'consumption' ? '' : 'none';
    document.getElementById('dev-fields-production').style.display  = v === 'production'  ? '' : 'none';
    document.getElementById('dev-fields-storage').style.display     = v === 'storage'     ? '' : 'none';
  },

  /* ── Adicionar dispositivo ── */
  addDevice() {
    const node  = State.nodes.find(n => n.id === State.targetNodeId);
    const type  = document.getElementById('dev-type').value;
    const name  = document.getElementById('dev-name').value.trim() || 'Dispositivo';
    const state = document.getElementById('dev-state').value;

    if (type === 'consumption') {
      node.devices.consumption.push({
        id:       State.nextId(node.devices.consumption),
        name,
        power:    parseFloat(document.getElementById('dev-power').value)    || 0,
        priority: parseInt(document.getElementById('dev-priority').value)   || 3,
        profile:  document.getElementById('dev-profile').value,
        state
      });
      State.pushEvent('ENERGY_CONSUMPTION_UPDATED', node.name, `Dispositivo '${name}' adicionado`);

    } else if (type === 'production') {
      node.devices.production.push({
        id:       State.nextId(node.devices.production),
        name,
        capacity: parseFloat(document.getElementById('dev-cap-prod').value)    || 0,
        actual:   parseFloat(document.getElementById('dev-prod-actual').value)  || 0,
        state
      });
      State.pushEvent('ENERGY_PRODUCTION_UPDATED', node.name, `Produtor '${name}' adicionado`);

    } else {
      node.devices.storage.push({
        id:        State.nextId(node.devices.storage),
        name,
        capacity:  parseFloat(document.getElementById('dev-cap-kwh').value)   || 0,
        stored:    parseFloat(document.getElementById('dev-stored').value)     || 0,
        reserve:   parseFloat(document.getElementById('dev-reserve').value)    || 0,
        discharge: parseFloat(document.getElementById('dev-discharge').value)  || 0,
        state
      });
      State.pushEvent('ENERGY_STORAGE_UPDATED', node.name, `Armazenamento '${name}' adicionado`);
    }

    closeModal('modal-add-device');
    Pages.renderNodes();
    showToast('Dispositivo adicionado com sucesso!');
  },

  /* ── Toggle dispositivo ── */
  toggleDevice(nodeId, cat, devId) {
    const node = State.nodes.find(n => n.id === nodeId);
    const dev  = node.devices[cat].find(d => d.id === devId);
    dev.state  = dev.state === 'Activo' ? 'Inactivo' : 'Activo';
    State.pushEvent('ENERGY_CONSUMPTION_UPDATED', node.name, `${dev.name} ${dev.state === 'Activo' ? 'activado' : 'desactivado'}`);
    Pages.renderNodes();
    showToast(`${dev.name} ${dev.state === 'Activo' ? 'activado' : 'desactivado'}.`);
  },

  /* ── Remover dispositivo ── */
  removeDevice(nodeId, cat, devId) {
    const node = State.nodes.find(n => n.id === nodeId);
    const dev  = node.devices[cat].find(d => d.id === devId);
    node.devices[cat] = node.devices[cat].filter(d => d.id !== devId);
    State.pushEvent('ENERGY_CONSUMPTION_UPDATED', node.name, `Dispositivo '${dev.name}' removido`);
    Pages.renderNodes();
    showToast('Dispositivo removido.');
  },

  /* ══ HTML dos cards de nó ══ */
  cardHTML(node) {
    const { prod, cons, balance } = State.getNodeBalance(node);
    const isOnline = node.status === 'online';
    const storage  = node.devices.storage[0] || null;

    return `
    <div class="card">
      <div class="card-header">
        <div class="card-title">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="width:18px;height:18px">
            <path d="M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/>
            <polyline points="9 22 9 12 15 12 15 22"/>
          </svg>
          ${node.name}
        </div>
        <div style="display:flex;align-items:center;gap:8px;">
          <span class="badge ${isOnline ? 'badge-green' : 'badge-red'}"><span class="dot"></span>${isOnline ? 'Online' : 'Offline'}</span>
          <span class="badge badge-blue">${node.type}</span>
        </div>
      </div>
      <div class="card-body">

        <!-- Métricas -->
        <div style="display:grid;grid-template-columns:1fr 1fr 1fr;gap:10px;margin-bottom:14px;">
          <div style="text-align:center;padding:10px 6px;background:var(--green-light);border-radius:8px;">
            <div style="font-size:11px;color:var(--green-mid);font-weight:600;margin-bottom:3px;">Produção</div>
            <div style="font-size:17px;font-weight:700;color:var(--green-mid)">${prod.toFixed(1)} kW</div>
          </div>
          <div style="text-align:center;padding:10px 6px;background:var(--yellow-light);border-radius:8px;">
            <div style="font-size:11px;color:#92400e;font-weight:600;margin-bottom:3px;">Consumo</div>
            <div style="font-size:17px;font-weight:700;color:#92400e">${cons.toFixed(1)} kW</div>
          </div>
          <div style="text-align:center;padding:10px 6px;background:${balance >= 0 ? 'var(--green-light)' : 'var(--red-light)'};border-radius:8px;">
            <div style="font-size:11px;color:${balance >= 0 ? 'var(--green-mid)' : '#991b1b'};font-weight:600;margin-bottom:3px;">Balanço</div>
            <div style="font-size:17px;font-weight:700;color:${balance >= 0 ? 'var(--green-mid)' : '#991b1b'}">${balance >= 0 ? '+' : ''}${balance.toFixed(1)}</div>
          </div>
        </div>

        <!-- Armazenamento -->
        ${storage ? `
        <div style="margin-bottom:14px;">
          <div style="display:flex;justify-content:space-between;font-size:12px;color:var(--text-secondary);margin-bottom:5px;">
            <span>Armazenamento — ${storage.name}</span>
            <span>${storage.stored.toFixed(1)} / ${storage.capacity} kWh</span>
          </div>
          <div class="prog-bar">
            <div class="prog-fill" style="width:${Math.round(storage.stored / storage.capacity * 100)}%;background:var(--purple)"></div>
          </div>
        </div>` : ''}

        <!-- Dispositivos -->
        <div style="display:flex;flex-direction:column;gap:6px;margin-bottom:14px;">
          ${this.deviceRowsHTML(node)}
        </div>

        <!-- Acções -->
        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button class="btn btn-ghost btn-sm" onclick="Nodes.openAddDevice(${node.id})">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 5v14M5 12h14"/></svg>
            Dispositivo
          </button>
          <button class="btn ${isOnline ? 'btn-ghost' : 'btn-primary'} btn-sm" onclick="Nodes.toggleStatus(${node.id})">
            ${isOnline ? 'Desactivar' : 'Activar'}
          </button>
          <button class="btn btn-danger btn-sm" onclick="Nodes.remove(${node.id})">Remover</button>
        </div>
      </div>
    </div>`;
  },

  deviceRowsHTML(node) {
    const rows = [];
    node.devices.consumption.forEach(d => rows.push(this.deviceRowHTML(d, 'C', '#f59e0b', node.id, 'consumption')));
    node.devices.production.forEach(d  => rows.push(this.deviceRowHTML(d, 'P', '#22c55e', node.id, 'production')));
    node.devices.storage.forEach(d     => rows.push(this.deviceRowHTML(d, 'A', '#8b5cf6', node.id, 'storage')));
    return rows.join('');
  },

  deviceRowHTML(d, tag, color, nodeId, cat) {
    const isActive = d.state === 'Activo';
    const metric = cat === 'consumption' ? d.power + ' kW'
                 : cat === 'production'  ? d.actual + '/' + d.capacity + ' kW'
                 : d.stored + '/' + d.capacity + ' kWh';
    return `
    <div style="display:flex;align-items:center;gap:8px;padding:7px 10px;border-radius:6px;background:var(--bg);justify-content:space-between;">
      <div style="display:flex;align-items:center;gap:7px;">
        <span style="background:${color}22;color:${color};font-size:10px;font-weight:700;padding:2px 6px;border-radius:4px;">${tag}</span>
        <span style="font-size:13px;">${d.name}</span>
      </div>
      <div style="display:flex;align-items:center;gap:8px;">
        <span style="font-size:12px;color:var(--text-muted)">${metric}</span>
        <button onclick="Nodes.toggleDevice(${nodeId},'${cat}',${d.id})"
          style="background:none;border:none;cursor:pointer;font-size:11px;font-weight:600;color:${isActive ? 'var(--green-mid)' : 'var(--red)'}">
          ${isActive ? '● Activo' : '○ Inactivo'}
        </button>
        <button onclick="Nodes.removeDevice(${nodeId},'${cat}',${d.id})"
          style="background:none;border:none;cursor:pointer;color:var(--text-muted);font-size:15px;line-height:1;">×</button>
      </div>
    </div>`;
  }
};
