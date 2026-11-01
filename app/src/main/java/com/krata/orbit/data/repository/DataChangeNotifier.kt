package com.krata.orbit.data.repository

/**
 * Signals that persisted data changed so external surfaces (home screen widgets, reminder
 * scheduling) can refresh. Implemented by the app container; repositories stay free of Android UI
 * concerns.
 */
fun interface DataChangeNotifier {

    fun onDataChanged()

    companion object {
        val NoOp = DataChangeNotifier { }
    }
}
