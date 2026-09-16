package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Build
import android.os.Bundle
import android.util.DisplayMetrics
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Native Android Accessibility Service to safely inspect and interact with the UI.
 * Provides APIs for text searching, clicking, typing, gestures, and global navigation.
 */
class PhoneAccessibilityService : AccessibilityService() {

    companion object {
        private val _isServiceConnected = MutableStateFlow(false)
        val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

        @Volatile
        var instance: PhoneAccessibilityService? = null
            private set
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isServiceConnected.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Accessibility events monitored passively without heavy overhead
    }

    override fun onInterrupt() {
        // Handled gracefully when system interrupts service
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance === this) {
            instance = null
            _isServiceConnected.value = false
        }
    }

    /**
     * Finds the first node matching the specified text (case-insensitive contains or exact).
     */
    fun findNodeByText(targetText: String): AccessibilityNodeInfo? {
        val root = rootInActiveWindow ?: return null
        return searchNodeRecursively(root, targetText.trim())
    }

    private fun searchNodeRecursively(node: AccessibilityNodeInfo, target: String): AccessibilityNodeInfo? {
        val text = node.text?.toString()
        val desc = node.contentDescription?.toString()

        if (text?.contains(target, ignoreCase = true) == true ||
            desc?.contains(target, ignoreCase = true) == true
        ) {
            return node
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = searchNodeRecursively(child, target)
            if (found != null) {
                return found
            }
        }
        return null
    }

    /**
     * Clicks on an element that matches [targetText].
     * If the matched node is not clickable, traverses parents to find a clickable container.
     */
    fun clickNodeByText(targetText: String): Boolean {
        val node = findNodeByText(targetText) ?: return false
        var targetNode: AccessibilityNodeInfo? = node

        while (targetNode != null && !targetNode.isClickable) {
            targetNode = targetNode.parent
        }

        val clicked = targetNode?.performAction(AccessibilityNodeInfo.ACTION_CLICK) ?: false
        if (!clicked) {
            // Fallback attempt: try focus and select
            return node.performAction(AccessibilityNodeInfo.ACTION_SELECT)
        }
        return true
    }

    /**
     * Sets text into the currently focused or editable input field.
     */
    fun typeTextIntoActiveField(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val focusedNode = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: findFirstEditableNode(root)
            ?: return false

        val arguments = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return focusedNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)
    }

    private fun findFirstEditableNode(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isEditable) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findFirstEditableNode(child)
            if (found != null) return found
        }
        return null
    }

    /**
     * Executes the system back action.
     */
    fun performBack(): Boolean {
        return performGlobalAction(GLOBAL_ACTION_BACK)
    }

    /**
     * Takes a screenshot via Accessibility API (requires API 28+).
     */
    fun performTakeScreenshot(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
        } else {
            false
        }
    }

    /**
     * Performs a swipe gesture in the given direction (UP, DOWN, LEFT, RIGHT).
     */
    fun performSwipe(direction: String): Boolean {
        val displayMetrics: DisplayMetrics = resources.displayMetrics
        val width = displayMetrics.widthPixels.toFloat()
        val height = displayMetrics.heightPixels.toFloat()

        val startX: Float
        val startY: Float
        val endX: Float
        val endY: Float

        when (direction.uppercase()) {
            "UP" -> {
                // Swipe up: touch lower half and drag upward
                startX = width / 2f
                startY = height * 0.75f
                endX = width / 2f
                endY = height * 0.25f
            }
            "DOWN" -> {
                // Swipe down: touch upper half and drag downward
                startX = width / 2f
                startY = height * 0.25f
                endX = width / 2f
                endY = height * 0.75f
            }
            "LEFT" -> {
                startX = width * 0.85f
                startY = height / 2f
                endX = width * 0.15f
                endY = height / 2f
            }
            "RIGHT" -> {
                startX = width * 0.15f
                startY = height / 2f
                endX = width * 0.85f
                endY = height / 2f
            }
            else -> {
                // Default to down
                startX = width / 2f
                startY = height * 0.3f
                endX = width / 2f
                endY = height * 0.7f
            }
        }

        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }

        val gestureBuilder = GestureDescription.Builder()
        val stroke = GestureDescription.StrokeDescription(path, 0, 300)
        gestureBuilder.addStroke(stroke)

        return dispatchGesture(gestureBuilder.build(), null, null)
    }

    /**
     * Reads all visible non-empty text elements currently on screen.
     */
    fun getVisibleTextsOnScreen(): List<String> {
        val root = rootInActiveWindow ?: return emptyList()
        val texts = mutableListOf<String>()
        collectTexts(root, texts)
        return texts.distinct()
    }

    private fun collectTexts(node: AccessibilityNodeInfo, list: MutableList<String>) {
        node.text?.toString()?.takeIf { it.isNotBlank() }?.let { list.add(it) }
        node.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let { list.add(it) }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            collectTexts(child, list)
        }
    }
}
