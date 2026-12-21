import { USE_MOCK_API } from "../config";
import { httpApi } from "./httpApi";
import { mockApi } from "./mockApi";

export const api = USE_MOCK_API ? mockApi : httpApi;
export { resetMockData } from "./mockApi";
