/**
 * Contrato documental de dominio. JavaScript no ofrece interfaces nativas;
 * los adaptadores concretos implementan estos métodos.
 */
export class ScheduleRepository {
  listAvailabilities(options) { throw new Error("Método no implementado: listAvailabilities"); }
  createAvailability(userId, payload) { throw new Error("Método no implementado: createAvailability"); }
  deleteAvailability(userId, id) { throw new Error("Método no implementado: deleteAvailability"); }
}
