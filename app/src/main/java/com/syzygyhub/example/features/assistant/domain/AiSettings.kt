package com.syzygyhub.example.features.assistant.domain

import java.net.URI

/**
 * The services the assistant can use.
 *
 * @property id Names the provider in storage, so it must not change.
 */
enum class AssistantProvider(
    val id: String,
    val title: String,
    val hasAddress: Boolean = false,
) {
    DEMO("demo", "Demo"),
    OPENAI("openai", "OpenAI-style", hasAddress = true),
    CLAUDE("claude", "Claude"),
    CUSTOM("custom", "Custom", hasAddress = true),
}

data class ProviderValues(
    val address: String = "",
    val model: String = "",
)

private val DEFAULT_VALUES =
    mapOf(
        AssistantProvider.OPENAI to ProviderValues(address = "https://api.openai.com/v1"),
        AssistantProvider.CLAUDE to ProviderValues(model = "claude-opus-5-6"),
    )

/** The values of "AI Settings" that are not secret. Each provider keeps its own. */
data class AiSettings(
    val provider: AssistantProvider = AssistantProvider.DEMO,
    private val values: Map<AssistantProvider, ProviderValues> = DEFAULT_VALUES,
) {
    operator fun get(provider: AssistantProvider): ProviderValues = values[provider] ?: ProviderValues()

    fun with(
        provider: AssistantProvider,
        newValues: ProviderValues,
    ) = copy(values = values + (provider to newValues))
}

/** The provider in use, once Demo mode and a missing key are taken into account. */
data class AssistantChoice(
    val provider: AssistantProvider,
    val values: ProviderValues,
)

private val THIS_DEVICE = setOf("localhost", "127.0.0.1")

/** `https`, or `http` to this device only. */
fun isValidAddress(address: String): Boolean {
    val url = runCatching { URI(address) }.getOrNull()
    if (url?.host == null || url.userInfo != null) return false
    return when (url.scheme.lowercase()) {
        "https" -> true
        "http" -> url.host.lowercase() in THIS_DEVICE
        else -> false
    }
}
