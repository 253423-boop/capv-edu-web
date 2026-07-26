/**
 * Contrato común consumido por los controladores.
 * Cada adaptador debe exponer los mismos métodos y devolver Promises.
 */
export const RepositoryMethods = Object.freeze([
  "login", "registerStudent", "recoverPassword",
  "getDashboard", "listTeachers", "createTeacher", "updateTeacher", "listStudents", "updateStudent", "setUserStatus", "deleteUser",
  "listLevels", "createLevel", "deleteLevel", "listSubjects", "createSubject", "deleteSubject",
  "listPackages", "createPackage", "updatePackage", "setPackageActive",
  "listProofs", "reviewProof", "getCurrentPurchase", "selectPackage", "uploadProof",
  "listAvailabilities", "createAvailability", "deleteAvailability",
  "listClasses", "createClass", "updateClassStatus",
  "getTransferData", "getCurrentClass", "startClass", "finishClass",
  "listRatings", "createRating", "listHistory", "getReports"
]);

export function assertRepository(repository) {
  const missing = RepositoryMethods.filter(name => typeof repository[name] !== "function");
  if (missing.length) throw new Error(`Repositorio incompleto: ${missing.join(", ")}`);
  return repository;
}
