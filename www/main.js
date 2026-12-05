import { MODEL_GROUPS, DEFAULT_MODEL } from "./models.js";
import {
  getApiKey,
  setApiKey,
  getDefaultModel,
  setDefaultModel,
  loadChats,
  saveChats,
  getActiveChatId,
  setActiveChatId,
  uid,
} from "./storage.js";
import { chatCompletion } from "./openrouter.js";

const app = document.querySelector("#app");

let chats = loadChats();
let activeId = getActiveChatId();
let busy = false;

function ensureActive() {
  if (!chats.length) {
    const chat = newChat();
    chats = [chat];
    activeId = chat.id;
    persist();
  }
  if (!chats.find((c) => c.id === activeId)) {
    activeId = chats[0].id;
    setActiveChatId(activeId);
  }
}

function newChat() {
  return {
    id: uid(),
    title: "New chat",
    model: getDefaultModel() || DEFAULT_MODEL,
    messages: [],
    updatedAt: Date.now(),
  };
}

function persist() {
  saveChats(chats);
  setActiveChatId(activeId);
}

function activeChat() {
  return chats.find((c) => c.id === activeId);
}

function modelOptionsHtml(selected) {
  return MODEL_GROUPS.map((g) => {
    const opts = g.models
      .map(
        (m) =>
          `<option value="${m.id}" ${m.id === selected ? "selected" : ""}>${m.name}</option>`
      )
      .join("");
    return `<optgroup label="${g.label}">${opts}</optgroup>`;
  }).join("");
}

function render() {
  ensureActive();
  const chat = activeChat();
  const apiKey = getApiKey();

  app.innerHTML = `
    <div class="backdrop" id="backdrop"></div>
    <div class="app">
      <aside class="sidebar" id="sidebar">
        <div class="brand"><span class="dot"></span> Nexus Chat</div>
        <button class="btn primary full" id="newChat">+ New chat</button>
        <div class="chat-list">
          ${chats
            .slice()
            .sort((a, b) => b.updatedAt - a.updatedAt)
            .map(
              (c) =>
                `<button class="chat-item ${c.id === activeId ? "active" : ""}" data-id="${c.id}">${escapeHtml(c.title)}</button>`
            )
            .join("")}
        </div>
        <button class="btn ghost full" id="openSettings">Settings / API key</button>
      </aside>

      <main class="main">
        <div class="topbar">
          <button class="icon-btn menu-btn" id="menuBtn" aria-label="Menu">☰</button>
          <h1>${escapeHtml(chat.title)}</h1>
          <div class="top-actions">
            <select class="model-select" id="modelSelect">${modelOptionsHtml(chat.model)}</select>
            <button class="icon-btn" id="openSettings2" title="Settings">⚙</button>
          </div>
        </div>

        <div class="messages" id="messages">
          ${
            chat.messages.length === 0
              ? `<div class="empty"><h2>How can I help you today?</h2><p>ChatGPT-style app powered by OpenRouter. Claude models are prioritized, then GPT, then others. Chats save on this phone only.</p></div>`
              : chat.messages
                  .map(
                    (m) => `
              <div class="msg ${m.role}">
                <div class="avatar ${m.role === "user" ? "user" : "ai"}">${m.role === "user" ? "U" : "AI"}</div>
                <div>
                  <div class="bubble">${escapeHtml(m.content)}</div>
                  ${m.model ? `<div class="meta">${escapeHtml(m.model)}</div>` : ""}
                </div>
              </div>`
                  )
                  .join("")
          }
          <div id="liveError"></div>
        </div>

        <div class="composer-wrap">
          <div class="composer">
            <textarea id="input" rows="1" placeholder="${apiKey ? "Message Nexus Chat…" : "Add your OpenRouter API key in Settings first"}"></textarea>
            <button class="send" id="sendBtn" ${busy || !apiKey ? "disabled" : ""}>↑</button>
          </div>
        </div>
      </main>
    </div>

    <div class="overlay" id="settings">
      <div class="sheet">
        <h3>Settings</h3>
        <p class="hint">API key is stored only on this device (local storage). Never committed to GitHub.</p>
        <div class="field">
          <label>OpenRouter API key</label>
          <input id="apiKeyInput" type="password" placeholder="sk-or-v1-..." value="${escapeAttr(apiKey)}" />
        </div>
        <div class="field">
          <label>Default model</label>
          <select id="defaultModel">${modelOptionsHtml(getDefaultModel() || DEFAULT_MODEL)}</select>
        </div>
        <div class="row">
          <button class="btn ghost" id="clearHistory">Clear all chats</button>
          <button class="btn" id="closeSettings">Cancel</button>
          <button class="btn primary" id="saveSettings">Save</button>
        </div>
      </div>
    </div>
  `;

  bind();
  const box = document.getElementById("messages");
  box.scrollTop = box.scrollHeight;
}

