/* ═══════════════════════════════════════
   DistEnergia — nav.js
   Navegação entre páginas
   ═══════════════════════════════════════ */

const NAV_IDS = [
  'visao-geral',
  'topologia',
  'consumer-nodes',
  'central',
  'eventos',
  'configuracoes'
];

function goTo(id) {
  /* páginas */
  document.querySelectorAll('.page').forEach(p => p.classList.remove('active'));
  const page = document.getElementById('page-' + id);
  if (page) page.classList.add('active');

  /* sidebar */
  document.querySelectorAll('.nav-item').forEach((n, i) => {
    n.classList.toggle('active', NAV_IDS[i] === id);
  });

  /* render específico de cada página */
  if (id === 'visao-geral')     Pages.renderOverview();
  if (id === 'topologia')       Pages.renderTopoEvents();
  if (id === 'consumer-nodes')  Pages.renderNodes();
  if (id === 'eventos')         Pages.renderEventsTable();
}
