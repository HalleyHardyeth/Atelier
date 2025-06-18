package id.ac.binus.dessertapp

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import id.ac.binus.dessertapp.Utils.CountryUtil.getCountryCode
import id.ac.binus.dessertapp.adapter.CategoryAdapter
import id.ac.binus.dessertapp.adapter.DB.Companion.getOrCreateRecipe
import id.ac.binus.dessertapp.adapter.RecipeAdapter
import id.ac.binus.dessertapp.model.Category
import id.ac.binus.dessertapp.model.Ingredients
import id.ac.binus.dessertapp.model.Recipe

class MainActivity : AppCompatActivity() {
    private lateinit var recipeList: MutableList<Recipe>
    private lateinit var adapter2: RecipeAdapter
    private lateinit var adapter: CategoryAdapter
    private val handler = Handler(Looper.getMainLooper())
    private var searchRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        val recyclerView: RecyclerView = findViewById(R.id.recyclerCategory)
        val recyclerRecipe: RecyclerView = findViewById(R.id.recyclerRecipe)
        val ivHome: ImageView = findViewById(R.id.ivHome)
        val seeAllCat: TextView = findViewById(R.id.seeAllCat)
        val ivCategory: ImageView = findViewById(R.id.ivCategory)
        val ivProfile: ImageView = findViewById(R.id.ivProfile)
        val tvUser: TextView = findViewById(R.id.tvUser)
        val edtSearch: EditText = findViewById(R.id.edtSearch)
        val ivFavorite: ImageView = findViewById(R.id.ivFavorite)
        val tvRecipes: TextView = findViewById(R.id.tvRecipes)

        ivFavorite.setOnClickListener {
            val intent = Intent(this, FavoritePage::class.java)
            startActivity(intent)
        }

        val categoryList = mutableListOf<Category>()
        adapter = CategoryAdapter(categoryList) { categoryName ->
            if (categoryName == "All") {
                fetchRecipes("", recipeList, adapter2)
                tvRecipes.text = "All Recipes"
            } else {
                fetchDessertsByArea(categoryName, recipeList, adapter2)
                tvRecipes.text = "$categoryName Recipes"
            }
        }
        recyclerView.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        recyclerView.adapter = adapter

        recipeList = mutableListOf()
        adapter2 = RecipeAdapter(recipeList,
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

        recyclerRecipe.layoutManager = GridLayoutManager(this, 2)
        recyclerRecipe.adapter = adapter2

        fetchRecipes("", recipeList, adapter2)
        fetchCategories(categoryList, adapter)

        edtSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val keyword = s.toString().trim()

                searchRunnable?.let { handler.removeCallbacks(it) }
                searchRunnable = Runnable {
                    fetchRecipes(keyword, recipeList, adapter2)
                }
                handler.postDelayed(searchRunnable!!, 500) // tunggu 500ms
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })



        val user = FirebaseAuth.getInstance().currentUser
        if (user != null) {
            val uid = user.uid
            val db = FirebaseFirestore.getInstance()
            val docRef = db.collection("users").document(uid)

            docRef.get().addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val username = document.getString("username") ?: "User"
                    tvUser.text = "Hi, $username"
                } else {
                    tvUser.text = "Hi, User"
                }
            }.addOnFailureListener {
                tvUser.text = "Hi, User"
            }
        } else {
            tvUser.text = "Hi, User"
        }

        ivProfile.setOnClickListener {
            val intent = Intent(this, Profile::class.java)
            startActivity(intent)
        }

        ivCategory.setOnClickListener {
            val intent = Intent(this, CategoryPage::class.java)
            startActivity(intent)
        }

        seeAllCat.setOnClickListener {
            val intent = Intent(this, CategoryPage::class.java)
            startActivity(intent)
        }

        ivHome.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
        }
    }

    override fun onStart() {
        super.onStart()
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            startActivity(Intent(this, LoginPage::class.java))
            finish()
        }
    }

    private fun fetchRecipes(keyword: String, recipeList: MutableList<Recipe>, adapter: RecipeAdapter) {
        val requestQueue = Volley.newRequestQueue(this)
        val user = FirebaseAuth.getInstance().currentUser
        val db = FirebaseFirestore.getInstance()

        recipeList.clear()
        adapter.notifyDataSetChanged()

        val url = if (keyword.isBlank()) {
            "https://www.themealdb.com/api/json/v1/1/filter.php?c=Dessert"
        } else {
            "https://www.themealdb.com/api/json/v1/1/search.php?s=$keyword"
        }

        val jsonObjectRequest = JsonObjectRequest(Request.Method.GET, url, null,
            { response ->
                val meals = response.optJSONArray("meals")
                if (meals != null) {
                    val fetchedRecipes = mutableListOf<Recipe>()

                    for (i in 0 until meals.length()) {
                        val meal = meals.getJSONObject(i)

                        if (keyword.isBlank()) {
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

                                        if (fetchedRecipes.size == meals.length()) {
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
                                    }
                                },
                                { it.printStackTrace() }
                            )
                            requestQueue.add(detailRequest)

                        } else {
                            val name = meal.optString("strMeal", "")
                            val imageResId = meal.optString("strMealThumb", "")
                            val instructions = meal.optString("strInstructions", "")
                            val videos = meal.optString("strYoutube", "")
                            val category = meal.optString("strCategory", "")

                            val ingredientsList = mutableListOf<Ingredients>()
                            for (index in 1..20) {
                                val ingredient = meal.optString("strIngredient$index", "").trim()
                                val measure = meal.optString("strMeasure$index", "").trim()
                                if (ingredient.isNotEmpty() && ingredient != "null") {
                                    ingredientsList.add(Ingredients(name = ingredient, gram = measure))
                                }
                            }

                            if (category.equals("Dessert", ignoreCase = true)) {
                                val recipe = getOrCreateRecipe(this, name, category, imageResId, instructions, videos, ingredientsList)
                                fetchedRecipes.add(recipe)
                            }

                            if (i == meals.length() - 1) {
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
                        }
                    }
                }
            },
            { error -> error.printStackTrace() }
        )

        requestQueue.add(jsonObjectRequest)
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
                        adapter2.notifyDataSetChanged() // refresh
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
                        adapter2.notifyDataSetChanged()
                    }
                }
            }
        }
    }

private fun fetchCategories(categoryList: MutableList<Category>, adapter: CategoryAdapter) {
    val url = "https://www.themealdb.com/api/json/v1/1/list.php?a=list"
    val requestQueue = Volley.newRequestQueue(this)

    val jsonObjectRequest = JsonObjectRequest(Request.Method.GET, url, null,
        { response ->
            categoryList.clear()

            val allCategory = Category(name = "All", imageResId = "allrecipe") // image kosong, bisa diisi icon lokal
            categoryList.add(allCategory)

            val areas = response.getJSONArray("meals")
            val allowedAreas = listOf("American", "British", "Canadian", "Croatian", "French", "Greek", "Italian", "Malaysian", "Polish", "Portuguese", "Russian", "Tunisian")

            for (i in 0 until areas.length()) {
                val areaObj = areas.getJSONObject(i)
                val name = areaObj.getString("strArea")

                // Hanya tambahkan area yang ada di daftar allowedAreas
                if (name in allowedAreas) {
                    val countryCode = getCountryCode(name).lowercase()
                    val imageResId = "https://flagcdn.com/w320/$countryCode.png"

                    val categoryObj = Category(
                        name = name,
                        imageResId = imageResId
                    )
                    categoryList.add(categoryObj)
                }
            }
            adapter.notifyDataSetChanged()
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
                                    val recipe = getOrCreateRecipe(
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
