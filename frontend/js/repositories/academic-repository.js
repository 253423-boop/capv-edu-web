/**
 * Contrato documental de dominio. JavaScript no ofrece interfaces nativas;
 * los adaptadores concretos implementan estos métodos.
 */
export class AcademicRepository {
  listLevels() { throw new Error("Método no implementado: listLevels"); }
  createLevel(payload) { throw new Error("Método no implementado: createLevel"); }
  deleteLevel(id) { throw new Error("Método no implementado: deleteLevel"); }
  listSubjects() { throw new Error("Método no implementado: listSubjects"); }
  createSubject(payload) { throw new Error("Método no implementado: createSubject"); }
  deleteSubject(id) { throw new Error("Método no implementado: deleteSubject"); }
}
