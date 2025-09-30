package com.arman.presidentcardgame

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application class for the President Card Game.
 * Enables Hilt dependency injection.
 */
@HiltAndroidApp
class PresidentCardGameApplication : Application()