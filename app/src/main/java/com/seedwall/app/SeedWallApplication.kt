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
            // Cleanly upgrade starters to v3.0 MEGA Offline (65 engines, 325+ templates) while preserving all user favorites!
            if (dao.getRecipeById("v3_mega_001") == null) {
                dao.deleteUnfavoritedStarters()
            }
            val built = StarterRecipes.buildAll()
            val starters = built.mapIndexed { idx, r ->
                val ts = (built.size - idx).toLong()
                RecipeEntity(
                    id = r.id,
                    seedCode = r.code,
                    engine = r.engine.name,
                    title = r.title,
                    recipeJson = SeedCodec.toJson(r),
                    isFavorite = false,
                    isStarter = true,
                    isUnseenNew = false,
                    createdAt = ts,
                    lastUsedAt = ts
                )
            }
            dao.insertRecipesIgnore(starters)
        }
    }
}
