package org.onmyway.project.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.ext.list.modifierprovider.withExpectModifier
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import kotlin.test.Test

class LayerRulesTest {

    @Test
    fun domain_layer_does_not_depend_on_forbidden_packages() {
        Konsist.scopeFromProject()
            .files
            .filter { it.hasPackage("org.onmyway.project.domain..") }
            .assertFalse { file ->
                file.imports.any { import ->
                    val name = import.name
                    name.startsWith("androidx.") ||
                            name.startsWith("android.") ||
                            name.startsWith("io.github.jan.supabase") ||
                            name.startsWith("io.ktor") ||
                            name.startsWith("org.jetbrains.compose") ||
                            name.startsWith("platform.") ||
                            name.startsWith("org.koin") ||
                            name.startsWith("org.onmyway.project.data") ||
                            name.startsWith("org.onmyway.project.feature") ||
                            name.startsWith("org.onmyway.project.core.database") ||
                            name.startsWith("org.onmyway.project.core.network")
                }
            }
    }

    @Test
    fun feature_layer_does_not_depend_on_data_layer_or_raw_network_DB_libraries() {
        Konsist.scopeFromProject()
            .files
            .filter { it.hasPackage("org.onmyway.project.feature..") }
            .assertFalse { file ->
                file.imports.any { import ->
                    val name = import.name
                    name.startsWith("org.onmyway.project.data") ||
                            name.startsWith("io.github.jan.supabase") ||
                            name.startsWith("io.ktor") ||
                            name.startsWith("androidx.room") ||
                            name.startsWith("androidx.datastore")
                }
            }
    }

    @Test
    fun classes_ending_in_Entity_reside_in_data_local() {
        Konsist.scopeFromProject()
            .classes()
            .filter { it.name.endsWith("Entity") }
            .assertTrue {
                it.resideInPackage("org.onmyway.project.data.local..")
            }
    }

    @Test
    fun classes_ending_in_Dto_reside_in_data_remote() {
        Konsist.scopeFromProject()
            .classes()
            .filter { it.name.endsWith("Dto") }
            .assertTrue {
                it.resideInPackage("org.onmyway.project.data.remote..")
            }
    }

    @Test
    fun no_file_imports_firebase_firestore_or_realtime_database() {
        Konsist.scopeFromProject()
            .files
            .assertFalse { file ->
                file.imports.any { import ->
                    val name = import.name
                    name.startsWith("com.google.firebase.firestore") ||
                            name.startsWith("com.google.firebase.database")
                }
            }
    }

    @Test
    fun no_expect_class_declarations_except_database_constructor() {
        Konsist.scopeFromProject()
            .classes()
            .withExpectModifier()
            .assertTrue { clazz ->
                clazz.resideInPackage("org.onmyway.project.core.database..")
            }
    }

    @Test
    fun files_outside_presentation_preview_do_not_import_preview() {
        Konsist.scopeFromProject()
            .files
            .filter { !it.hasPackage("..presentation.preview..") }
            .assertFalse { file ->
                file.imports.any { import ->
                    import.name.contains(".presentation.preview.")
                }
            }
    }

    @Test
    fun feature_files_do_not_contain_hardcoded_Color_hex() {
        Konsist.scopeFromProject()
            .files
            .filter { it.hasPackage("org.onmyway.project.feature..") }
            .assertFalse { file ->
                file.text.contains("Color(0x")
            }
    }
}
