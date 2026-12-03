package org.onmyway.project.feature.createpost

import kotlinx.datetime.DayOfWeek
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.onmyway.project.feature.create_post.presentation.CreatePostUiIntent
import org.onmyway.project.feature.create_post.presentation.CreatePostViewModel
import org.onmyway.project.feature.create_post.presentation.PostKind

class CreatePostViewModelTest {

    @Test
    fun kindSelectionUpdatesState() {
        val vm = CreatePostViewModel()
        assertEquals(PostKind.Offer, vm.uiState.value.kind)

        vm.onIntent(CreatePostUiIntent.KindSelected(PostKind.Request))
        assertEquals(PostKind.Request, vm.uiState.value.kind)
    }

    @Test
    fun dayToggleUpdatesState() {
        val vm = CreatePostViewModel()
        assertTrue(vm.uiState.value.days.contains(DayOfWeek.MONDAY))

        vm.onIntent(CreatePostUiIntent.DayToggled(DayOfWeek.MONDAY))
        assertTrue(!vm.uiState.value.days.contains(DayOfWeek.MONDAY))

        vm.onIntent(CreatePostUiIntent.DayToggled(DayOfWeek.MONDAY))
        assertTrue(vm.uiState.value.days.contains(DayOfWeek.MONDAY))
    }

    @Test
    fun seatsClampingOfferedAndNeeded() {
        val vm = CreatePostViewModel()

        // Offered bounds 1..6
        repeat(10) { vm.onIntent(CreatePostUiIntent.SeatsOfferedIncrement) }
        assertEquals(6, vm.uiState.value.seatsOffered)

        repeat(10) { vm.onIntent(CreatePostUiIntent.SeatsOfferedDecrement) }
        assertEquals(1, vm.uiState.value.seatsOffered)

        // Needed bounds 1..4
        repeat(10) { vm.onIntent(CreatePostUiIntent.SeatsNeededIncrement) }
        assertEquals(4, vm.uiState.value.seatsNeeded)

        repeat(10) { vm.onIntent(CreatePostUiIntent.SeatsNeededDecrement) }
        assertEquals(1, vm.uiState.value.seatsNeeded)
    }

    @Test
    fun publishWithBlanksSetsAllFourErrors() {
        val vm = CreatePostViewModel()
        // clear initial days
        setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
            .forEach { vm.onIntent(CreatePostUiIntent.DayToggled(it)) }

        vm.onIntent(CreatePostUiIntent.PublishClicked)

        val errors = vm.uiState.value.errors
        assertEquals(4, errors.size)
        assertEquals("Add a pickup area", errors["pickup"])
        assertEquals("Add a drop-off area", errors["dropOff"])
        assertEquals("Add a departure time", errors["leaveWindow"])
        assertEquals("Pick at least one day", errors["days"])
    }

    @Test
    fun editingFieldClearsItsError() {
        val vm = CreatePostViewModel()
        vm.onIntent(CreatePostUiIntent.PublishClicked)

        assertTrue(vm.uiState.value.errors.containsKey("pickup"))

        vm.onIntent(CreatePostUiIntent.PickupChanged("Jinnah Garden"))
        assertTrue(!vm.uiState.value.errors.containsKey("pickup"))
    }
}
