package com.riya.agent.ai

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.AlarmClock
import com.riya.agent.data.AppDatabase
import com.riya.agent.data.MemoryEntity
import com.riya.agent.services.RiyaAccessibilityService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

data class ToolExecutionResult(
    val ok: Boolean,
    val message: String,
    val data: JSONObject = JSONObject()
)

class AgentToolExecutor(
    private val context: Context,
    private val db: AppDatabase
) {

    fun describeSensitiveAction(name: String, args: JSONObject): String {
        return when (name) {
            "make_call" -> {
                val number = args.optString("phone_number")
                val contact = args.optString("contact_name")
                if (contact.isNotBlank()) "Call lagana hai: $contact ($number)?" else "Call lagana hai: $number?"
            }
            "send_sms" -> {
                val number = args.optString("phone_number")
                val msg = args.optString("message")
                "SMS bhejna hai $number ko?\n\"$msg\""
            }
            "send_whatsapp" -> {
                val number = args.optString("phone_number")
                val msg = args.optString("message")
                "WhatsApp message bhejna hai $number ko?\n\"$msg\""
            }
            else -> "Kya main ye action execute karun: $name?"
        }
    }

    suspend fun execute(name: String, args: JSONObject): ToolExecutionResult = withContext(Dispatchers.Main) {
        try {
            when (name) {
                "open_app" -> openApp(args.optString("app_name"))
                "read_screen" -> readScreen()
                "click_element" -> clickElement(args.optString("text"))
                "tap_coordinates" -> tapCoords(
                    args.optDouble("x", 0.0).toFloat(),
                    args.optDouble("y", 0.0).toFloat()
                )
                "type_text" -> typeText(args.optString("text"))
                "scroll_screen" -> scrollScreen(args.optString("direction", "down"))
                "global_action" -> globalAction(args.optString("action"))
                "open_url" -> openUrl(args.optString("url"))
                "web_search" -> webSearch(args.optString("query"))
                "make_call" -> makeCall(args.optString("phone_number"))
                "send_sms" -> sendSms(args.optString("phone_number"), args.optString("message"))
                "send_whatsapp" -> sendWhatsApp(args.optString("phone_number"), args.optString("message"))
                "set_alarm" -> setAlarm(
                    args.optInt("hour", 7),
                    args.optInt("minute", 0),
                    args.optString("label", "RIYA Reminder")
                )
                "save_memory" -> saveMemory(args)
                "get_memories" -> getMemories()
                else -> ToolExecutionResult(false, "Unknown tool: $name")
            }
        } catch (e: Exception) {
            ToolExecutionResult(false, "Error executing $name: ${e.message}")
        }
    }

    private fun openApp(appName: String): ToolExecutionResult {
        if (appName.isBlank()) return ToolExecutionResult(false, "App name empty hai.")
        val pm = context.packageManager

        // Try direct package name first
        pm.getLaunchIntentForPackage(appName)?.let { intent ->
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return ToolExecutionResult(true, "$appName open kar diya.")
        }

        // Common app name matching across launcher activities
        val mainIntent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val apps = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
        val query = appName.trim().lowercase()
        val match = apps.firstOrNull {
            val label = it.loadLabel(pm).toString().lowercase()
            label == query || label.contains(query) || it.activityInfo.packageName.lowercase().contains(query)
        }

        return if (match != null) {
            val launch = pm.getLaunchIntentForPackage(match.activityInfo.packageName)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                val label = match.loadLabel(pm).toString()
                ToolExecutionResult(true, "$label open kar diya.")
            } else {
                ToolExecutionResult(false, "$appName launch nahi ho paya.")
            }
        } else {
            ToolExecutionResult(false, "$appName phone mein nahi mila.")
        }
    }

    private fun readScreen(): ToolExecutionResult {
        val svc = RiyaAccessibilityService.instance
            ?: return ToolExecutionResult(false, "Accessibility Service OFF hai. Permissions tab se on karein.")
        val tree = svc.readScreenTree()
        return ToolExecutionResult(
            ok = true,
            message = "Screen context padh liya.",
            data = JSONObject().put("screen", tree)
        )
    }

    private fun clickElement(text: String): ToolExecutionResult {
        val svc = RiyaAccessibilityService.instance
            ?: return ToolExecutionResult(false, "Accessibility Service OFF hai.")
        val ok = svc.clickByText(text)
        return ToolExecutionResult(ok, if (ok) "'$text' par tap kar diya." else "'$text' screen par nahi mila.")
    }

    private fun tapCoords(x: Float, y: Float): ToolExecutionResult {
        val svc = RiyaAccessibilityService.instance
            ?: return ToolExecutionResult(false, "Accessibility Service OFF hai.")
        val ok = svc.tapAt(x, y)
        return ToolExecutionResult(ok, if (ok) "($x, $y) par tap kar diya." else "Tap fail ho gaya.")
    }

    private fun typeText(text: String): ToolExecutionResult {
        val svc = RiyaAccessibilityService.instance
            ?: return ToolExecutionResult(false, "Accessibility Service OFF hai.")
        val ok = svc.typeText(text)
        return ToolExecutionResult(ok, if (ok) "Text type kar diya: $text" else "Koi text box focus nahi mila.")
    }

    private fun scrollScreen(direction: String): ToolExecutionResult {
        val svc = RiyaAccessibilityService.instance
            ?: return ToolExecutionResult(false, "Accessibility Service OFF hai.")
        val ok = svc.scroll(direction)
        return ToolExecutionResult(ok, if (ok) "Screen $direction scroll kar di." else "Scroll fail ho gaya.")
    }

    private fun globalAction(action: String): ToolExecutionResult {
        val svc = RiyaAccessibilityService.instance
            ?: return ToolExecutionResult(false, "Accessibility Service OFF hai.")
        val ok = svc.performGlobal(action)
        return ToolExecutionResult(ok, if (ok) "Action '$action' done." else "Action '$action' fail.")
    }

    private fun openUrl(url: String): ToolExecutionResult {
        val fixed = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(fixed)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return ToolExecutionResult(true, "Browser mein open kar diya: $fixed")
    }

    private fun webSearch(query: String): ToolExecutionResult {
        val encoded = URLEncoder.encode(query, "UTF-8")
        return openUrl("https://www.google.com/search?q=$encoded")
    }

    private fun makeCall(phoneNumber: String): ToolExecutionResult {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return ToolExecutionResult(true, "Dialer open kar diya: $phoneNumber")
    }

    private fun sendSms(phoneNumber: String, message: String): ToolExecutionResult {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phoneNumber")).apply {
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return ToolExecutionResult(true, "SMS composer ready hai $phoneNumber ke liye.")
    }

    private fun sendWhatsApp(phoneNumber: String, message: String): ToolExecutionResult {
        val digits = phoneNumber.filter { it.isDigit() }
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = Uri.parse("https://wa.me/$digits?text=$encoded")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return ToolExecutionResult(true, "WhatsApp chat open kar di: $digits")
    }

    private fun setAlarm(hour: Int, minute: Int, label: String): ToolExecutionResult {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        val hh = hour.toString().padStart(2, '0')
        val mm = minute.toString().padStart(2, '0')
        return ToolExecutionResult(true, "Alarm set request bhej di: $hh:$mm ($label)")
    }

    private suspend fun saveMemory(args: JSONObject): ToolExecutionResult = withContext(Dispatchers.IO) {
        val title = args.optString("title", "Note")
        val content = args.optString("content", "")
        val category = args.optString("category", "note")
        val due = args.optString("due_time").takeIf { it.isNotBlank() }
        db.memoryDao().insert(
            MemoryEntity(
                title = title,
                content = content,
                category = category,
                dueTimeText = due
            )
        )
        ToolExecutionResult(true, "Memory save ho gayi: $title")
    }

    private suspend fun getMemories(): ToolExecutionResult = withContext(Dispatchers.IO) {
        val list = db.memoryDao().getActiveMemories()
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(JSONObject().apply {
                put("title", m.title)
                put("content", m.content)
                put("category", m.category)
                put("due_time", m.dueTimeText ?: "")
            })
        }
        ToolExecutionResult(
            ok = true,
            message = "${list.size} memories milin.",
            data = JSONObject().put("memories", arr)
        )
    }
}
