package com.somatrem.app

import android.app.Application
import com.somatrem.app.data.local.SomaTremDatabase
import com.somatrem.app.data.repository.GameRepository
import com.somatrem.app.data.repository.ThemePreferences
import com.somatrem.app.scanner.DominoTileScanner
import com.somatrem.app.scanner.LocalPipDominoScanner
import com.somatrem.app.scanner.TfLiteDominoScanner
import com.somatrem.app.scanner.TileSegmentedDominoScanner

/**
 * Container leve de dependências (factory simples) do SomaTrem.
 */
class AppContainer(application: Application) {
    val database: SomaTremDatabase by lazy {
        SomaTremDatabase.getInstance(application)
    }

    val gameRepository: GameRepository by lazy {
        GameRepository(database.dao())
    }

    val themePreferences: ThemePreferences by lazy {
        ThemePreferences(application)
    }

    val tileSegmentedScanner: DominoTileScanner by lazy {
        TileSegmentedDominoScanner(application)
    }

    val globalContrastScanner: DominoTileScanner by lazy {
        LocalPipDominoScanner()
    }

    val tfLiteDominoScanner: TfLiteDominoScanner by lazy {
        TfLiteDominoScanner(application)
    }
}

class SomaTremApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        com.somatrem.app.scanner.OpenCvDominoHelper.ensureInitialized()
        container = AppContainer(this)
    }
}
