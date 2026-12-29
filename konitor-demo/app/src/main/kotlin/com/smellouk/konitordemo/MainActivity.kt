package com.smellouk.konitordemo

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.tabs.TabLayout
import com.smellouk.konitor.Konitor
import com.smellouk.konitor.cpu.CpuInfo
import com.smellouk.konitor.cpu.CpuModule
import com.smellouk.konitor.fps.FpsInfo
import com.smellouk.konitor.fps.FpsModule
import com.smellouk.konitor.gc.GcInfo
import com.smellouk.konitor.gc.GcModule
import com.smellouk.konitor.issues.AnrConfig
import com.smellouk.konitor.issues.IssueInfo
import com.smellouk.konitor.issues.IssuesModule
import com.smellouk.konitor.jank.JankInfo
import com.smellouk.konitor.jank.JankModule
import com.smellouk.konitor.memory.MemoryInfo
import com.smellouk.konitor.memory.MemoryModule
import com.smellouk.konitor.network.NetworkInfo
import com.smellouk.konitor.network.NetworkModule
import com.smellouk.konitor.thermal.ThermalInfo
import com.smellouk.konitor.thermal.ThermalModule
import com.smellouk.konitordemo.cpu.CpuScreen
import com.smellouk.konitordemo.fps.FpsScreen
import com.smellouk.konitordemo.gc.GcScreen
import com.smellouk.konitordemo.issues.IssuesScreen
import com.smellouk.konitordemo.jank.JankScreen
import com.smellouk.konitordemo.memory.MemoryScreen
import com.smellouk.konitordemo.network.NetworkScreen
import com.smellouk.konitordemo.thermal.ThermalScreen

/** Installs every Konitor module once and forwards each metric to the screen that shows it. */
class MainActivity : AppCompatActivity() {

    private lateinit var cpuScreen: CpuScreen
    private lateinit var fpsScreen: FpsScreen
    private lateinit var memoryScreen: MemoryScreen
    private lateinit var networkScreen: NetworkScreen
    private lateinit var issuesScreen: IssuesScreen
    private lateinit var jankScreen: JankScreen
    private lateinit var gcScreen: GcScreen
    private lateinit var thermalScreen: ThermalScreen

    private var session = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        cpuScreen = restoreOrCreate("cpu") { CpuScreen() }
        fpsScreen = restoreOrCreate("fps") { FpsScreen() }
        memoryScreen = restoreOrCreate("memory") { MemoryScreen() }
        networkScreen = restoreOrCreate("network") { NetworkScreen() }
        issuesScreen = restoreOrCreate("issues") { IssuesScreen() }
        jankScreen = restoreOrCreate("jank") { JankScreen() }
        gcScreen = restoreOrCreate("gc") { GcScreen() }
        thermalScreen = restoreOrCreate("thermal") { ThermalScreen() }
        setupTabs(savedInstanceState?.getInt(STATE_TAB) ?: 0)

        session = KonitorSession.open()
        installModules()
        addListeners()
    }

    // The engine is started before super.onStart() and stopped after super.onStop() because some
    // detectors register activity lifecycle callbacks when they start, and need to see these events.
    override fun onStart() {
        KonitorSession.start(session)
        super.onStart()
    }

    override fun onStop() {
        super.onStop()
        KonitorSession.stop(session)
    }

    override fun onDestroy() {
        KonitorSession.close(session)
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_TAB, findViewById<TabLayout>(R.id.tabLayout).selectedTabPosition)
    }

    private fun installModules() {
        Konitor.apply {
            install(CpuModule)
            install(FpsModule)
            install(MemoryModule(applicationContext))
            install(NetworkModule)
            install(JankModule(application))
            install(GcModule)
            install(ThermalModule(applicationContext))
            install(
                IssuesModule(
                    context = applicationContext,
                    // The watchdog posts one heartbeat per threshold period, so only a block of at
                    // least twice the threshold is certain to be caught. The demo blocks for 6 s.
                    anr = AnrConfig(thresholdMs = 2_500L)
                ) {
                    // Demo only: lets the app survive the Crash button. Production apps should keep
                    // the default so the platform and other crash reporters still see the crash.
                    crash { chainToPreviousHandler = false }
                }
            )
        }
    }

    // INVALID means "no reading this time" and is never shown. UNSUPPORTED is passed on so that the
    // screen can say so. All listeners run on the main thread except the one for issues.
    private fun addListeners() {
        Konitor.apply {
            addInfoListener<CpuInfo> { if (it != CpuInfo.INVALID) cpuScreen.update(it) }
            addInfoListener<FpsInfo> { if (it != FpsInfo.INVALID) fpsScreen.update(it) }
            addInfoListener<MemoryInfo> { if (it != MemoryInfo.INVALID) memoryScreen.update(it) }
            addInfoListener<NetworkInfo> { if (it != NetworkInfo.INVALID) networkScreen.update(it) }
            addInfoListener<JankInfo> { if (it != JankInfo.INVALID) jankScreen.update(it) }
            addInfoListener<GcInfo> { if (it != GcInfo.INVALID) gcScreen.update(it) }
            addInfoListener<ThermalInfo> { if (it != ThermalInfo.INVALID) thermalScreen.update(it) }
            addInfoListener<IssueInfo> {
                if (it != IssueInfo.INVALID && it != IssueInfo.UNSUPPORTED) {
                    runOnUiThread { issuesScreen.addIssue(it.issue) }
                }
            }
        }
    }

    private fun setupTabs(selected: Int) {
        val tabs = listOf(
            R.string.tab_cpu to cpuScreen,
            R.string.tab_fps to fpsScreen,
            R.string.tab_memory to memoryScreen,
            R.string.tab_network to networkScreen,
            R.string.tab_issues to issuesScreen,
            R.string.tab_jank to jankScreen,
            R.string.tab_gc to gcScreen,
            R.string.tab_thermal to thermalScreen
        )
        val tabLayout = findViewById<TabLayout>(R.id.tabLayout)
        tabs.forEachIndexed { index, (title, _) ->
            tabLayout.addTab(tabLayout.newTab().setText(title), index == selected)
        }
        val screens = tabs.map { (_, screen) -> screen }
        show(screens[selected], screens)
        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) = show(screens[tab.position], screens)
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
    }

    private fun show(selected: Fragment, screens: List<Fragment>) {
        val transaction = supportFragmentManager.beginTransaction()
        screens.forEach { if (it === selected) transaction.show(it) else transaction.hide(it) }
        transaction.commit()
    }

    /** After a configuration change the fragment manager has already recreated the screens. */
    private inline fun <reified T : Fragment> restoreOrCreate(tag: String, create: () -> T): T =
        supportFragmentManager.findFragmentByTag(tag) as? T ?: create().also {
            supportFragmentManager.beginTransaction().add(R.id.fragmentContainer, it, tag).commitNow()
        }

    private companion object {
        const val STATE_TAB = "selected_tab"
    }
}
