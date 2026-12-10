package org.fossify.phone.views

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.app.Activity
import android.transition.AutoTransition
import android.transition.TransitionManager
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import androidx.core.view.children
import com.google.android.material.appbar.AppBarLayout
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getColoredDrawableWithColor
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.onTextChangeListener
import org.fossify.commons.extensions.showKeyboard
import org.fossify.commons.views.MySearchMenu
import org.fossify.phone.R
import org.fossify.phone.databinding.MenuSearchBinding
import org.fossify.phone.helpers.getIosBarColor
import org.fossify.phone.helpers.setupIosOverflowMenu
import org.fossify.phone.helpers.getIosFillColor
import org.fossify.phone.helpers.getIosSecondaryTextColor
import org.fossify.phone.helpers.getIosSeparatorColor
import org.fossify.phone.helpers.getIosTertiaryTextColor

/**
 * Gives a [MySearchMenu] (with the overridden menu_search layout) the iOS navigation bar behaviour:
 * a large title that scrolls away and turns into a small centered one, a bar that only gets its
 * own color and hairline once content scrolls below it, and an iOS search field with Cancel.
 *
 * Create it after MySearchMenu.setupMenu() and after setting the search listeners.
 */
class IosNavigationBar(private val searchMenu: MySearchMenu) {
    private val context = searchMenu.context
    private val views = MenuSearchBinding.bind(searchMenu)
    private val argbEvaluator = ArgbEvaluator()

    private var hasLargeTitle = false
    private var collapseFraction = 0f
    private var isBarVisible = false
    private var barColor = 0
    private var barColorAnimator: ValueAnimator? = null

    init {
        searchMenu.addOnOffsetChangedListener(AppBarLayout.OnOffsetChangedListener { appBar, verticalOffset ->
            val range = appBar.totalScrollRange
            collapseFraction = if (range > 0) (-verticalOffset / range.toFloat()).coerceIn(0f, 1f) else 0f
            updateTitles()
            updateBarVisibility(animate = true)
        })

        views.iosSearchCancel.setOnClickListener {
            if (searchMenu.isSearchOpen) {
                searchMenu.closeSearch()
            } else {
                onSearchClosed()
            }
        }
        views.iosSearchClear.setOnClickListener { views.topToolbarSearch.setText("") }
        views.topToolbarSearch.onTextChangeListener { text ->
            views.iosSearchClear.beVisibleIf(text.isNotEmpty())
        }

        val openListener = searchMenu.onSearchOpenListener
        val closedListener = searchMenu.onSearchClosedListener
        searchMenu.onSearchOpenListener = {
            onSearchOpened()
            openListener?.invoke()
        }

        searchMenu.onSearchClosedListener = {
            onSearchClosed()
            closedListener?.invoke()
        }

        // like on iOS the magnifier stays and only focuses the field, Cancel leaves the search
        views.topToolbarSearchIcon.setOnClickListener {
            views.topToolbarSearch.requestFocus()
            (context as? Activity)?.showKeyboard(views.topToolbarSearch)
        }
    }

    /** Shows [title] as a large title that collapses into the navigation bar while scrolling. */
    fun setLargeTitle(title: CharSequence?) {
        hasLargeTitle = !title.isNullOrEmpty()
        views.iosLargeTitle.text = title
        views.iosNavTitle.text = title
        views.iosLargeTitle.beVisibleIf(hasLargeTitle && !searchMenu.isSearchOpen)
        updateTitles()
        updateBarVisibility(animate = false)
    }

    /** Shows [title] only as a small centered title, like a pushed iOS screen. */
    fun setInlineTitle(title: CharSequence?) {
        hasLargeTitle = false
        views.iosLargeTitle.beGone()
        views.iosNavTitle.text = title
        updateTitles()
        updateBarVisibility(animate = false)
    }

    /**
     * Collapses the large title when the shown list is not at its top, like each iOS tab keeps its own state.
     * Without a list the large title is shown.
     */
    fun syncWith(list: RecyclerView?, animate: Boolean = true) {
        val isAtTop = list == null || !list.canScrollVertically(-1)
        searchMenu.setExpanded(isAtTop, animate)
    }

