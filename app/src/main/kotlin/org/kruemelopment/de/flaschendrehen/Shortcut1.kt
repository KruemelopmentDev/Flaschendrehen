package org.kruemelopment.de.flaschendrehen

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import org.kruemelopment.de.flaschendrehen.data.GameMode

class Shortcut1 : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(MainActivity.EXTRA_SHORTCUT_MODE, GameMode.NO_NAMES.name)
            }
        )
        finish()
    }
}
