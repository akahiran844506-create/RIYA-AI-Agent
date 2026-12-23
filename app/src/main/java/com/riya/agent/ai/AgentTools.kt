package com.riya.agent.ai

import org.json.JSONArray
import org.json.JSONObject

object AgentTools {

    val SENSITIVE_TOOLS = setOf(
        "make_call",
        "send_sms",
        "send_whatsapp"
    )

    fun buildToolsJson(): JSONArray {
        return JSONArray().apply {
            put(
                fn(
                    name = "open_app",
                    description = "Opens an installed Android app by common name (e.g., YouTube, WhatsApp, Chrome, Settings, Camera, Spotify, Instagram, Maps) or package name.",
                    properties = JSONObject().apply {
                        put("app_name", strProp("Name of the app or Android package name"))
                    },
                    required = listOf("app_name")
                )
            )
            put(
                fn(
                    name = "read_screen",
                    description = "Reads the current phone screen UI elements, labels, buttons, and coordinates via Accessibility Service.",
                    properties = JSONObject(),
                    required = emptyList()
                )
            )
            put(
                fn(
                    name = "click_element",
                    description = "Clicks/taps a button or text element currently visible on the phone screen.",
                    properties = JSONObject().apply {
                        put("text", strProp("Visible text or description of the button/element to tap"))
                    },
                    required = listOf("text")
                )
            )
            put(
                fn(
                    name = "tap_coordinates",
                    description = "Taps at exact screen pixel coordinates (x, y) returned by read_screen.",
                    properties = JSONObject().apply {
                        put("x", numProp("X coordinate in pixels"))
                        put("y", numProp("Y coordinate in pixels"))
                    },
                    required = listOf("x", "y")
                )
            )
            put(
                fn(
                    name = "type_text",
                    description = "Types text into the currently focused or first editable text field on the screen.",
                    properties = JSONObject().apply {
                        put("text", strProp("Text to enter into the input field"))
                    },
                    required = listOf("text")
                )
            )
            put(
                fn(
                    name = "scroll_screen",
                    description = "Scrolls the current screen in a given direction.",
                    properties = JSONObject().apply {
                        put("direction", strProp("One of: up, down, left, right"))
                    },
                    required = listOf("direction")
                )
            )
            put(
                fn(
                    name = "global_action",
                    description = "Performs a global Android navigation action.",
                    properties = JSONObject().apply {
                        put("action", strProp("One of: back, home, recents, notifications, quick_settings"))
                    },
                    required = listOf("action")
                )
            )
            put(
                fn(
                    name = "open_url",
                    description = "Opens a website URL in the default browser.",
                    properties = JSONObject().apply {
                        put("url", strProp("Full URL starting with https:// or http://"))
                    },
                    required = listOf("url")
                )
            )
            put(
                fn(
                    name = "web_search",
                    description = "Opens Google search in the browser for a query.",
                    properties = JSONObject().apply {
                        put("query", strProp("Search query"))
                    },
                    required = listOf("query")
                )
            )
            put(
                fn(
                    name = "make_call",
                    description = "SENSITIVE: Calls a phone number. Requires user confirmation before dialing.",
                    properties = JSONObject().apply {
                        put("phone_number", strProp("Phone number to call"))
                        put("contact_name", strProp("Optional contact name for display"))
                    },
                    required = listOf("phone_number")
                )
            )
            put(
                fn(
                    name = "send_sms",
                    description = "SENSITIVE: Sends an SMS message. Requires user confirmation before sending.",
                    properties = JSONObject().apply {
                        put("phone_number", strProp("Recipient phone number"))
                        put("message", strProp("Message text"))
                    },
                    required = listOf("phone_number", "message")
                )
            )
            put(
                fn(
                    name = "send_whatsapp",
                    description = "SENSITIVE: Opens WhatsApp chat with a pre-filled message for a phone number (with country code, e.g. 919876543210). Requires user confirmation.",
                    properties = JSONObject().apply {
                        put("phone_number", strProp("Recipient phone number with country code"))
                        put("message", strProp("Message text"))
                    },
                    required = listOf("phone_number", "message")
                )
            )
            put(
                fn(
                    name = "set_alarm",
                    description = "Sets an alarm on the Android Clock app.",
                    properties = JSONObject().apply {
                        put("hour", numProp("Hour in 24-hour format (0-23)"))
                        put("minute", numProp("Minute (0-59)"))
                        put("label", strProp("Alarm label or reminder message"))
                    },
                    required = listOf("hour", "minute")
                )
            )
            put(
                fn(
                    name = "save_memory",
                    description = "Saves a note, reminder, or user preference into RIYA's local on-device Room Database memory.",
                    properties = JSONObject().apply {
                        put("title", strProp("Short title"))
                        put("content", strProp("Full note, reminder, or fact to remember"))
                        put("category", strProp("One of: note, reminder, preference"))
                        put("due_time", strProp("Optional due time text like 'Today 7 PM'"))
                    },
                    required = listOf("title", "content")
                )
            )
            put(
                fn(
                    name = "get_memories",
                    description = "Reads the user's saved local notes, reminders, and preferences from Room Database.",
                    properties = JSONObject(),
                    required = emptyList()
                )
            )
        }
    }

    private fun fn(
        name: String,
        description: String,
        properties: JSONObject,
        required: List<String>
    ): JSONObject {
        return JSONObject().apply {
            put("type", "function")
            put("name", name)
            put("description", description)
            put("parameters", JSONObject().apply {
                put("type", "object")
                put("properties", properties)
                put("required", JSONArray(required))
            })
        }
    }

    private fun strProp(desc: String) = JSONObject().apply {
        put("type", "string")
        put("description", desc)
    }

    private fun numProp(desc: String) = JSONObject().apply {
        put("type", "number")
        put("description", desc)
    }
}
