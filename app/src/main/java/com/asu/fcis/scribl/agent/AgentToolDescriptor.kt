package com.asu.fcis.scribl.agent

import org.json.JSONObject

data class AgentToolDescriptor(
    val name: String,
    val description: String,
    val parameters: Map<String, Any>,
    val execute: suspend (JSONObject) -> Any
) {
    fun asDeclaration(): Map<String, Any> = mapOf(
        "type" to "function",
        "name" to name,
        "description" to description,
        "parameters" to parameters
    )
}