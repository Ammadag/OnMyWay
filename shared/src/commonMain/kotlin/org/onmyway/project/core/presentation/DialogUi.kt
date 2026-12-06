package org.onmyway.project.core.presentation

import org.onmyway.project.core.designsystem.components.DialogTone

/** A one-button alert shown with OmwDialog (success or error). */
data class DialogUi(
    val tone: DialogTone,
    val title: String,
    val message: String?,
    val buttonText: String = "OK",
)

fun successDialog(title: String, message: String?, buttonText: String = "Done") =
    DialogUi(DialogTone.Success, title, message, buttonText)

fun errorDialog(message: String, title: String = "Something went wrong") =
    DialogUi(DialogTone.Error, title, message, "OK")
