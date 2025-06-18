package id.ac.binus.dessertapp.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import id.ac.binus.dessertapp.R
import id.ac.binus.dessertapp.Utils.CountryUtil.getCountryCode
import id.ac.binus.dessertapp.model.Category

class CategoriesAdapter(private val items: List<Category>, private val onItemClick: (String) -> Unit) :
    RecyclerView.Adapter<CategoriesAdapter.CategoriesViewHolder>() {

    inner class CategoriesViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageView: ImageView = itemView.findViewById(R.id.ivCategory)
        val textView: TextView = itemView.findViewById(R.id.tvCategory)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoriesViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_categories, parent, false)
        return CategoriesViewHolder(view)
    }

//    override fun onBindViewHolder(holder: CategoriesViewHolder, position: Int) {
//        val item = items[position]
//        holder.textView.text = item.name
//
//        Glide.with(holder.itemView.context)
//            .load(item.imageResId)
//            .into(holder.imageView)
//    }

    override fun onBindViewHolder(holder: CategoriesViewHolder, position: Int) {
        val item = items[position]
        holder.textView.text = item.name

        val imageUrl = item.imageResId

        if (item.name == "All") {
            // Load gambar lokal khusus untuk kategori All
            val context = holder.itemView.context
            val resId = context.resources.getIdentifier(item.imageResId, "drawable", context.packageName)
            holder.imageView.setImageResource(resId)
        } else if (!imageUrl.isNullOrEmpty() && imageUrl.startsWith("http")) {
            Glide.with(holder.itemView.context)
                .load(imageUrl)
                .into(holder.imageView)
        } else {
            // Jika tidak ada image, tampilkan gambar bendera berdasarkan category name (area)
            val context = holder.itemView.context
            val countryCode = getCountryCode(item.name)

            val resourceId = context.resources.getIdentifier(
                "flag_$countryCode", "drawable", context.packageName
            )

            if (resourceId != 0) {
                Glide.with(context)
                    .load(resourceId)
                    .into(holder.imageView)
            } else {
                holder.imageView.setImageResource(R.drawable.user_1) // fallback image
            }
        }

        holder.itemView.setOnClickListener {
            onItemClick(item.name)
        }
    }



    override fun getItemCount() = items.size
}
