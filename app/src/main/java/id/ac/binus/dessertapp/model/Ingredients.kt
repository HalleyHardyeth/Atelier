package id.ac.binus.dessertapp.model

import kotlinx.android.parcel.Parcelize
import android.os.Parcelable

@Parcelize
data class Ingredients(
    val name: String,
    val gram: String,
) : Parcelable

