package com.smellouk.konitordemo.ui

import androidx.annotation.ColorRes
import androidx.annotation.LayoutRes
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment

/**
 * A tab that can induce a bottleneck. Tabs are hidden rather than destroyed when another one is
 * selected, so the bottleneck is stopped both when the tab is hidden and when the app is left.
 */
abstract class BottleneckScreen(@LayoutRes layout: Int) : Fragment(layout) {

    /** Stops whatever the screen started. Must be safe to call repeatedly and without a view. */
    protected open fun stopBottleneck() = Unit

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (hidden) stopBottleneck()
    }

    override fun onStop() {
        stopBottleneck()
        super.onStop()
    }

    protected fun color(@ColorRes id: Int): Int = ContextCompat.getColor(requireContext(), id)
}
