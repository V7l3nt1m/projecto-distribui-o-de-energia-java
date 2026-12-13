import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { map } from 'rxjs';
import { CFG } from './config';
import {
  AlocacaoHistorico, Balanco, Central, NoEstado, ResultadoGlobal,NodeInfo, TipoDispositivo, TodosDispositivos,
} from './models';

const CAMINHO: Record<TipoDispositivo, string> = {
  consumo: '/api/consumodevice',
  producao: '/api/producaodevice',
  storage: '/api/storagedevice'
};

@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);
  private co = `${CFG.coordinatorUrl}/api/coordinator`;
  private ce = `${CFG.centralUrl}/api/central`;

  // ── Coordinator ──
  nos() {
    return this.http.get<Record<string, NoEstado>>(this.co).pipe(
      map(m => Object.values(m).sort((a, b) => a.nodeId.localeCompare(b.nodeId))),
    );
  }
  alocacao() { return this.http.get<ResultadoGlobal>(`${this.co}/alocacao`); }
  recalcular() { return this.http.post<{ estado: string }>(`${this.co}/alocacao/recalcular`, {}); }
  historico() { return this.http.get<AlocacaoHistorico[]>(`${this.co}/historico`); }
  
  // ── Central ──
  central() { return this.http.get<Central>(this.ce); }
  centralEnergia() { return this.http.get<{ energiaDisponivel: number }>(`${this.ce}/energia`); }
  centralStatus() { return this.http.get(`${this.ce}/status`, { responseType: 'text' }); }
  criarCentral(body: unknown) { return this.http.post<Central>(this.ce, body); }
  actualizarCentral(id: string, body: unknown) { return this.http.put<Central>(`${this.ce}/${id}`, body); }

  // ── Consumer node (base = http://localhost:<porta>) ──
  noStatus(base: string) { return this.http.get(`${base}/api/consumernode/status`, { responseType: 'text' }); }
  noBalanco(base: string) { return this.http.get<Balanco>(`${base}/api/consumernode/balanco`); }
  noTodos(base: string) { return this.http.get<TodosDispositivos>(`${base}/api/consumernode/getAll`); }
  nodeInfo(base: string) {return this.http.get<NodeInfo>(`${base}/api/consumernode/info`);}
  criar(base: string, tipo: TipoDispositivo, body: unknown) {
    return this.http.post<unknown>(`${base}${CAMINHO[tipo]}/create`, body);
  }
  actualizar(base: string, tipo: TipoDispositivo, id: string, body: unknown) {
    return this.http.put<unknown>(`${base}${CAMINHO[tipo]}/${id}`, body);
  }
  remover(base: string, tipo: TipoDispositivo, id: string) {
    return this.http.delete<void>(`${base}${CAMINHO[tipo]}/${id}`);
  }
  alterarEstado(base: string, tipo: TipoDispositivo, id: string, estado: string) {
    return this.http.patch<unknown>(`${base}${CAMINHO[tipo]}/estado/${id}`, { estado });
  }

}