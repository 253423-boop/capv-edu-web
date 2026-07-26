import { ApiRepository } from "./api-repository.js?v=20260721.4";
import { DemoRepository } from "./demo-repository.js";
import { assertRepository } from "./contracts.js";
import { IS_DEMO_MODE } from "../config.js";

const repository = IS_DEMO_MODE ? new DemoRepository() : new ApiRepository();

export function getRepository() {
  return assertRepository(repository);
}