    /** Call after MySearchMenu.updateColors(), it replaces the Material look with the iOS one. */
    fun updateColors() {
        val textColor = context.getProperTextColor()
        val accentColor = context.getProperPrimaryColor()
        val secondaryColor = context.getIosSecondaryTextColor()

        views.iosLargeTitle.setTextColor(textColor)
        views.iosNavTitle.setTextColor(textColor)
        views.iosSearchCancel.setTextColor(accentColor)
        views.iosSearchClear.applyColorFilter(context.getIosTertiaryTextColor())
        views.topToolbarSearchIcon.applyColorFilter(secondaryColor)
        views.toolbarContainer.background?.applyColorFilter(context.getIosFillColor())
        views.topToolbarSearch.setTextColor(textColor)
        views.topToolbarSearch.setHintTextColor(secondaryColor)
        views.iosBarHairline.setBackgroundColor(context.getIosSeparatorColor())
        tintBarButtons()

        barColor = 0
        updateBarVisibility(animate = false)
    }

    /** iOS bar buttons use the accent color, call it again after changing the menu. */
    fun tintBarButtons() {
        val accentColor = context.getProperPrimaryColor()
        val toolbar = views.topToolbar
        toolbar.setupIosOverflowMenu()
        val resources = context.resources
        toolbar.overflowIcon = resources.getColoredDrawableWithColor(R.drawable.ic_ios_ellipsis_circle, accentColor)
        toolbar.navigationIcon?.applyColorFilter(accentColor)
        toolbar.menu.children.forEach { it.icon?.mutate()?.setTint(accentColor) }
    }

    private fun onSearchOpened() {
        searchMenu.beginIosBarTransition()
        searchMenu.setExpanded(true, false)
        views.iosCollapsingToolbar.beGone()
        views.iosSearchCancel.beVisible()
        updateBarVisibility(animate = true)

        // MySearchMenu swaps the magnifier for a back arrow right after this callback
        views.topToolbarSearchIcon.post {
            views.topToolbarSearchIcon.setImageResource(R.drawable.ic_ios_search)
            views.topToolbarSearchIcon.contentDescription = context.getString(R.string.search)
        }
    }

    private fun onSearchClosed() {
        searchMenu.beginIosBarTransition()
        views.iosCollapsingToolbar.beVisible()
        views.iosLargeTitle.beVisibleIf(hasLargeTitle)
        views.iosSearchCancel.beGone()
        views.iosSearchClear.beGone()
        views.topToolbarSearch.clearFocus()
        (context as? Activity)?.hideKeyboard(views.topToolbarSearch)
        searchMenu.setExpanded(true, false)
        collapseFraction = 0f
        updateTitles()
        updateBarVisibility(animate = true)
    }

    private fun updateTitles() {
        views.iosNavTitle.alpha = if (hasLargeTitle) {
            ((collapseFraction - NAV_TITLE_FADE_START) / (1f - NAV_TITLE_FADE_START)).coerceIn(0f, 1f)
        } else {
            1f
        }
    }

    /** iOS bars blend with the page until something scrolls below them. */
    private fun updateBarVisibility(animate: Boolean) {
        val visible = searchMenu.isSearchOpen || !hasLargeTitle || collapseFraction >= 1f
        val targetColor = if (visible) context.getIosBarColor() else context.getProperBackgroundColor()
        if (visible == isBarVisible && barColor == targetColor) {
            return
        }

        isBarVisible = visible
        views.iosBarHairline.animate().cancel()
        barColorAnimator?.cancel()
        val hairlineAlpha = if (visible) 1f else 0f
        if (!animate || barColor == 0) {
            views.iosBarHairline.alpha = hairlineAlpha
            applyBarColor(targetColor)
            return
        }

        views.iosBarHairline.animate().alpha(hairlineAlpha).setDuration(BAR_ANIMATION_DURATION).start()
        val startColor = barColor
        barColorAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = BAR_ANIMATION_DURATION
            addUpdateListener {
                applyBarColor(argbEvaluator.evaluate(it.animatedFraction, startColor, targetColor) as Int)
            }
            start()
        }
    }

    private fun applyBarColor(color: Int) {
        barColor = color
        searchMenu.setBackgroundColor(color)
        views.iosNavBar.setBackgroundColor(color)
    }

    companion object {
        private const val BAR_ANIMATION_DURATION = 150L
        private const val NAV_TITLE_FADE_START = 0.7f
    }
}

/** Animates the search field, Cancel and the titles, but not the lists below, like on iOS. */
private fun MySearchMenu.beginIosBarTransition() {
    val sceneRoot = parent as? ViewGroup ?: return
    val transition = AutoTransition().apply {
        duration = IOS_BAR_TRANSITION_DURATION
        excludeChildren(RecyclerView::class.java, true)
    }
    TransitionManager.beginDelayedTransition(sceneRoot, transition)
}

private const val IOS_BAR_TRANSITION_DURATION = 200L
