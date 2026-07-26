/**
 * Contrato documental de dominio. JavaScript no ofrece interfaces nativas;
 * los adaptadores concretos implementan estos métodos.
 */
export class UserRepository {
  listStudents() { throw new Error("Método no implementado: listStudents"); }
  listTeachers() { throw new Error("Método no implementado: listTeachers"); }
  createTeacher(payload) { throw new Error("Método no implementado: createTeacher"); }
  updateTeacher(id, payload) { throw new Error("Método no implementado: updateTeacher"); }
  updateStudent(id, payload) { throw new Error("Método no implementado: updateStudent"); }
  setUserStatus(id, status) { throw new Error("Método no implementado: setUserStatus"); }
  deleteUser(id) { throw new Error("Método no implementado: deleteUser"); }
}
