package com.vyrk.core.catalog

object RowOrder {
    /**
     * [order], with each of [others] it lacks put in after the one before it there (first when
     * nothing is before it). So a row that is new since the order was chosen, such as a new add-on's
     * catalogue, appears where it would have been without one.
     */
    fun merge(order: List<String>, others: List<String>): List<String> {
        val out = order.distinct().toMutableList()
        others.forEachIndexed { i, id -> if (id !in out) out.add(if (i == 0) 0 else out.indexOf(others[i - 1]) + 1, id) }
        return out
    }
}
