package id.ac.binus.dessertapp

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import id.ac.binus.dessertapp.adapter.DB
import id.ac.binus.dessertapp.adapter.DB.Companion.getOrCreateRecipe
import id.ac.binus.dessertapp.adapter.RecipeAdapter
import id.ac.binus.dessertapp.model.Ingredients
import id.ac.binus.dessertapp.model.Recipe

class RecipePage : AppCompatActivity() {
    private lateinit var recipeList: MutableList<Recipe>
    private lateinit var adapter: RecipeAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_recipe_page)

        val recyclerView: RecyclerView = findViewById(R.id.recyclerRecipe)
        val ivBack: ImageView = findViewById(R.id.ivBack)
        val titleText: TextView = findViewById(R.id.titleText)

        val categoryName = intent.getStringExtra("category_name") ?: "All"
        titleText.text = "$categoryName Recipes"

        recipeList = mutableListOf()
        adapter = RecipeAdapter(recipeList,
            onItemClick =  { recipe ->
                val intent = Intent(this, DetailPage::class.java)
                intent.putExtra("name", recipe.name)
                intent.putExtra("category", recipe.category)
                intent.putExtra("image", recipe.imageResId)
                intent.putExtra("rating", recipe.rating)
                intent.putExtra("duration", recipe.duration)
                intent.putExtra("instructions", recipe.instructions)
                intent.putExtra("videos", recipe.videos)
                intent.putParcelableArrayListExtra("ingredients", ArrayList(recipe.ingredients))
                startActivity(intent)
            },
            onFavoriteClick = { recipe ->
                toggleFavorite(recipe)
            }
        )
        recyclerView.layoutManager = GridLayoutManager(this,2)
        recyclerView.adapter = adapter

        if (categoryName == "All") {
            fetchRecipes(recipeList, adapter)
        } else {
            fetchDessertsByArea(categoryName, recipeList, adapter)
        }

        ivBack.setOnClickListener {
            val intent = Intent(this, CategoryPage::class.java)
            startActivity(intent)
        }
    }

    private fun toggleFavorite(recipe: Recipe) {
        val user = FirebaseAuth.getInstance().currentUser
        val db = FirebaseFirestore.getInstance()

        if (user != null) {
            val uid = user.uid
            val favRef = db.collection("favorite").document(uid).collection("recipes").document(recipe.name)

            favRef.get().addOnSuccessListener { document ->
                if (document.exists()) {
                    favRef.delete().addOnSuccessListener {
                        recipe.isFavorite = false
                        adapter.notifyDataSetChanged() // refresh
                    }
                } else {
                    val favorite = hashMapOf(
                        "name" to recipe.name,
                        "image" to recipe.imageResId,
                        "category" to recipe.category,
                        "duration" to recipe.duration,
                        "rating" to recipe.rating
                    )
                    favRef.set(favorite).addOnSuccessListener {
                        recipe.isFavorite = true
                        adapter.notifyDataSetChanged()
                    }
                }
            }
        }
    }

    private fun fetchRecipes(recipeList: MutableList<Recipe>, adapter: RecipeAdapter) {
        val requestQueue = Volley.newRequestQueue(this)
        val user = FirebaseAuth.getInstance().currentUser
        val db = FirebaseFirestore.getInstance()

        recipeList.clear()
        adapter.notifyDataSetChanged()

        val url = "https://www.themealdb.com/api/json/v1/1/filter.php?c=Dessert"

        val jsonObjectRequest = JsonObjectRequest(Request.Method.GET, url, null,
            { response ->
                val meals = response.optJSONArray("meals")
                if (meals != null) {
                    val fetchedRecipes = mutableListOf<Recipe>()

                    for (i in 0 until meals.length()) {
                        val meal = meals.getJSONObject(i)
                        val idMeal = meal.getString("idMeal")
                        val detailUrl = "https://www.themealdb.com/api/json/v1/1/lookup.php?i=$idMeal"

                        val detailRequest = JsonObjectRequest(Request.Method.GET, detailUrl, null,
                            { detailResponse ->
                                val detailMeal = detailResponse.getJSONArray("meals").getJSONObject(0)

                                val name = detailMeal.optString("strMeal", "")
                                val imageResId = detailMeal.optString("strMealThumb", "")
                                val instructions = detailMeal.optString("strInstructions", "")
                                val videos = detailMeal.optString("strYoutube", "")
                                val category = detailMeal.optString("strCategory", "")

                                val ingredientsList = mutableListOf<Ingredients>()
                                for (index in 1..20) {
                                    val ingredient = detailMeal.optString("strIngredient$index", "").trim()
                                    val measure = detailMeal.optString("strMeasure$index", "").trim()
                                    if (ingredient.isNotEmpty() && ingredient != "null") {
                                        ingredientsList.add(Ingredients(name = ingredient, gram = measure))
                                    }
                                }

                                if (category.equals("Dessert", ignoreCase = true)) {
                                    val recipe = getOrCreateRecipe(this, name, category, imageResId, instructions, videos, ingredientsList)
                                    fetchedRecipes.add(recipe)
                                }

                                // Cek apakah sudah selesai semua
                                if (fetchedRecipes.size == meals.length() || i == meals.length() - 1) {
                                    if (user != null) {
                                        db.collection("favorite").document(user.uid).collection("recipes")
                                            .get().addOnSuccessListener { favorites ->
                                                val favoriteNames = favorites.map { it.id }
                                                for (recipeItem in fetchedRecipes) {
                                                    if (recipeItem.name in favoriteNames) {
                                                        recipeItem.isFavorite = true
                                                    }
                                                }
                                                recipeList.addAll(fetchedRecipes)
                                                adapter.notifyDataSetChanged()
                                            }
                                    } else {
                                        recipeList.addAll(fetchedRecipes)
                                        adapter.notifyDataSetChanged()
                                    }
                                }
                            },
                            { it.printStackTrace() }
                        )
                        requestQueue.add(detailRequest)
                    }
                }
            },
            { error -> error.printStackTrace() }
        )

        requestQueue.add(jsonObjectRequest)
    }


    private fun fetchDessertsByArea (area: String, recipeList: MutableList<Recipe>, adapter: RecipeAdapter) {
        val url = "https://www.themealdb.com/api/json/v1/1/filter.php?a=$area"
        val requestQueue = Volley.newRequestQueue(this)
        val user = FirebaseAuth.getInstance().currentUser
        val db = FirebaseFirestore.getInstance()

        recipeList.clear()
        adapter.notifyDataSetChanged()

        val jsonObjectRequest = JsonObjectRequest(Request.Method.GET, url, null,
            { response ->
                val meals = response.optJSONArray("meals")
                if (meals != null) {
                    val fetchedRecipes = mutableListOf<Recipe>()

                    for (i in 0 until meals.length()) {
                        val meal = meals.getJSONObject(i)
                        val idMeal = meal.getString("idMeal")
                        val detailUrl = "https://www.themealdb.com/api/json/v1/1/lookup.php?i=$idMeal"

                        val detailRequest = JsonObjectRequest(Request.Method.GET, detailUrl, null,
                            { detailResponse ->
                                val detailMeal = detailResponse.getJSONArray("meals").getJSONObject(0)

                                val name = detailMeal.optString("strMeal", "")
                                val imageResId = detailMeal.optString("strMealThumb", "")
                                val instructions = detailMeal.optString("strInstructions", "")
                                val videos = detailMeal.optString("strYoutube", "")
                                val category = detailMeal.optString("strCategory", "")
                                val areaResponse = detailMeal.optString("strArea", "")

                                val ingredientsList = mutableListOf<Ingredients>()
                                for (index in 1..20) {
                                    val ingredient = detailMeal.optString("strIngredient$index", "").trim()
                                    val measure = detailMeal.optString("strMeasure$index", "").trim()
                                    if (ingredient.isNotEmpty() && ingredient != "null") {
                                        ingredientsList.add(Ingredients(name = ingredient, gram = measure))
                                    }
                                }

                                if (category.equals("Dessert", ignoreCase = true)) {
                                    val recipe = DB.getOrCreateRecipe(
                                        this,
                                        name,
                                        category,
                                        imageResId,
                                        instructions,
                                        videos,
                                        ingredientsList
                                    )
                                    fetchedRecipes.add(recipe)
                                }

                                // Cek apakah ini item terakhir untuk render
                                if (fetchedRecipes.size == meals.length() || i == meals.length() - 1) {
                                    if (user != null) {
                                        db.collection("favorite").document(user.uid).collection("recipes")
                                            .get().addOnSuccessListener { favorites ->
                                                val favoriteNames = favorites.map { it.id }
                                                for (recipeItem in fetchedRecipes) {
                                                    if (recipeItem.name in favoriteNames) {
                                                        recipeItem.isFavorite = true
                                                    }
                                                }
                                                recipeList.addAll(fetchedRecipes)
                                                adapter.notifyDataSetChanged()
                                            }
                                    } else {
                                        recipeList.addAll(fetchedRecipes)
                                        adapter.notifyDataSetChanged()
                                    }
                                }
                            },
                            { error -> error.printStackTrace() }
                        )
                        requestQueue.add(detailRequest)
                    }
                }
            },
            { error -> error.printStackTrace() }
        )

        requestQueue.add(jsonObjectRequest)
    }
}