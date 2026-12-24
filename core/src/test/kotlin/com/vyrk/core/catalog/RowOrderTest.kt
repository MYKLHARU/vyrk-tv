package com.vyrk.core.catalog

import kotlin.test.Test
import kotlin.test.assertEquals

class RowOrderTest {
    private val own = listOf("a", "b", "c", "d")

    @Test
    fun withoutAChosenOrderRowsKeepTheirOwn() = assertEquals(own, RowOrder.merge(emptyList(), own))

    @Test
    fun theChosenOrderIsKeptAndNewRowsFollowTheirNeighbour() {
        assertEquals(listOf("d", "c", "b", "a"), RowOrder.merge(listOf("d", "c", "b", "a"), own))
        assertEquals(listOf("d", "b", "c", "a"), RowOrder.merge(listOf("d", "b", "a"), own))
        assertEquals(listOf("a", "d", "b", "c"), RowOrder.merge(listOf("d", "b", "c"), own)) // nothing before it: first
        assertEquals(listOf("c", "a", "b", "d"), RowOrder.merge(listOf("c", "a"), listOf("a", "b", "d"))) // two new ones in a row
    }

    @Test
    fun aRowThatIsAwayKeepsItsPlace() {
        // Christmas is saved second; arranging the others in January must not lose it.
        val saved = listOf("a", "christmas", "b", "c")
        assertEquals(listOf("c", "a", "christmas", "b"), RowOrder.merge(listOf("c", "a", "b"), saved))
    }
}
