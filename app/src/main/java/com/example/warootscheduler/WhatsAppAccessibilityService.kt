package com.example.warootscheduler

import android.accessibilityservice.AccessibilityService
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class WhatsAppAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var lastActionTime = 0L
    private var groupStage = GroupStage.SEARCH_ICON
    private var lastHandledJobId: Long? = null

    private enum class GroupStage {
        SEARCH_ICON,
        TYPE_QUERY,
        SELECT_GROUP,
        CLICK_NEXT_IF_SHARE,
        TYPE_MESSAGE,
        CLICK_SEND
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val jobId = MessageStore.getActiveJobId(this) ?: return
        val job = MessageStore.getById(this, jobId) ?: run {
            MessageStore.setActiveJobId(this, null)
            return
        }

        if (lastHandledJobId != jobId) {
            lastHandledJobId = jobId
            groupStage = GroupStage.SEARCH_ICON
        }

        val now = System.currentTimeMillis()
        if (now - lastActionTime < 750L) return

        val root = rootInActiveWindow ?: return

        if (!job.isGroup) {
            handleDirectChat(root, job)
        } else if (!job.imageUri.isNullOrBlank()) {
            handleGroupImageShare(root, job)
        } else {
            handleGroupTextChat(root, job)
        }
    }

    private fun handleDirectChat(root: AccessibilityNodeInfo, job: ScheduledMessage) {
        val sendNode = findSendButton(root)
        if (sendNode != null) {
            lastActionTime = System.currentTimeMillis()
            if (sendNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                completeJob(job.id)
            }
        }
    }

    private fun handleGroupImageShare(root: AccessibilityNodeInfo, job: ScheduledMessage) {
        when (groupStage) {
            GroupStage.SEARCH_ICON -> {
                val searchBtn = findByContentDesc(root, listOf("Search", "খুঁজুন"))
                    ?: findByViewId(root, "com.whatsapp:id/menuitem_search")
                    ?: findByViewId(root, "com.whatsapp.w4b:id/menuitem_search")
                if (searchBtn != null) {
                    lastActionTime = System.currentTimeMillis()
                    searchBtn.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    groupStage = GroupStage.TYPE_QUERY
                }
            }

            GroupStage.TYPE_QUERY -> {
                val inputNode = findEditableNode(root)
                if (inputNode != null) {
                    lastActionTime = System.currentTimeMillis()
                    setText(inputNode, job.target)
                    groupStage = GroupStage.SELECT_GROUP
                }
            }

            GroupStage.SELECT_GROUP -> {
                val targetNode = findExactTextNode(root, job.target)
                if (targetNode != null) {
                    val clickable = findClickableParent(targetNode)
                    if (clickable != null) {
                        lastActionTime = System.currentTimeMillis()
                        clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                        groupStage = GroupStage.CLICK_NEXT_IF_SHARE
                    }
                }
            }

            GroupStage.CLICK_NEXT_IF_SHARE -> {
                val nextBtn = findSendButton(root)
                    ?: findByContentDesc(root, listOf("Next", "পরবর্তী"))
                    ?: findByViewId(root, "com.whatsapp:id/next_btn")
                if (nextBtn != null) {
                    lastActionTime = System.currentTimeMillis()
                    nextBtn.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    groupStage = GroupStage.CLICK_SEND
                }
            }

            GroupStage.TYPE_MESSAGE,
            GroupStage.CLICK_SEND -> {
                val sendBtn = findSendButton(root)
                if (sendBtn != null) {
                    lastActionTime = System.currentTimeMillis()
                    if (sendBtn.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                        completeJob(job.id)
                    }
                }
            }
        }
    }

    private fun handleGroupTextChat(root: AccessibilityNodeInfo, job: ScheduledMessage) {
        when (groupStage) {
            GroupStage.SEARCH_ICON -> {
                val searchBtn = findByContentDesc(root, listOf("Search", "খুঁজুন"))
                    ?: findByViewId(root, "com.whatsapp:id/menuitem_search")
                    ?: findByViewId(root, "com.whatsapp.w4b:id/menuitem_search")
                if (searchBtn != null) {
                    lastActionTime = System.currentTimeMillis()
                    searchBtn.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    groupStage = GroupStage.TYPE_QUERY
                }
            }

            GroupStage.TYPE_QUERY -> {
                val inputNode = findEditableNode(root)
                if (inputNode != null) {
                    lastActionTime = System.currentTimeMillis()
                    setText(inputNode, job.target)
                    groupStage = GroupStage.SELECT_GROUP
                }
            }

            GroupStage.SELECT_GROUP -> {
                val targetNode = findExactTextNode(root, job.target)
                if (targetNode != null) {
                    val clickable = findClickableParent(targetNode)
                    if (clickable != null) {
                        lastActionTime = System.currentTimeMillis()
                        clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                        groupStage = GroupStage.TYPE_MESSAGE
                    }
                }
            }

            GroupStage.CLICK_NEXT_IF_SHARE,
            GroupStage.TYPE_MESSAGE -> {
                val msgBox = findByViewId(root, "com.whatsapp:id/entry")
                    ?: findByViewId(root, "com.whatsapp.w4b:id/entry")
                    ?: findEditableNode(root)
                if (msgBox != null) {
                    lastActionTime = System.currentTimeMillis()
                    setText(msgBox, job.message)
                    groupStage = GroupStage.CLICK_SEND
                }
            }

            GroupStage.CLICK_SEND -> {
                val sendBtn = findSendButton(root)
                if (sendBtn != null) {
                    lastActionTime = System.currentTimeMillis()
                    if (sendBtn.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                        completeJob(job.id)
                    }
                }
            }
        }
    }

    private fun setText(node: AccessibilityNodeInfo, text: String) {
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    private fun findExactTextNode(root: AccessibilityNodeInfo, target: String): AccessibilityNodeInfo? {
        val matches = root.findAccessibilityNodeInfosByText(target)
        return matches.firstOrNull { node ->
            node.text?.toString()?.equals(target, ignoreCase = true) == true &&
                node.className?.toString()?.contains("EditText") == false
        }
    }

    private fun completeJob(jobId: Long) {
        MessageStore.updateStatus(this, jobId, "SENT")
        MessageStore.setActiveJobId(this, null)
        lastHandledJobId = null
        groupStage = GroupStage.SEARCH_ICON
        handler.postDelayed({ performGlobalAction(GLOBAL_ACTION_HOME) }, 800L)
    }

    private fun findSendButton(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        return findByViewId(root, "com.whatsapp:id/send")
            ?: findByViewId(root, "com.whatsapp.w4b:id/send")
            ?: findByContentDesc(root, listOf("Send", "পাঠান"))
    }

    private fun findByViewId(root: AccessibilityNodeInfo, id: String): AccessibilityNodeInfo? {
        val list = root.findAccessibilityNodeInfosByViewId(id)
        return list.firstOrNull { it.isVisibleToUser }
    }

    private fun findByContentDesc(
        node: AccessibilityNodeInfo?,
        targets: List<String>
    ): AccessibilityNodeInfo? {
        if (node == null) return null
        val desc = node.contentDescription?.toString()
        if (desc != null && targets.any { desc.equals(it, ignoreCase = true) }) {
            return node
        }
        for (i in 0 until node.childCount) {
            val found = findByContentDesc(node.getChild(i), targets)
            if (found != null) return found
        }
        return null
    }

    private fun findEditableNode(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.isEditable || node.className?.toString()?.contains("EditText") == true) {
            return node
        }
        for (i in 0 until node.childCount) {
            val found = findEditableNode(node.getChild(i))
            if (found != null) return found
        }
        return null
    }

    private fun findClickableParent(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        var current = node
        var depth = 0
        while (current != null && depth < 5) {
            if (current.isClickable) return current
            current = current.parent
            depth++
        }
        return node
    }

    override fun onInterrupt() {
        // No-op
    }
}
