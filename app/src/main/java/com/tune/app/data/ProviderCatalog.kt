package com.tune.app.data

object ProviderCatalog {
    fun defaults(): List<ProviderConfig> = listOf(
        ProviderConfig(
            id = "groq", name = "Groq",
            baseUrl = "https://api.groq.com/openai/v1",
            model = "llama-3.3-70b-versatile",
            freeLimit = "30 RPM, 1,000/day (free, no card)",
            keyUrl = "https://console.groq.com/keys",
            guideSteps = listOf("Sign up / login (sirf email, card nahi)", "API Keys par tap karo", "Create API Key dabao, key copy karo", "App me wapas aao, key paste karo, Test dabao"),
            note = "OpenAI-compatible. Fast free inference."
        ),
        ProviderConfig(
            id = "gemini", name = "Google Gemini",
            baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
            model = "gemini-2.0-flash",
            freeLimit = "Free tier on Flash models (no card)",
            keyUrl = "https://aistudio.google.com/apikey",
            guideSteps = listOf("Google account se sign in karo", "Create API key par tap karo", "Key copy karo", "Tune me paste karke Test dabao"),
            note = "Free-tier prompts may be used to improve Google products."
        ),
        ProviderConfig(
            id = "openrouter", name = "OpenRouter",
            baseUrl = "https://openrouter.ai/api/v1",
            model = "meta-llama/llama-3.3-70b-instruct:free",
            freeLimit = "20 RPM, 50/day (1000/day after $10 lifetime)",
            keyUrl = "https://openrouter.ai/keys",
            guideSteps = listOf("Sign up karo", "Keys page par jao", "Create key, copy karo", "Tune me paste karo, model ':free' choose karo")
        ),
        ProviderConfig(
            id = "nvidia", name = "NVIDIA NIM",
            baseUrl = "https://integrate.api.nvidia.com/v1",
            model = "meta/llama-3.1-70b-instruct",
            freeLimit = "Free models (phone verification)",
            keyUrl = "https://build.nvidia.com",
            guideSteps = listOf("NVIDIA account banao/login karo", "Model page par jao, Get API Key", "Key copy karke Tune me paste karo")
        ),
        ProviderConfig(
            id = "cloudflare", name = "Cloudflare Workers AI",
            baseUrl = "https://api.cloudflare.com/client/v4/accounts/{account_id}/ai/v1",
            model = "@cf/meta/llama-3.1-8b-instruct",
            freeLimit = "10,000 Neurons/day (no card)",
            keyUrl = "https://dash.cloudflare.com",
            guideSteps = listOf("Cloudflare account banao", "Workers AI section me jao", "API token banao aur account_id base URL me daalo", "Tune me paste karo")
        ),
        ProviderConfig(
            id = "mistral", name = "Mistral AI",
            baseUrl = "https://api.mistral.ai/v1",
            model = "mistral-small-latest",
            freeLimit = "Free tier (no card)",
            keyUrl = "https://console.mistral.ai/api-keys",
            guideSteps = listOf("Mistral console me sign up karo", "API Keys banao", "Copy karke Tune me paste karo")
        ),
        ProviderConfig(
            id = "cohere", name = "Cohere",
            baseUrl = "https://api.cohere.com/compatibility/v1",
            model = "command-r7b-12-2024",
            freeLimit = "Free trial key (no card)",
            keyUrl = "https://dashboard.cohere.com/api-keys",
            guideSteps = listOf("Cohere dashboard me login karo", "API Keys se key copy karo", "Tune me paste karo")
        ),
        ProviderConfig(
            id = "opencode", name = "OpenCode Zen",
            baseUrl = "https://opencode.ai/zen/v1",
            model = "gpt-5-nano",
            freeLimit = "Free models (registration)",
            keyUrl = "https://opencode.ai/auth",
            guideSteps = listOf("OpenCode account banao", "API key generate karo", "Tune me paste karo")
        ),
        ProviderConfig(
            id = "kilo", name = "Kilo Code",
            baseUrl = "https://api.kilo.ai/api/gateway/v1",
            model = "auto",
            freeLimit = "Free models (no card)",
            keyUrl = "https://app.kilo.ai",
            guideSteps = listOf("Kilo account banao", "API key copy karo", "Tune me paste karo")
        ),
        ProviderConfig(
            id = "modelscope", name = "ModelScope",
            baseUrl = "https://api-inference.modelscope.cn/v1",
            model = "deepseek-ai/DeepSeek-V3.2",
            freeLimit = "Free inference (registration)",
            keyUrl = "https://modelscope.cn",
            guideSteps = listOf("ModelScope account banao", "Access token banao", "Tune me paste karo")
        ),
        ProviderConfig(
            id = "llm7", name = "LLM7.io",
            baseUrl = "https://api.llm7.io/v1",
            model = "gpt-4o-mini",
            freeLimit = "Free models (no card)",
            keyUrl = "https://token.llm7.io",
            guideSteps = listOf("Token page kholo", "Token copy karo", "Tune me paste karo")
        ),
        ProviderConfig(
            id = "sambanova", name = "SambaNova Cloud",
            baseUrl = "https://api.sambanova.ai/v1",
            model = "Meta-Llama-3.3-70B-Instruct",
            freeLimit = "Free tier (20 RPM, 20/day per model)",
            keyUrl = "https://cloud.sambanova.ai/apis",
            guideSteps = listOf("SambaNova account banao", "API key banao", "Tune me paste karo")
        ),
        ProviderConfig(
            id = "zai", name = "Z AI (Zhipu AI)",
            baseUrl = "https://open.bigmodel.cn/api/paas/v4",
            model = "glm-4-flash",
            freeLimit = "Free models (no card)",
            keyUrl = "https://open.bigmodel.cn",
            guideSteps = listOf("Zhipu account banao", "API key banao", "Tune me paste karo")
        ),
        ProviderConfig(
            id = "chutes", name = "Chutes.ai",
            baseUrl = "https://llm.chutes.ai/v1",
            model = "deepseek-ai/DeepSeek-V3-0324",
            freeLimit = "Free models (no card)",
            keyUrl = "https://chutes.ai",
            guideSteps = listOf("Chutes account banao", "API key copy karo", "Tune me paste karo")
        ),
        ProviderConfig(
            id = "siliconflow", name = "SiliconFlow",
            baseUrl = "https://api.siliconflow.cn/v1",
            model = "deepseek-ai/DeepSeek-V3",
            freeLimit = "Free models (no card)",
            keyUrl = "https://cloud.siliconflow.cn",
            guideSteps = listOf("SiliconFlow account banao", "API key banao", "Tune me paste karo")
        ),
        ProviderConfig(
            id = "ollama_cloud", name = "Ollama Cloud",
            baseUrl = "https://ollama.com/v1",
            model = "llama3.2",
            freeLimit = "Free models (no card)",
            keyUrl = "https://ollama.com/settings/keys",
            guideSteps = listOf("Ollama account banao", "API key banao", "Tune me paste karo")
        ),
        ProviderConfig(
            id = "ovh", name = "OVHcloud AI Endpoints",
            baseUrl = "https://oai.endpoints.kepler.ai.cloud.ovh.net/v1",
            model = "Meta-Llama-3.1-70B-Instruct",
            freeLimit = "Free models (no card)",
            keyUrl = "https://www.ovhcloud.com/en/public-cloud/ai-endpoints/",
            guideSteps = listOf("OVHcloud account banao", "AI Endpoints token banao", "Tune me paste karo")
        ),
        ProviderConfig(
            id = "glhf", name = "Glhf.chat",
            baseUrl = "https://glhf.chat/api/openai/v1",
            model = "hf:meta-llama/Llama-3.3-70B-Instruct",
            freeLimit = "Free models (no card)",
            keyUrl = "https://glhf.chat/users/settings/api",
            guideSteps = listOf("Glhf account banao", "API key copy karo", "Tune me paste karo")
        ),
        ProviderConfig(
            id = "gonka", name = "Gonka Broker",
            baseUrl = "https://proxy.gonkabroker.com/v1",
            model = "gpt-4o-mini",
            freeLimit = "Free models (no card)",
            keyUrl = "https://app.gonkabroker.com",
            guideSteps = listOf("Gonka account banao", "API key banao", "Tune me paste karo")
        ),
        ProviderConfig(
            id = "aion", name = "Aion Labs",
            baseUrl = "https://api.aionlabs.ai/v1",
            model = "aion-1.0-mini",
            freeLimit = "Free models (no card)",
            keyUrl = "https://www.aionlabs.ai",
            guideSteps = listOf("Aion Labs account banao", "API key banao", "Tune me paste karo")
        ),
        ProviderConfig(
            id = "ollama_local", name = "Ollama (Local / No key)",
            baseUrl = "http://127.0.0.1:11434/v1",
            model = "llama3.2",
            freeLimit = "Fully local, no API key needed",
            keyUrl = "https://ollama.com/download",
            guideSteps = listOf("Apne device/PC par Ollama install karo", "Model download karo (ollama pull llama3.2)", "Base URL local rakho, key blank chhod do"),
            note = "Best local-first option. No cloud, no key."
        )
    )
}
