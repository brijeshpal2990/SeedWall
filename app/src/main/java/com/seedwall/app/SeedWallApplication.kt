package com.seedwall.app

import android.app.Application
import com.seedwall.app.data.db.RecipeEntity
import com.seedwall.app.data.db.SeedWallDatabase
import com.seedwall.app.data.recipes.StarterRecipes
import com.seedwall.app.domain.seed.SeedCodec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SeedWallApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            val dao = SeedWallDatabase.get(this@SeedWallApplication).dao()
            // Cleanly upgrade from legacy 64 starters to new 120 starters (10 engines!) while keeping favorites
            if (dao.getRecipeById("starter_120") == null) {
                dao.deleteUnfavoritedStarters()
            }
            val starters = StarterRecipes.buildAll().map { r ->
                RecipeEntity(
                    id = r.id,
                    seedCode = r.code,
                    engine = r.engine.name,
                    title = r.title,
                    recipeJson = SeedCodec.toJson(r),
                    isFavorite = false,
                    isStarter = true,
                    createdAt = 1L,
                    lastUsedAt = 1L
                )
            }
            dao.insertRecipesIgnore(starters)
        }
    }
}
