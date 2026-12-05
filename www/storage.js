const KEYS = {
  apiKey: "nexus_openrouter_api_key",
  model: "nexus_default_model",
  chats: "nexus_chats_v1",
  active: "nexus_active_chat",
};

export function getApiKey() {
  return localStorage.getItem(KEYS.apiKey) || "";
}

export function setApiKey(value) {
  localStorage.setItem(KEYS.apiKey, value.trim());
}

export function getDefaultModel() {
  return localStorage.getItem(KEYS.model) || "";
}

export function setDefaultModel(model) {
  localStorage.setItem(KEYS.model, model);
}

export function loadChats() {
  try {
    return JSON.parse(localStorage.getItem(KEYS.chats) || "[]");
  } catch {
    return [];
  }
}

export function saveChats(chats) {
  localStorage.setItem(KEYS.chats, JSON.stringify(chats));
}

export function getActiveChatId() {
  return localStorage.getItem(KEYS.active) || "";
}

export function setActiveChatId(id) {
  localStorage.setItem(KEYS.active, id);
}

export function uid() {
  return `${Date.now()}_${Math.random().toString(36).slice(2, 9)}`;
}
