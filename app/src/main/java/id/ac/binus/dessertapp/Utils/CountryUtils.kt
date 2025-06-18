package id.ac.binus.dessertapp.Utils

object CountryUtil {
    fun getCountryCode(area: String): String {
        return when (area) {
            "American" -> "us"
            "British" -> "gb"
            "Canadian" -> "ca"
            "Chinese" -> "cn"
            "Croatian" -> "hr"
            "Dutch" -> "nl"
            "Egyptian" -> "eg"
            "Filipino" -> "ph"
            "French" -> "fr"
            "Greek" -> "gr"
            "Indian" -> "in"
            "Irish" -> "ie"
            "Italian" -> "it"
            "Jamaican" -> "jm"
            "Japanese" -> "jp"
            "Kenyan" -> "ke"
            "Malaysian" -> "my"
            "Mexican" -> "mx"
            "Moroccan" -> "ma"
            "Polish" -> "pl"
            "Portuguese" -> "pt"
            "Russian" -> "ru"
            "Spanish" -> "es"
            "Thai" -> "th"
            "Tunisian" -> "tn"
            "Turkish" -> "tr"
            "Vietnamese" -> "vn"
            else -> "un" // unknown / default
        }
    }
}
