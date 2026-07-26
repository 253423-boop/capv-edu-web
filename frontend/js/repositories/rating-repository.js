/**
 * Contrato documental de dominio. JavaScript no ofrece interfaces nativas;
 * los adaptadores concretos implementan estos métodos.
 */
export class RatingRepository {
  listRatings(options) { throw new Error("Método no implementado: listRatings"); }
  createRating(userId, payload) { throw new Error("Método no implementado: createRating"); }
}
