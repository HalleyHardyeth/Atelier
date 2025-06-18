package id.ac.binus.dessertapp.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import id.ac.binus.dessertapp.R
import id.ac.binus.dessertapp.model.Recipe

class RecipeAdapter(private val items: List<Recipe>, private val onItemClick: (Recipe) -> Unit, private val onFavoriteClick: (Recipe) -> Unit) :
    RecyclerView.Adapter<RecipeAdapter.RecipeViewHolder>(){

    inner class RecipeViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivRecipe: ImageView = view.findViewById(R.id.ivRecipe)
        val tvTimer: TextView = view.findViewById(R.id.tvTimer)
        val txtRating: TextView = view.findViewById(R.id.txtRating)
        val tvNameRecipe: TextView = view.findViewById(R.id.tvNameRecipe)
        val tvCategory: TextView = view.findViewById(R.id.tvCategory)
        val tvFav: ImageView = view.findViewById(R.id.tvFav)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecipeViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_recipe, parent, false)
        return RecipeViewHolder(view)
    }

    override fun onBindViewHolder(holder: RecipeViewHolder, position: Int) {
        val item = items[position]
        holder.tvNameRecipe.text = item.name
        holder.tvCategory.text = item.category
        holder.txtRating.text = "${item.rating}"
        holder.tvTimer.text = "${item.duration}"

        Glide.with(holder.itemView.context)
            .load(item.imageResId)
            .into(holder.ivRecipe)

//        holder.itemView.setOnClickListener {
//            onItemClick(item)
//        }

        if (item.isFavorite) {
            holder.tvFav.setBackgroundResource(R.drawable.fav_red)
        } else {
            holder.tvFav.setBackgroundResource(R.drawable.favorite2)
        }

        holder.itemView.setOnClickListener {
            onItemClick(item)
        }

        holder.tvFav.setOnClickListener {
            onFavoriteClick(item)
        }
    }

    override fun getItemCount() = items.size
}