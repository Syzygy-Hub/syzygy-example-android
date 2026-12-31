package com.syzygyhub.example.showcase.ai

import com.syzygy.ai.contracts.embeddings.Embedding
import com.syzygy.ai.contracts.embeddings.EmbeddingProvider
import com.syzygy.ai.contracts.memory.ConversationTurn
import com.syzygy.ai.contracts.memory.MemoryEntry
import com.syzygy.ai.contracts.memory.MemoryManager
import com.syzygy.ai.contracts.memory.NamespacedMemoryManager
import com.syzygy.ai.contracts.rag.RAGChunk
import com.syzygy.ai.contracts.rag.RAGOptions
import com.syzygy.ai.contracts.rag.RAGProvider
import com.syzygy.ai.memory.InMemoryMemoryManager
import com.syzygy.ai.rag.InMemoryRAGProvider
import com.syzygyhub.example.showcase.entry
import com.syzygyhub.foundation.primitives.time.SyzygyTimestamp

internal fun memoryEntry() =
    entry(
        "Memory",
        "MemoryManager, NamespacedMemoryManager, MemoryEntry and ConversationTurn: notes, apart for each namespace.",
    ) {
        val memory: NamespacedMemoryManager = InMemoryMemoryManager()
        // The short form of the contract always uses the default namespace.
        val shared: MemoryManager = memory
        var count = 0

        fun note(text: String): MemoryEntry {
            val turn = ConversationTurn(ConversationTurn.Role.USER, text, SyzygyTimestamp((++count).toLong()))
            return MemoryEntry("note-$count", turn.content, timestamp = turn.timestamp, type = turn.role.name)
        }

        fun list(found: List<MemoryEntry>) = found.joinToString("; ") { it.content }.ifEmpty { "nothing" }

        suspend fun show() =
            "Shared: ${list(
                shared.retrieve("", limit = 3)
            )}\nWork: ${list(memory.retrieveFromNamespace("", "work", 3))}"

        action("Remember a note") {
            shared.add(note("Priya prefers the dark theme"))
            show()
        }
        action("Remember one for work") {
            memory.addToNamespace(note("The team meets on Monday"), "work")
            show()
        }
        action("Search for \"theme\"") { "Found: ${list(shared.retrieve("theme", limit = 3))}" }
        action("Forget work") {
            memory.clearNamespace("work")
            show()
        }
    }

/** A tiny stand-in for an embedding service: how often each vowel occurs. */
private object VowelEmbeddings : EmbeddingProvider {
    override suspend fun embed(text: String): Embedding {
        val values = "aeiou".map { vowel -> text.count { it == vowel }.toFloat() }
        return Embedding(values.toFloatArray(), dimensions = values.size)
    }
}

internal fun searchEntry() =
    entry(
        "Search",
        "RAGProvider, RAGOptions and RAGChunk over three built-in documents; EmbeddingProvider with a stand-in.",
    ) {
        val documents = InMemoryRAGProvider()
        documents.add("tea", "Green tea is brewed below boiling.")
        documents.add("coffee", "Coffee is brewed just below boiling.")
        documents.add("sky", "A syzygy is an alignment of three bodies.")
        val search: RAGProvider = documents

        fun describe(chunk: RAGChunk) = "${chunk.id} ${(chunk.score * 100).toInt()}%"

        suspend fun find(options: RAGOptions) =
            "\"brewed tea\": " + search.retrieve("brewed tea", options).joinToString(transform = ::describe)

        action("Search") { find(RAGOptions(maxResults = 3)) }
        action("Best matches only") { find(RAGOptions(scoreThreshold = 0.9)) }
        action("Make an embedding") {
            val embedding = VowelEmbeddings.embed("brewed tea")
            "${embedding.dimensions} numbers: ${embedding.values.joinToString { it.toInt().toString() }}"
        }
    }
