package com.tune.app.data

object ProviderCatalog {
    // Locked by OK.txt: exactly these 5, in this failover order. No others.
    fun defaults(): List<ProviderConfig> = listOf(
        ProviderConfig(
            id = "gemini",
            name = "Google Gemini",
            baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
            model = "gemini-2.0-flash",
            freeLimit = "Free tier vision (no card for many regions)",
            keyUrl = "https://aistudio.google.com/apikey",
            guideSteps = listOf(
                "Tap Get Free Key and sign in with your Google account.",
                "Tap Create API key, then copy the key.",
                "Come back to Tune and paste it here, then tap Test Connection."
            ),
            note = "Vision: Yes. Uses a free Gemini vision model."
        ),
        ProviderConfig(
            id = "openrouter",
            name = "OpenRouter",
            baseUrl = "https://openrouter.ai/api/v1",
            model = "google/gemini-2.0-flash-exp:free",
            freeLimit = "Free :free vision models (limits apply)",
            keyUrl = "https://openrouter.ai/settings/keys",
            guideSteps = listOf(
                "Tap Get Free Key and sign in to OpenRouter.",
                "Create a key and copy it.",
                "Paste it in Tune and tap Test Connection. Tune uses a :free vision model."
            ),
            note = "Vision: Yes. App must use a :free vision model."
        ),
        ProviderConfig(
            id = "mistral",
            name = "Mistral AI",
            baseUrl = "https://api.mistral.ai/v1",
            model = "pixtral-12b-2409",
            freeLimit = "Free tier (phone verification, no card)",
            keyUrl = "https://console.mistral.ai/api-keys",
            guideSteps = listOf(
                "Tap Get Free Key and sign up / sign in to Mistral console.",
                "Create an API key and copy it.",
                "Paste it in Tune and tap Test Connection."
            ),
            note = "Vision: Yes (Pixtral). Free tier needs phone verification, no card."
        ),
        ProviderConfig(
            id = "nvidia",
            name = "NVIDIA NIM",
            baseUrl = "https://integrate.api.nvidia.com/v1",
            model = "meta/llama-3.2-11b-vision-instruct",
            freeLimit = "Free vision endpoints (limits apply)",
            keyUrl = "https://build.nvidia.com",
            guideSteps = listOf(
                "Tap Get Free Key and sign in to NVIDIA Build.",
                "Open Settings > API Keys and create/copy a key.",
                "Paste it in Tune and tap Test Connection."
            ),
            note = "Vision: Yes. Uses a free Llama/Nemotron vision endpoint."
        ),
        ProviderConfig(
            id = "cloudflare",
            name = "Cloudflare Workers AI",
            baseUrl = "https://api.cloudflare.com/client/v4/accounts/{account_id}/ai/v1",
            model = "@cf/llava-hf/llava-1.5-7b-hf",
            freeLimit = "10,000 Neurons/day (no card)",
            keyUrl = "https://dash.cloudflare.com/profile/api-tokens",
            guideSteps = listOf(
                "Tap Get Free Key and sign in to Cloudflare.",
                "Create an API token and copy your Account ID too.",
                "Paste the API token in Tune. Put your Account ID in the Base URL (replace {account_id}), then Test Connection."
            ),
            note = "Vision: Yes. Needs API token + Account ID."
        )
    )
}
