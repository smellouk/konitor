@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package com.smellouk.konitor.ui.tv

import com.smellouk.konitor.issues.Issue
import com.smellouk.konitor.ui.KonitorUiSettings
import com.smellouk.konitor.ui.KonitorUiState
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreGraphics.CGRectMake
import platform.UIKit.NSTextAlignmentCenter
import platform.UIKit.NSTextAlignmentRight
import platform.UIKit.UIFontWeightBold
import platform.UIKit.UIPressTypeMenu
import platform.UIKit.UITapGestureRecognizer
import platform.UIKit.UIView
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowLevelNormal

private const val MARGIN_X = 90.0
private const val MARGIN_Y = 60.0
private const val HEADER_HEIGHT = 60.0
private const val TAB_Y = 136.0
private const val TAB_HEIGHT = 70.0
private const val CONTENT_Y = 236.0
private const val HEADER_SIZE = 44.0
private const val HINT_SIZE = 23.0
private const val EMPTY_HEIGHT = 80.0
private const val COLUMNS = 3
private const val GRID_ROWS = 3
private const val CARD_GAP = 24.0

/** What the panel can ask the session to do. */
internal class PanelActions(
    val settings: SettingsActions,
    val onClearIssues: () -> Unit,
    val onClearEvents: () -> Unit,
    val onClose: () -> Unit
)

/** The full-screen panel. It owns the remote while it is open and gives it back when closed. */
internal class PanelOverlay(host: UIWindow?, private val actions: PanelActions) {
    private val previousKeyWindow = host
    private val window = makeOverlayWindow(UIWindowLevelNormal + 2.0, host)
    private val width = window.bounds.widthValue - MARGIN_X * 2
    private val contentHeight = window.bounds.heightValue - CONTENT_Y - MARGIN_Y

    private val controller = PanelViewController()
    private val root = UIView(frame = window.bounds)
    private val title = makeLabel(HEADER_SIZE, UIFontWeightBold).apply { text = "Konitor" }
    private val hint = makeLabel(HINT_SIZE).apply { textAlignment = NSTextAlignmentRight }
    private val tabBar = TabBarView(::selectTab)
    private val list = RowListView()
    private val cards = mutableListOf<MetricCardView>()
    private val cardArea = UIView(frame = CGRectMake(MARGIN_X, CONTENT_Y, width, contentHeight))
    private val empty = makeLabel(HINT_SIZE).apply { textAlignment = NSTextAlignmentCenter }
    private val menuTarget = ActionTarget { goBack() }

    private var tab = PanelTab.ACTIVITY
    private var openIssue: Issue? = null
    private var draw: (() -> Unit)? = null

    init {
        title.place(MARGIN_X, MARGIN_Y, width / 2, HEADER_HEIGHT)
        hint.place(MARGIN_X + width / 2, MARGIN_Y, width / 2, HEADER_HEIGHT)
        tabBar.place(MARGIN_X, TAB_Y, width, TAB_HEIGHT)
        list.view.place(MARGIN_X, CONTENT_Y, width, contentHeight)
        empty.place(0.0, 0.0, width, EMPTY_HEIGHT)
        empty.text = "All modules are off. Turn them on in Settings."
        cardArea.addSubview(empty)
        listOf(title, hint, tabBar.view, cardArea, list.view).forEach { root.addSubview(it) }
        root.addGestureRecognizer(
            UITapGestureRecognizer(target = menuTarget, action = menuTarget.selector).apply {
                allowedPressTypes = listOf(UIPressTypeMenu)
            }
        )
        controller.setView(root)
        controller.focusTarget = { if (openIssue != null) list.firstFocusable() else tabBar.selectedView() }
        window.rootViewController = controller
    }

    fun open() = window.makeKeyAndVisible()

    fun render(state: KonitorUiState, settings: KonitorUiSettings, nowMs: Long) {
        draw = { drawContent(state, settings, nowMs) }
        draw?.invoke()
    }

    fun dispose() {
        draw = null
        controller.focusTarget = null
        menuTarget.onAction = null
        tabBar.dispose()
        list.dispose()
        window.setHidden(true)
        window.rootViewController = null
        previousKeyWindow?.makeKeyWindow()
    }

    private fun drawContent(state: KonitorUiState, settings: KonitorUiSettings, nowMs: Long) {
        val palette = TvPalette.of(settings.isDarkTheme)
        root.backgroundColor = palette.base
        title.textColor = palette.color(Tint.TEXT)
        hint.textColor = palette.color(Tint.SUBTEXT)
        hint.text = if (openIssue != null) "Press Back to return to issues" else "Press Back to close"
        tabBar.render(tab, palette)
        cardArea.setHidden(tab != PanelTab.ACTIVITY)
        list.view.setHidden(tab == PanelTab.ACTIVITY)
        val rows = when (tab) {
            PanelTab.ACTIVITY -> return drawCards(metricCards(state, settings), palette)
            PanelTab.EVENTS -> eventRows(state.events, nowMs, actions.onClearEvents)
            PanelTab.ISSUES -> openIssue?.let { issueDetailRows(it, ::closeIssue) }
                ?: issueRows(state.issues, ::showIssue, actions.onClearIssues)
            PanelTab.SETTINGS -> settingsRows(state, settings, actions.settings)
        }
        list.render(rows, palette, width)
    }

    private fun drawCards(content: List<MetricCard>, palette: TvPalette) {
        val cardWidth = (width - CARD_GAP * (COLUMNS - 1)) / COLUMNS
        val cardHeight = (contentHeight - CARD_GAP * (GRID_ROWS - 1)) / GRID_ROWS
        while (cards.size < content.size) {
            val card = MetricCardView()
            val column = cards.size % COLUMNS
            val row = cards.size / COLUMNS
            card.place(column * (cardWidth + CARD_GAP), row * (cardHeight + CARD_GAP), cardWidth, cardHeight)
            cardArea.addSubview(card.view)
            cards += card
        }
        cards.forEachIndexed { index, card ->
            val item = content.getOrNull(index)
            card.view.setHidden(item == null)
            if (item != null) card.render(item, palette)
        }
        empty.setHidden(content.isNotEmpty())
        empty.textColor = palette.color(Tint.SUBTEXT)
    }

    private fun selectTab(selected: PanelTab) {
        if (selected == tab) return
        tab = selected
        openIssue = null
        list.scrollToTop()
        draw?.invoke()
    }

    private fun showIssue(issue: Issue) = changeIssue(issue)

    private fun closeIssue() = changeIssue(null)

    private fun changeIssue(issue: Issue?) {
        openIssue = issue
        list.scrollToTop()
        draw?.invoke()
        controller.moveFocus()
    }

    private fun goBack() {
        if (openIssue != null) closeIssue() else actions.onClose()
    }
}

/** Tells the focus engine where to start. */
internal class PanelViewController : UIViewController(nibName = null, bundle = null) {
    var focusTarget: (() -> UIView?)? = null

    fun moveFocus() {
        setNeedsFocusUpdate()
        updateFocusIfNeeded()
    }

    override fun preferredFocusEnvironments(): List<*> =
        listOfNotNull(focusTarget?.invoke()).ifEmpty { super.preferredFocusEnvironments() }
}
