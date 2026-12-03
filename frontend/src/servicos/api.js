import { criarApiRest } from './apiRest.js';
import { api as apiSimulada } from './apiSimulada.js';

export const modoSimulado = import.meta.env.VITE_VEX_MODO === 'simulado';
export const api = modoSimulado ? apiSimulada : criarApiRest();
