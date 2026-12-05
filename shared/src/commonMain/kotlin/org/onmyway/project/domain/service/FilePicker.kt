package org.onmyway.project.domain.service

data class PickedFile(val name: String, val mimeType: String?, val bytes: ByteArray)

interface FilePicker {
    suspend fun pickImage(): PickedFile?
    suspend fun pickDocument(): PickedFile?
}
