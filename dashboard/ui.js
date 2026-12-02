/* ═══════════════════════════════════════
   DistEnergia — ui.js
   Utilitários de interface (toast, modal, tempo)
   ═══════════════════════════════════════ */

/* ── Toast ── */
function showToast(msg) {
  const t = document.getElementById('toast');
  t.textContent = '✓ ' + msg;
  t.classList.add('show');
  setTimeout(() => t.classList.remove('show'), 2800);
}

/* ── Modals ── */
function openModal(id) {
  document.getElementById(id).classList.add('open');
}

function closeModal(id) {
  document.getElementById(id).classList.remove('open');
}

function initModalOverlays() {
  document.querySelectorAll('.modal-overlay').forEach(m => {
    m.addEventListener('click', e => {
      if (e.target === m) m.classList.remove('open');
    });
  });
}

/* ── Clock ── */
function updateTime() {
  const now = new Date();
  const str = now.toLocaleDateString('pt-PT') + ' ' + now.toLocaleTimeString('pt-PT');
  const el = document.getElementById('topbar-time-val');
  if (el) el.textContent = str;
  const ft = document.getElementById('footer-time');
  if (ft) ft.textContent = 'Última atualização ' + now.toLocaleTimeString('pt-PT');
}

function startClock() {
  updateTime();
  setInterval(updateTime, 1000);
}

/* ── Kafka counter simulation ── */
function startKafkaCounter() {
  setInterval(() => {
    State.kafkaCount += Math.floor(Math.random() * 3 + 1);
    const el = document.getElementById('topo-kafka-count');
    if (el) el.textContent = State.kafkaCount;
  }, 4000);
}

/* ── Badge helper ── */
function eventBadgeClass(type) {
  const map = {
    ENERGY_SURPLUS_DETECTED:     'badge-green',
    ENERGY_DEFICIT_DETECTED:     'badge-red',
    ENERGY_ALLOCATION_CONFIRMED: 'badge-blue',
    ENERGY_ALLOCATION_PROPOSED:  'badge-blue',
    ENERGY_PRODUCTION_UPDATED:   'badge-teal',
    ENERGY_CONSUMPTION_UPDATED:  'badge-yellow',
    ENERGY_STORAGE_UPDATED:      'badge-purple',
    ENERGY_NODE_UNAVAILABLE:     'badge-red',
    ENERGY_REQUEST_CREATED:      'badge-teal'
  };
  return map[type] || 'badge-blue';
}
