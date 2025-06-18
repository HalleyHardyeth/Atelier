package id.ac.binus.dessertapp

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Patterns
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import com.bumptech.glide.Glide
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage

class EditProfile : AppCompatActivity() {

    private lateinit var profileImage: ImageView
    private lateinit var imagePickerLauncher: ActivityResultLauncher<Intent>
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_edit_profile)

        val edtUsername: EditText = findViewById(R.id.edtUsername)
        val edtEmail: EditText = findViewById(R.id.edtEmail)
        val edtOldPassword: EditText = findViewById(R.id.edtOldPassword)
        val edtNewPassword: EditText = findViewById(R.id.edtNewPassword)
        val btnSave: AppCompatButton = findViewById(R.id.btnSave)
        val tvChange: TextView = findViewById(R.id.tvChange)
        val ivBack: ImageView = findViewById(R.id.ivBack)

        profileImage = findViewById(R.id.profileImage)
        val user = auth.currentUser ?: return
        val uid = user.uid

        // Load user data
        db.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                val username = document.getString("username") ?: "User"
                val email = document.getString("email") ?: "email@example.com"
                val profileImageUrl = document.getString("profileImageUrl")

                edtUsername.setText(username)
                edtEmail.setText(email)

                if (!profileImageUrl.isNullOrEmpty()) {
                    Glide.with(this)
                        .load(profileImageUrl)
                        .into(profileImage)
                }
            }

        // Back button
        ivBack.setOnClickListener { finish() }

        // Image picker
        imagePickerLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            val imageUri: Uri? = result.data?.data
            if (result.resultCode == RESULT_OK && imageUri != null) {
                profileImage.setImageURI(imageUri)
                val imageRef = storage.reference.child("profile_images/$uid.jpg")

                imageRef.putFile(imageUri)
                    .addOnSuccessListener {
                        imageRef.downloadUrl.addOnSuccessListener { uri ->
                            db.collection("users").document(uid)
                                .update("profileImageUrl", uri.toString())
                            Toast.makeText(this, "Image updated", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Failed to upload image", Toast.LENGTH_SHORT).show()
                    }
            }
        }

        // Change image button
        tvChange.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK).apply {
                type = "image/*"
            }
            imagePickerLauncher.launch(intent)
        }

        // Save profile changes
        btnSave.setOnClickListener {
            val newUsername = edtUsername.text.toString().trim()
            val newEmail = edtEmail.text.toString().trim()
            val oldPassword = edtOldPassword.text.toString()
            val newPassword = edtNewPassword.text.toString()

            if (newUsername.isEmpty() || newEmail.isEmpty() || oldPassword.isEmpty()) {
                Toast.makeText(this, "Please fill required fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
                Toast.makeText(this, "Invalid email format", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            AlertDialog.Builder(this)
                .setTitle("Confirm Changes")
                .setMessage("Are you sure you want to update your profile?")
                .setPositiveButton("Yes") { _, _ ->
                    val credential = EmailAuthProvider.getCredential(user.email!!, oldPassword)
                    user.reauthenticate(credential)
                        .addOnSuccessListener {
                            if (newEmail != user.email) {
                                user.verifyBeforeUpdateEmail(newEmail)
                                    .addOnSuccessListener {
                                        updateFirestore(uid, newUsername, newEmail)
                                    }
                                    .addOnFailureListener {
                                        Toast.makeText(this, "Email update failed: ${it.message}", Toast.LENGTH_SHORT).show()
                                    }
                            } else {
                                updateFirestore(uid, newUsername, newEmail)
                            }

                            if (newPassword.isNotEmpty()) {
                                user.updatePassword(newPassword)
                                    .addOnSuccessListener {
                                        Toast.makeText(this, "Password updated", Toast.LENGTH_SHORT).show()
                                    }
                                    .addOnFailureListener {
                                        Toast.makeText(this, "Password update failed: ${it.message}", Toast.LENGTH_SHORT).show()
                                    }
                            }
                        }
                        .addOnFailureListener {
                            Toast.makeText(this, "Auth failed: ${it.message}", Toast.LENGTH_SHORT).show()
                        }
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun updateFirestore(uid: String, username: String, email: String) {
        val updates = mapOf(
            "username" to username,
            "email" to email
        )

        db.collection("users").document(uid).update(updates)
            .addOnSuccessListener {
                Toast.makeText(this, "Profile updated successfully", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to update Firestore: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
