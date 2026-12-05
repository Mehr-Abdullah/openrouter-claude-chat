/** Priority: Claude first, then ChatGPT/OpenAI, then others */
export const MODEL_GROUPS = [
  {
    label: "Claude (priority)",
    models: [
      { id: "anthropic/claude-sonnet-4.5", name: "Claude Sonnet 4.5" },
      { id: "anthropic/claude-sonnet-5.5", name: "Claude Sonnet 5.5" },
      { id: "anthropic/claude-opus-4.5", name: "Claude Opus 4.5" },
      { id: "anthropic/claude-opus-5.5", name: "Claude Opus 5.5" },
      { id: "anthropic/claude-haiku-4.5", name: "Claude Haiku 4.5" },
      { id: "anthropic/claude-haiku-5.5", name: "Claude Haiku 5.5" },
    ],
  },
  {
    label: "ChatGPT / OpenAI",
    models: [
      { id: "openai/gpt-4o", name: "GPT-4o" },
      { id: "openai/gpt-4.1", name: "GPT-4.1" },
      { id: "openai/gpt-4o-mini", name: "GPT-4o mini" },
      { id: "openai/gpt-4.1-mini", name: "GPT-4.1 mini" },
    ],
  },
  {
    label: "Other strong models",
    models: [
      { id: "google/gemini-2.5-pro-preview", name: "Gemini 2.5 Pro" },
      { id: "deepseek/deepseek-chat-v3.1", name: "DeepSeek Chat V3.1" },
      { id: "deepseek/deepseek-r1-0528", name: "DeepSeek R1" },
      { id: "qwen/qwen3-coder-next", name: "Qwen3 Coder" },
      { id: "x-ai/grok-4.7", name: "Grok 4.7" },
      { id: "meta-llama/llama-4-maverick", name: "Llama 4 Maverick" },
      { id: "mistralai/mistral-large-4-0", name: "Mistral Large 4" },
    ],
  },
];

export const DEFAULT_MODEL = "anthropic/claude-sonnet-4.5";
