package com.zabid.adskipper.service

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import com.zabid.adskipper.model.NodeBounds
import com.zabid.adskipper.model.UiNodeSnapshot

class SnapshotSession(
    val root: UiNodeSnapshot,
    private val nodeMap: Map<Int, AccessibilityNodeInfo>
) {
    fun clickNode(nodeId: Int): Boolean {
        var current: AccessibilityNodeInfo? = nodeMap[nodeId] ?: return false
        var hops = 0
        while (current != null && hops < 4) {
            if (current.isClickable) {
                return current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            current = current.parent
            hops++
        }
        return nodeMap[nodeId]?.performAction(AccessibilityNodeInfo.ACTION_CLICK) ?: false
    }
}

object NodeSnapshotter {
    private const val MAX_DEPTH = 24
    private const val MAX_NODES = 450

    fun capture(root: AccessibilityNodeInfo?): SnapshotSession? {
        if (root == null) return null
        val nodeMap = HashMap<Int, AccessibilityNodeInfo>(128)
        var counter = 0
        val rect = Rect()

        fun build(node: AccessibilityNodeInfo, depth: Int): UiNodeSnapshot {
            val id = ++counter
            nodeMap[id] = node

            node.getBoundsInScreen(rect)
            val bounds = NodeBounds(rect.left, rect.top, rect.right, rect.bottom)

            val children = if (depth < MAX_DEPTH && counter < MAX_NODES) {
                val count = node.childCount
                val list = ArrayList<UiNodeSnapshot>(count)
                for (i in 0 until count) {
                    if (counter >= MAX_NODES) break
                    val child = node.getChild(i) ?: continue
                    list.add(build(child, depth + 1))
                }
                list
            } else {
                emptyList()
            }

            return UiNodeSnapshot(
                nodeId = id,
                viewIdResourceName = node.viewIdResourceName,
                text = node.text?.toString(),
                contentDescription = node.contentDescription?.toString(),
                className = node.className?.toString(),
                isClickable = node.isClickable,
                isVisibleToUser = node.isVisibleToUser,
                bounds = bounds,
                children = children
            )
        }

        val snapshotRoot = build(root, 0)
        return SnapshotSession(snapshotRoot, nodeMap)
    }
}
