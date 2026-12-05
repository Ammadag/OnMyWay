package org.onmyway.project.core.common

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

interface IdGenerator {
    fun newId(): String
}

@OptIn(ExperimentalUuidApi::class)
class UuidIdGenerator : IdGenerator {
    override fun newId(): String = Uuid.random().toString()
}
