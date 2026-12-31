package nl.larsmickey.malsegeluiden

import nl.larsmickey.malsegeluiden.ui.SectionAccordion
import nl.larsmickey.malsegeluiden.ui.SectionExpansionState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SectionAccordionTest {

    @Test
    fun normalModeStartsExpandedAndTogglesIndependently() {
        var state = SectionExpansionState()
        assertTrue(SectionAccordion.isExpanded("v1", autoCollapse = false, hasSearchQuery = false, state = state))
        assertTrue(SectionAccordion.isExpanded("v2", autoCollapse = false, hasSearchQuery = false, state = state))

        state = SectionAccordion.toggle("v1", autoCollapse = false, state = state)
        assertFalse(SectionAccordion.isExpanded("v1", autoCollapse = false, hasSearchQuery = false, state = state))
        assertTrue(SectionAccordion.isExpanded("v2", autoCollapse = false, hasSearchQuery = false, state = state))

        state = SectionAccordion.toggle("v1", autoCollapse = false, state = state)
        assertTrue(SectionAccordion.isExpanded("v1", autoCollapse = false, hasSearchQuery = false, state = state))
    }

    @Test
    fun autoCollapseStartsAllClosedAndKeepsOnlyOneOpen() {
        var state = SectionExpansionState()
        assertFalse(SectionAccordion.isExpanded("v1", autoCollapse = true, hasSearchQuery = false, state = state))
        assertFalse(SectionAccordion.isExpanded("v2", autoCollapse = true, hasSearchQuery = false, state = state))

        // Open v1 -> only v1 open
        state = SectionAccordion.toggle("v1", autoCollapse = true, state = state)
        assertEquals("v1", state.autoCollapseExpandedId)
        assertTrue(SectionAccordion.isExpanded("v1", autoCollapse = true, hasSearchQuery = false, state = state))
        assertFalse(SectionAccordion.isExpanded("v2", autoCollapse = true, hasSearchQuery = false, state = state))

        // Open v2 -> v1 automatically collapses, only v2 open
        state = SectionAccordion.toggle("v2", autoCollapse = true, state = state)
        assertEquals("v2", state.autoCollapseExpandedId)
        assertFalse(SectionAccordion.isExpanded("v1", autoCollapse = true, hasSearchQuery = false, state = state))
        assertTrue(SectionAccordion.isExpanded("v2", autoCollapse = true, hasSearchQuery = false, state = state))

        // Tap v2 again -> closes v2
        state = SectionAccordion.toggle("v2", autoCollapse = true, state = state)
        assertNull(state.autoCollapseExpandedId)
        assertFalse(SectionAccordion.isExpanded("v2", autoCollapse = true, hasSearchQuery = false, state = state))
    }

    @Test
    fun searchQueryAlwaysExpandsSectionsEvenWhenAutoCollapseEnabled() {
        val state = SectionExpansionState(collapsedIds = setOf("v1"), autoCollapseExpandedId = null)
        assertTrue(SectionAccordion.isExpanded("v1", autoCollapse = true, hasSearchQuery = true, state = state))
        assertTrue(SectionAccordion.isExpanded("v1", autoCollapse = false, hasSearchQuery = true, state = state))
    }
}
