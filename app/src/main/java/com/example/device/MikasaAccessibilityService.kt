package com.example.device

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ScreenContextSnapshot(
    val connected: Boolean = false,
    val packageName: String = "",
    val text: String = "",
    val updatedAt: Long = 0L
)

/**
 * User-enabled screen context bridge.
 *
 * Screen text stays in process memory only. It is not written to disk, logged,
 * or sent to a server by this service.
 */
object ScreenContextStore {
    private val _snapshot = MutableStateFlow(ScreenContextSnapshot())
    val snapshot: StateFlow<ScreenContextSnapshot> = _snapshot.asStateFlow()
    @Volatile private var activeService: MikasaAccessibilityService? = null

    internal fun attach(service: MikasaAccessibilityService) {
        activeService = service
        _snapshot.value = ScreenContextSnapshot(connected = true)
    }

    internal fun detach(service: MikasaAccessibilityService) {
        if (activeService === service) {
            activeService = null
            _snapshot.value = ScreenContextSnapshot()
        }
    }

    internal fun clearForOwnApp() {
        _snapshot.value = ScreenContextSnapshot(connected = activeService != null)
    }

    internal fun publish(packageName: String, text: String) {
        _snapshot.value = ScreenContextSnapshot(
            connected = activeService != null,
            packageName = packageName,
            text = text.take(MAX_CAPTURE_CHARS),
            updatedAt = System.currentTimeMillis()
        )
    }

    fun goBack(): Boolean = hasFreshScreenContext() && activeService?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK) == true
    fun scrollForward(): Boolean = hasFreshScreenContext() && activeService?.scroll(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) == true
    fun scrollBackward(): Boolean = hasFreshScreenContext() && activeService?.scroll(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) == true
    private fun hasFreshScreenContext(): Boolean {
        val current = _snapshot.value
        return current.connected && current.text.isNotBlank() && current.updatedAt > 0L &&
            System.currentTimeMillis() - current.updatedAt <= 60_000L
    }

    fun clickVisibleControl(label: String): Boolean =
        hasFreshScreenContext() && activeService?.clickVisibleControl(label) == true

    fun setTextInVisibleField(label: String, text: String): Boolean =
        hasFreshScreenContext() && activeService?.setTextInVisibleField(label, text) == true

    private const val MAX_CAPTURE_CHARS = 6000
}

class MikasaAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        ScreenContextStore.attach(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val eventPackage = event.packageName?.toString().orEmpty()
        if (eventPackage.isBlank()) return

        val root = rootInActiveWindow ?: return
        val activePackage = root.packageName?.toString().orEmpty()
        if (activePackage.isBlank()) return

        // Never associate an event from one app with another app's active window.
        if (eventPackage != activePackage) return

        // Clear the previous app's text while Mikasa itself is foregrounded.
        if (activePackage == packageName) {
            ScreenContextStore.clearForOwnApp()
            return
        }

        val output = StringBuilder()
        appendVisibleText(root, output, 0)
        ScreenContextStore.publish(activePackage, output.toString())
    }

    private fun appendVisibleText(node: AccessibilityNodeInfo?, output: StringBuilder, depth: Int) {
        if (node == null || depth > MAX_DEPTH || output.length >= MAX_CAPTURE_CHARS) return
        if (node.isVisibleToUser && !node.isPassword) {
            val label = node.text?.toString()?.trim().orEmpty()
                .ifBlank { node.contentDescription?.toString()?.trim().orEmpty() }
            if (label.isNotBlank() && !output.contains(label)) {
                if (output.isNotEmpty()) output.append('\n')
                output.append(label.take(500))
            }
        }
        for (index in 0 until node.childCount) {
            if (output.length >= MAX_CAPTURE_CHARS) break
            appendVisibleText(node.getChild(index), output, depth + 1)
        }
    }

    internal fun scroll(action: Int): Boolean {
        val root = rootInActiveWindow ?: return false
        return root.performAction(action)
    }

    /** Clicks one uniquely matching visible control after explicit user confirmation. */
    internal fun clickVisibleControl(label: String): Boolean {
        val cleanLabel = label.trim()
        if (cleanLabel.isBlank()) return false
        val root = rootInActiveWindow ?: return false
        if (!isCurrentCapturedWindow(root)) return false
        val matches = mutableListOf<AccessibilityNodeInfo>()
        collectClickableMatches(root, cleanLabel, matches)
        return matches.singleOrNull()?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true
    }

    /** Fills one uniquely matching editable field; it never presses Send or Submit. */
    internal fun setTextInVisibleField(label: String, text: String): Boolean {
        val cleanLabel = label.trim()
        if (cleanLabel.isBlank()) return false
        val root = rootInActiveWindow ?: return false
        if (!isCurrentCapturedWindow(root)) return false
        val matches = mutableListOf<AccessibilityNodeInfo>()
        collectMatchingNodes(root, cleanLabel, matches, predicate = { node ->
            node.isEditable && !node.isPassword
        })
        val target = matches.singleOrNull() ?: return false
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    private fun isCurrentCapturedWindow(root: AccessibilityNodeInfo): Boolean {
        val captured = ScreenContextStore.snapshot.value
        val rootPackage = root.packageName?.toString().orEmpty()
        return captured.connected &&
            captured.text.isNotBlank() &&
            captured.packageName.isNotBlank() &&
            rootPackage == captured.packageName &&
            System.currentTimeMillis() - captured.updatedAt in 0..60_000L
    }

    private fun collectClickableMatches(
        node: AccessibilityNodeInfo?,
        label: String,
        matches: MutableList<AccessibilityNodeInfo>,
        depth: Int = 0
    ) {
        if (node == null || depth > MAX_DEPTH || matches.size > 1) return
        if (node.isVisibleToUser && !node.isPassword && nodeMatchesLabel(node, label)) {
            var target: AccessibilityNodeInfo? = node
            var parentDepth = 0
            while (target != null && parentDepth < MAX_CLICKABLE_ANCESTORS) {
                val current = target
                if (current.isClickable && !current.isPassword) {
                    if (matches.none { it == current }) matches.add(current)
                    break
                }
                target = current.parent
                parentDepth++
            }
        }
        for (index in 0 until node.childCount) {
            if (matches.size > 1) break
            collectClickableMatches(node.getChild(index), label, matches, depth + 1)
        }
    }

    private fun nodeMatchesLabel(node: AccessibilityNodeInfo, label: String): Boolean {
        val labels = buildList {
            node.text?.toString()?.trim()?.takeIf { it.isNotBlank() }?.let { add(it) }
            node.contentDescription?.toString()?.trim()?.takeIf { it.isNotBlank() }?.let { add(it) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                node.hintText?.toString()?.trim()?.takeIf { it.isNotBlank() }?.let { add(it) }
            }
        }
        return labels.any { it.equals(label, ignoreCase = true) }
    }

    private fun collectMatchingNodes(
        node: AccessibilityNodeInfo?,
        label: String,
        matches: MutableList<AccessibilityNodeInfo>,
        predicate: (AccessibilityNodeInfo) -> Boolean,
        depth: Int = 0
    ) {
        if (node == null || depth > MAX_DEPTH || matches.size > 1) return
        if (node.isVisibleToUser && !node.isPassword && predicate(node) && nodeMatchesLabel(node, label)) {
            if (matches.none { it == node }) matches.add(node)
        }
        for (index in 0 until node.childCount) {
            if (matches.size > 1) break
            collectMatchingNodes(node.getChild(index), label, matches, predicate, depth + 1)
        }
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        ScreenContextStore.detach(this)
        return super.onUnbind(intent)
    }

    companion object {
        private const val MAX_DEPTH = 18
        private const val MAX_CLICKABLE_ANCESTORS = 6
        private const val MAX_CAPTURE_CHARS = 6000
    }
}
