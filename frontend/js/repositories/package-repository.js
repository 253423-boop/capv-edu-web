/**
 * Contrato documental de dominio. JavaScript no ofrece interfaces nativas;
 * los adaptadores concretos implementan estos métodos.
 */
export class PackageRepository {
  listPackages(options) { throw new Error("Método no implementado: listPackages"); }
  createPackage(payload) { throw new Error("Método no implementado: createPackage"); }
  updatePackage(id, payload) { throw new Error("Método no implementado: updatePackage"); }
  setPackageActive(id, active) { throw new Error("Método no implementado: setPackageActive"); }
  selectPackage(userId, packageId) { throw new Error("Método no implementado: selectPackage"); }
}
