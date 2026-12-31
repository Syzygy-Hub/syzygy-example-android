package com.syzygyhub.example.showcase.ai

import com.syzygy.ai.agents.Agent
import com.syzygy.ai.contracts.AICancellationException
import com.syzygy.ai.contracts.AIError
import com.syzygy.ai.contracts.agents.AgentProtocol
import com.syzygy.ai.contracts.agents.AgentRequest
import com.syzygy.ai.contracts.agents.AgentResult
import com.syzygy.ai.contracts.agents.AgentStep
import com.syzygy.ai.contracts.agents.AgentStepStatus
import com.syzygy.ai.contracts.agents.AgentStopReason
import com.syzygy.ai.contracts.agents.AgentTool
import com.syzygy.ai.contracts.agents.ToolResult
import com.syzygy.ai.providers.FakeLLMProvider
import com.syzygyhub.example.showcase.entry
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

private val pretendTool =
    AgentTool(panelThemeTool, requiresApproval = true) { input ->
        ToolResult("The theme would be ${input["theme"]?.stringOrNull}.")
    }

private val request = AgentRequest("dark mode, please", tools = listOf(pretendTool), maxSteps = 3)

private fun describe(step: AgentStep): String {
    val outcome = if (step.status == AgentStepStatus.OK) "ran" else step.status.name.lowercase()
    return "Tool ${step.toolCall.name}: $outcome. ${step.result.output}"
}

private fun describe(result: AgentResult): String {
    val ending = if (result.stopReason == AgentStopReason.COMPLETED) "completed" else "${result.stopReason}"
    return (result.steps.map(::describe) + "Answer: ${result.finalAnswer}" + "Run: $ending").joinToString("\n")
}

internal fun agentEntry() =
    entry(
        "Agent",
        "Agent, AgentProtocol, AgentRequest, AgentTool and AgentResult: asks the model, runs the tools it wants if " +
            "you approve, and asks again until there is an answer.",
    ) {
        suspend fun run(approves: Boolean): String {
            val agent: AgentProtocol = Agent(FakeLLMProvider(delayMs = 0), model = "demo") { approves }
            return try {
                describe(agent.run(request))
            } catch (e: AIError) {
                "Failed: ${e.code}"
            }
        }

        action("Run and approve the tool") { run(approves = true) }
        action("Run and refuse the tool") { run(approves = false) }
        action("Cancel a run") {
            val outcome = CompletableDeferred<String>()
            coroutineScope {
                val job =
                    launch {
                        try {
                            Agent(FakeLLMProvider(delayMs = 60_000), model = "demo").run(request)
                        } catch (e: AICancellationException) {
                            outcome.complete("Stopped with code: ${e.code}")
                            throw e
                        }
                    }
                yield()
                job.cancel()
            }
            outcome.await()
        }
    }