function bind() {
  document.getElementById("newChat").onclick = () => {
    const c = newChat();
    chats.unshift(c);
    activeId = c.id;
    persist();
    render();
  };

  document.querySelectorAll(".chat-item").forEach((el) => {
    el.onclick = () => {
      activeId = el.dataset.id;
      persist();
      render();
    };
  });

  const openSettings = () => document.getElementById("settings").classList.add("open");
  const closeSettings = () => document.getElementById("settings").classList.remove("open");
  document.getElementById("openSettings").onclick = openSettings;
  document.getElementById("openSettings2").onclick = openSettings;
  document.getElementById("closeSettings").onclick = closeSettings;

  document.getElementById("saveSettings").onclick = () => {
    setApiKey(document.getElementById("apiKeyInput").value);
    const dm = document.getElementById("defaultModel").value;
    setDefaultModel(dm);
    const chat = activeChat();
    if (chat && !chat.messages.length) chat.model = dm;
    persist();
    closeSettings();
    render();
  };

  document.getElementById("clearHistory").onclick = () => {
    if (!confirm("Delete all local chats on this phone?")) return;
    chats = [newChat()];
    activeId = chats[0].id;
    persist();
    closeSettings();
    render();
  };

  document.getElementById("modelSelect").onchange = (e) => {
    const chat = activeChat();
    chat.model = e.target.value;
    setDefaultModel(chat.model);
    persist();
  };

  const menuBtn = document.getElementById("menuBtn");
  const sidebar = document.getElementById("sidebar");
  const backdrop = document.getElementById("backdrop");
  const closeMenu = () => {
    sidebar.classList.remove("open");
    backdrop.classList.remove("open");
  };
  menuBtn.onclick = () => {
    sidebar.classList.add("open");
    backdrop.classList.add("open");
  };
  backdrop.onclick = closeMenu;

  const input = document.getElementById("input");
  const sendBtn = document.getElementById("sendBtn");
  input.addEventListener("input", () => {
    input.style.height = "auto";
    input.style.height = Math.min(input.scrollHeight, 160) + "px";
  });
  input.addEventListener("keydown", (e) => {
    if (e.key === "Enter" && !e.shiftKey) {
      e.preventDefault();
      send();
    }
  });
  sendBtn.onclick = send;
}

async function send() {
  if (busy) return;
  const apiKey = getApiKey();
  if (!apiKey) {
    document.getElementById("settings").classList.add("open");
    return;
  }
  const input = document.getElementById("input");
  const text = input.value.trim();
  if (!text) return;

  const chat = activeChat();
  chat.messages.push({ role: "user", content: text, ts: Date.now() });
  if (chat.title === "New chat") chat.title = text.slice(0, 42);
  chat.updatedAt = Date.now();
  input.value = "";
  persist();
  busy = true;
  render();

  const thinking = { role: "assistant", content: "Thinking…", model: chat.model, ts: Date.now() };
  chat.messages.push(thinking);
  persist();
  render();

  try {
    const payload = chat.messages
      .filter((m) => m.content !== "Thinking…")
      .map((m) => ({ role: m.role, content: m.content }));
    const { text: answer } = await chatCompletion({
      apiKey,
      model: chat.model,
      messages: [
        {
          role: "system",
          content:
            "You are Nexus Chat, a helpful assistant similar to ChatGPT and Claude. Be clear and useful.",
        },
        ...payload,
      ],
    });
    thinking.content = answer;
    thinking.model = chat.model;
  } catch (err) {
    thinking.content = `Error: ${err.message}`;
    const errBox = document.getElementById("liveError");
    if (errBox) errBox.innerHTML = `<div class="error">${escapeHtml(err.message)}</div>`;
  }

  chat.updatedAt = Date.now();
  busy = false;
  persist();
  render();
}

function escapeHtml(s = "") {
  return String(s)
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;");
}
function escapeAttr(s = "") {
  return escapeHtml(s).replaceAll('"', "&quot;");
}

render();
