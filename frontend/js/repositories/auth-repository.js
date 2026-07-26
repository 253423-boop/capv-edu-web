/**
 * Contrato documental de dominio. JavaScript no ofrece interfaces nativas;
 * los adaptadores concretos implementan estos métodos.
 */
export class AuthRepository {
  login(payload) { throw new Error("Método no implementado: login"); }
  registerStudent(payload) { throw new Error("Método no implementado: registerStudent"); }
  recoverPassword(payload) { throw new Error("Método no implementado: recoverPassword"); }
}
