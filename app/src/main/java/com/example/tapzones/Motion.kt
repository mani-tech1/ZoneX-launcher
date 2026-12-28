package com.example.tapzones

import android.app.Activity
import android.app.ActivityOptions
import android.os.Bundle

/** Last finger position, used as the origin of the app-opening animation. */
object Touch {
    var x = 0
    var y = 0
}

fun launchOptions(a: Activity): Bundle =
    ActivityOptions.makeScaleUpAnimation(a.window.decorView, Touch.x, Touch.y, 0, 0).toBundle()
