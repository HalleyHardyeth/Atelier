package id.ac.binus.dessertapp

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import id.ac.binus.dessertapp.Utils.CountryUtil.getCountryCode
import id.ac.binus.dessertapp.adapter.CategoriesAdapter
import id.ac.binus.dessertapp.model.Category

class CategoryPage : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_category_page)

        val recyclerView: RecyclerView = findViewById(R.id.recyclerCategory)
        val ivBack: ImageView = findViewById(R.id.ivBack)

        ivBack.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
        }

        val categoryList = mutableListOf<Category>()
        val adapter = CategoriesAdapter(categoryList) { categoryName ->
            val intent = Intent(this, RecipePage::class.java)
            intent.putExtra("category_name", categoryName)
            startActivity(intent)
        }
        recyclerView.layoutManager = GridLayoutManager(this, 3)
        recyclerView.adapter = adapter

        val url = "https://www.themealdb.com/api/json/v1/1/list.php?a=list"
        val requestQueue = Volley.newRequestQueue(this)

        val jsonObjectRequest = JsonObjectRequest(Request.Method.GET, url, null,
            { response ->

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
}