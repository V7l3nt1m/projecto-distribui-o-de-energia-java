/* ═══════════════════════════════════════
   DistEnergia — data.js
   Estado global da aplicação
   ═══════════════════════════════════════ */

const State = {
  nodes: [
    {
      id: 1,
      name: 'Consumer Node 01',
      type: 'Residência',
      status: 'online',
      devices: {
        consumption: [
          { id: 1, name: 'Frigorífico', power: 0.2, priority: 5, profile: 'Contínuo', state: 'Activo' },
          { id: 2, name: 'Televisor',   power: 0.1, priority: 3, profile: 'Diurno',   state: 'Activo' }
        ],
        production: [
          { id: 1, name: 'Painel Solar', capacity: 2, actual: 1.8, state: 'Activo' }
        ],
        storage: [
          { id: 1, name: 'Bateria', capacity: 5, stored: 3.2, reserve: 0.5, discharge: 2, state: 'Activo' }
        ]
      }
    },
    {
      id: 2,
      name: 'Consumer Node 02',
      type: 'Escola',
      status: 'online',
      devices: {
        consumption: [
          { id: 1, name: 'Iluminação',      power: 1.5, priority: 4, profile: 'Diurno', state: 'Activo' },
          { id: 2, name: 'Ar Condicionado', power: 2.0, priority: 2, profile: 'Diurno', state: 'Activo' },
          { id: 3, name: 'Computadores',    power: 0.8, priority: 3, profile: 'Diurno', state: 'Activo' }
        ],
        production: [
          { id: 1, name: 'Painéis Solares', capacity: 5, actual: 4.2, state: 'Activo' }
        ],
        storage: []
      }
    }
  ],

  events: [
    { time: '12:45:28', type: 'ENERGY_SURPLUS_DETECTED',     from: 'Consumer Node 01', desc: 'Excedente de energia na Central',      color: 'var(--green)'  },
    { time: '12:45:20', type: 'ENERGY_ALLOCATION_CONFIRMED', from: 'Coordinator',       desc: 'Energia alocada para os Nós',          color: 'var(--blue)'   },
    { time: '12:44:50', type: 'ENERGY_PRODUCTION_UPDATED',   from: 'Consumer Node 02', desc: 'Nova unidade consumidora conectada',    color: 'var(--green)'  },
    { time: '12:44:10', type: 'ENERGY_DEFICIT_DETECTED',     from: 'Consumer Node 02', desc: 'Défice detectado no nó 02',             color: 'var(--red)'    },
    { time: '12:43:40', type: 'ENERGY_STORAGE_UPDATED',      from: 'Consumer Node 01', desc: 'Bateria actualizada: 3.2 kWh',          color: 'var(--purple)' }
  ],

  central: {
    productionCapacity: 50,
    productionActual: 12,
    storageCapacity: 100,
    stored: 85,
    reserve: 10,
    supplyLimit: 40,
    status: 'online'
  },

  targetNodeId: null,

  kafkaCount: 128,

  /* Helpers */
  getNodeBalance(node) {
    const prod = node.devices.production.reduce((s, d) => s + (d.state === 'Activo' ? d.actual : 0), 0);
    const cons = node.devices.consumption.reduce((s, d) => s + (d.state === 'Activo' ? d.power  : 0), 0);
    return { prod, cons, balance: prod - cons };
  },

  nextId(arr) {
    return arr.length ? Math.max(...arr.map(d => d.id)) + 1 : 1;
  },

  pushEvent(type, from, desc) {
    const colorMap = {
      ENERGY_SURPLUS_DETECTED:     'var(--green)',
      ENERGY_DEFICIT_DETECTED:     'var(--red)',
      ENERGY_ALLOCATION_CONFIRMED: 'var(--blue)',
      ENERGY_ALLOCATION_PROPOSED:  'var(--blue)',
      ENERGY_PRODUCTION_UPDATED:   'var(--green)',
      ENERGY_CONSUMPTION_UPDATED:  'var(--yellow)',
      ENERGY_STORAGE_UPDATED:      'var(--purple)',
      ENERGY_NODE_UNAVAILABLE:     'var(--red)',
      ENERGY_REQUEST_CREATED:      'var(--teal)'
    };
    const now  = new Date();
    const time = now.toLocaleTimeString('pt-PT', { hour: '2-digit', minute: '2-digit', second: '2-digit' });
    this.events.unshift({ time, type, from, desc, color: colorMap[type] || 'var(--blue)' });
    if (this.events.length > 50) this.events.pop();
  }
};
