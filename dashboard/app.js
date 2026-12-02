/* ═══════════════════════════════════════
   DistEnergia — app.js
   Inicialização da aplicação
   ═══════════════════════════════════════ */

document.addEventListener('DOMContentLoaded', () => {
  initModalOverlays();
  startClock();
  startKafkaCounter();

  /* render inicial da página activa (Topologia) */
  Pages.renderTopoEvents();
  Pages.renderOvEvents();
});
