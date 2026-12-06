package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app strings from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("PitchPerfeito", context.getString(R.string.app_name))
        assertEquals("Dados", context.getString(R.string.nav_database))
        assertTrue(context.getString(R.string.firestore_database_id).isNotBlank())
    }
}
