package com.edgemind.models

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Resolves an Ollama model name ("qwen3:0.6b", "library/gemma3:1b", "user/model:tag") to the
 * direct URL of its GGUF weights blob in the Ollama registry, so it can be downloaded on-device.
 */
class OllamaRegistry(
    private val client: OkHttpClient,
    private val registry: String = "https://registry.ollama.ai",
) {
    data class Blob(val url: String, val sizeBytes: Long)

    suspend fun resolve(name: String): Blob = withContext(Dispatchers.IO) {
        val (repo, tag) = parse(name)
        val req = Request.Builder()
            .url("$registry/v2/$repo/manifests/$tag")
            .header("Accept", "application/vnd.docker.distribution.manifest.v2+json")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Ollama model '$name' not found (HTTP ${resp.code})")
            val layers = Json.parseToJsonElement(resp.body!!.string()).jsonObject["layers"]!!.jsonArray
            val model = layers.map { it.jsonObject }.firstOrNull {
                it["mediaType"]?.jsonPrimitive?.content == "application/vnd.ollama.image.model"
            } ?: error("No model layer in manifest for '$name'")
            Blob(
                url = "$registry/v2/$repo/blobs/${model["digest"]!!.jsonPrimitive.content}",
                sizeBytes = model["size"]?.jsonPrimitive?.long ?: -1,
            )
        }
    }

    companion object {
        /** "qwen3" -> (library/qwen3, latest); "me/x:1b" -> (me/x, 1b). */
        fun parse(name: String): Pair<String, String> {
            val n = name.trim().removePrefix("ollama:")
            require(n.isNotEmpty()) { "Empty model name" }
            val colon = n.lastIndexOf(':')
            val (repo, tag) = if (colon > 0) n.substring(0, colon) to n.substring(colon + 1) else n to "latest"
            return (if ('/' in repo) repo else "library/$repo") to tag
        }

        fun fileNameFor(name: String): String {
            val (repo, tag) = parse(name)
            return "ollama-" + "${repo.removePrefix("library/")}-$tag".replace(Regex("[^A-Za-z0-9._-]"), "_") + ".gguf"
        }
    }
}
