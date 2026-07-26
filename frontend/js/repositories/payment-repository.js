/**
 * Contrato documental de dominio. JavaScript no ofrece interfaces nativas;
 * los adaptadores concretos implementan estos métodos.
 */
export class PaymentRepository {
  getCurrentPurchase(userId) { throw new Error("Método no implementado: getCurrentPurchase"); }
  uploadProof(userId, metadata) { throw new Error("Método no implementado: uploadProof"); }
  listProofs() { throw new Error("Método no implementado: listProofs"); }
  reviewProof(id, decision, reason) { throw new Error("Método no implementado: reviewProof"); }
}
