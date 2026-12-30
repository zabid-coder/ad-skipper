package com.zabid.adskipper.model

data class DiagnosticEvent(
    val timestampMs: Long,
    val category: String,
    val message: String
)
