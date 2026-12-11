/** Endereços fixos dos dois serviços. Os consumer nodes NÃO estão aqui: descobrem-se pelo coordinator. */
export const CFG = {
  coordinatorUrl: 'http://localhost:8080',
  centralUrl: 'http://localhost:8081',
  pollMs: 2000,
};

/** O coordinator só devolve a PORTA de cada nó; o host é o mesmo da página (localhost). */
export function urlDoNo(porta: number): string {
  return `${location.protocol}//${location.hostname}:${porta}`;
}