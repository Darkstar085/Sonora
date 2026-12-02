package com.sipun.sonora

import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AdaptiveLaunchInstrumentedTest {

    @Test
    fun mainActivity_survivesRecreation_withoutCrash() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val decorView: View = activity.window.decorView
                assertTrue(decorView.width >= 0)
            }
            assertEquals(Lifecycle.State.RESUMED, scenario.state)

            scenario.recreate()

            assertEquals(Lifecycle.State.RESUMED, scenario.state)
            scenario.onActivity { activity ->
                assertTrue(!activity.isFinishing && !activity.isDestroyed)
            }
        }
    }
}
