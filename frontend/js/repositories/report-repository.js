/**
 * Contrato documental de dominio. JavaScript no ofrece interfaces nativas;
 * los adaptadores concretos implementan estos métodos.
 */
export class ReportRepository {
  getDashboard(role, userId) { throw new Error("Método no implementado: getDashboard"); }
  getReports() { throw new Error("Método no implementado: getReports"); }
}
