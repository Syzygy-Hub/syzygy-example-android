package com.syzygyhub.example.features.assistant.domain

import com.syzygy.ai.contracts.llm.ToolCall
import com.syzygy.ai.contracts.llm.ToolCallResult
import com.syzygy.ai.contracts.llm.ToolDefinition
import com.syzygy.ai.types.JSONValue
import com.syzygyhub.example.theme.Appearance

/** The assistant's one tool: it changes the app's appearance through [select]. */
class SetThemeTool(private val select: (Appearance) -> Unit) {
    /** Runs [call]. An unknown tool or a bad argument changes nothing and says so to the model. */
    fun run(call: ToolCall): ToolCallResult {
        if (call.name != DEFINITION.name) return failed(call, "There is no such tool.")
        val theme = call.arguments["theme"]?.stringOrNull
        val appearance =
            Appearance.entries.find { it.name.lowercase() == theme }
                ?: return failed(call, "theme must be dark, light or system.")
        select(appearance)
        return ToolCallResult(call.id, "The theme is now $theme.")
    }

    private fun failed(
        call: ToolCall,
        reason: String,
    ) = ToolCallResult(call.id, reason, isError = true)

    companion object {
        private const val SCHEMA =
            """{"type":"object","properties":{"theme":{"type":"string","enum":["dark","light","system"]}},""" +
                """"required":["theme"],"additionalProperties":false}"""

        val DEFINITION =
            ToolDefinition(
                name = "set_theme",
                description = "Changes the appearance of this app.",
                inputSchema = checkNotNull(JSONValue.parse(SCHEMA).objectOrNull),
            )
    }
}
