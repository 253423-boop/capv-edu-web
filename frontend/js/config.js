const runtimeConfig = globalThis.window?.CAPV_EDU_CONFIG ?? {};
const isVercelDeployment = globalThis.location?.hostname?.endsWith(".vercel.app");
const isEc2Deployment = globalThis.location?.hostname === "34.192.66.135";

export const IS_DEMO_MODE = runtimeConfig.DEMO_MODE ?? isVercelDeployment;
export const API_BASE_URL = runtimeConfig.API_BASE_URL ?? ((isVercelDeployment || isEc2Deployment) ? "/api/v1" : "http://34.192.66.135:8080/api/v1");
export const REQUEST_TIMEOUT_MS = runtimeConfig.REQUEST_TIMEOUT_MS ?? 10000;
export const APP_NAME = "CAPV EDU Web";
export const STORAGE_PREFIX = "capv_edu";
export const MAX_PROOF_SIZE = 5 * 1024 * 1024;
export const ALLOWED_PROOF_TYPES = ["image/jpeg", "image/png"];
