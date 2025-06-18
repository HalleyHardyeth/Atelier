package id.ac.binus.dessertapp.adapter

import android.content.ContentValues
import android.content.Context
import id.ac.binus.dessertapp.model.Ingredients
import id.ac.binus.dessertapp.model.Recipe
import kotlin.random.Random

class DB {
    companion object {
        fun getOrCreateRecipe(
            ctx: Context,
            name: String,
            category: String,
            imageResId: String,
            instructions: String,
            videos: String,
            ingredients: List<Ingredients> = listOf()
        ): Recipe {
            val helper = Helper(ctx)
            val db = helper.readableDatabase

            val cursor = db.rawQuery("SELECT * FROM recipe WHERE name = ?", arrayOf(name))
            var recipe: Recipe? = null

            if (cursor.moveToFirst()) {
                // Recipe already exists
                val rating = cursor.getDouble(2)
                val duration = cursor.getString(3)
                recipe = Recipe(name, category, rating, duration, imageResId, instructions, videos, ingredients)
            }

            cursor.close()
            db.close()

            if (recipe != null) return recipe

            val (minMinutes, maxMinutes) = when (category) {
                "Dessert" -> 15 to 45
                "Beef", "Chicken", "Pork" -> 60 to 120
                "Seafood" -> 30 to 90
                "Vegetarian" -> 20 to 60
                "Pasta" -> 15 to 45
                "Breakfast" -> 10 to 30
                "Goat", "Lamb" -> 90 to 120
                "Side", "Starter" -> 10 to 25
                "Miscellaneous" -> 20 to 60
                else -> 20 to 60
            }

            val totalMinutes = (minMinutes..maxMinutes).random()
            val hours = totalMinutes / 60
            val minutes = totalMinutes % 60
            val duration = when {
                hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
                hours > 0 -> "${hours}h"
                else -> "${minutes}m"
            }

            val rating = (Random.nextDouble(3.0, 5.0) * 10).toInt() / 10.0

            recipe = Recipe(name, category, rating, duration, imageResId, instructions, videos, ingredients)

            val writableDb = helper.writableDatabase
            val values = ContentValues().apply {
                put("name", name)
                put("category", category)
                put("rating", rating)
                put("duration", duration)
                put("imageResId", imageResId)
            }
            writableDb.insert("recipe", null, values)
            writableDb.close()

            return recipe
        }
    }
}