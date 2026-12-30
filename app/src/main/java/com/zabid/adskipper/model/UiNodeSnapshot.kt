package com.zabid.adskipper.model

data class NodeBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
    val centerX: Float get() = left + width / 2f
    val centerY: Float get() = top + height / 2f
    val isValid: Boolean get() = width > 0 && height > 0
}

data class UiNodeSnapshot(
    val nodeId: Int,
    val viewIdResourceName: String? = null,
    val text: String? = null,
    val contentDescription: String? = null,
    val className: String? = null,
    val isClickable: Boolean = false,
    val isVisibleToUser: Boolean = true,
    val bounds: NodeBounds = NodeBounds(0, 0, 0, 0),
    val children: List<UiNodeSnapshot> = emptyList()
)
