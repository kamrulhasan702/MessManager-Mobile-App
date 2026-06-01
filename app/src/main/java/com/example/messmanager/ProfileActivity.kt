package com.example.messmanager

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class ProfileActivity : AppCompatActivity() {

    private lateinit var profileImage: ImageView

    private lateinit var nameTxt: TextView
    private lateinit var emailTxt: TextView

    private lateinit var editNameBtn: LinearLayout
    private lateinit var editEmailBtn: LinearLayout
    private lateinit var editPassBtn: LinearLayout

    private lateinit var logoutBtn: Button

    private lateinit var bottomNav: BottomNavigationView

    private lateinit var auth: FirebaseAuth

    private var imageUri: Uri? = null

    companion object {

        const val PICK_IMAGE = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(
            R.layout.activity_profile
        )

        auth = FirebaseAuth.getInstance()

        profileImage =
            findViewById(R.id.profileImage)

        nameTxt =
            findViewById(R.id.nameTxt)

        emailTxt =
            findViewById(R.id.emailTxt)

        editNameBtn =
            findViewById(R.id.editNameBtn)

        editEmailBtn =
            findViewById(R.id.editEmailBtn)

        editPassBtn =
            findViewById(R.id.editPassBtn)

        logoutBtn =
            findViewById(R.id.logoutBtn)

        bottomNav =
            findViewById(R.id.bottomNav)

        loadUserData()

        loadProfileImage()

        profileImage.setOnClickListener {

            pickImage()
        }

        editNameBtn.setOnClickListener {

            changeName()
        }

        editEmailBtn.setOnClickListener {

            changeEmail()
        }

        editPassBtn.setOnClickListener {

            changePassword()
        }

        logoutBtn.setOnClickListener {

            auth.signOut()

            startActivity(
                Intent(
                    this,
                    LoginActivity::class.java
                )
            )

            finish()
        }

        bottomNav.selectedItemId =
            R.id.nav_profile

        bottomNav.setOnItemSelectedListener {

            when (it.itemId) {

                R.id.nav_home -> {

                    startActivity(
                        Intent(
                            this,
                            DashboardActivity::class.java
                        )
                    )

                    finish()

                    true
                }

                R.id.nav_notification -> {

                    startActivity(
                        Intent(
                            this,
                            NotificationActivity::class.java
                        )
                    )

                    finish()

                    true
                }

                R.id.nav_profile -> {

                    true
                }

                else -> false
            }
        }
    }

    private fun loadUserData() {

        val uid =
            auth.currentUser?.uid ?: return

        FirebaseDatabase.getInstance()
            .reference
            .child("users")
            .child(uid)
            .get()
            .addOnSuccessListener {

                val name =
                    it.child("name")
                        .value?.toString()
                        ?: "User"

                val email =
                    it.child("email")
                        .value?.toString()
                        ?: "No Email"

                nameTxt.text = name
                emailTxt.text = email
            }
    }

    private fun changeName() {

        val editText =
            EditText(this)

        editText.hint =
            "Enter new name"

        AlertDialog.Builder(this)
            .setTitle("Edit Name")
            .setView(editText)

            .setPositiveButton(
                "Save"
            ) { _, _ ->

                val newName =
                    editText.text.toString()
                        .trim()

                if (newName.isNotEmpty()) {

                    val uid =
                        auth.currentUser?.uid
                            ?: return@setPositiveButton

                    FirebaseDatabase
                        .getInstance()
                        .reference
                        .child("users")
                        .child(uid)
                        .child("name")
                        .setValue(newName)

                    nameTxt.text =
                        newName

                    Toast.makeText(
                        this,
                        "Name Updated",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            .setNegativeButton(
                "Cancel",
                null
            )

            .show()
    }

    private fun changeEmail() {

        val editText =
            EditText(this)

        editText.hint =
            "Enter new email"

        AlertDialog.Builder(this)
            .setTitle("Change Email")
            .setView(editText)

            .setPositiveButton(
                "Save"
            ) { _, _ ->

                val newEmail =
                    editText.text.toString()
                        .trim()

                if (newEmail.isNotEmpty()) {

                    auth.currentUser
                        ?.updateEmail(newEmail)
                        ?.addOnSuccessListener {

                            val uid =
                                auth.currentUser?.uid
                                    ?: return@addOnSuccessListener

                            FirebaseDatabase
                                .getInstance()
                                .reference
                                .child("users")
                                .child(uid)
                                .child("email")
                                .setValue(newEmail)

                            emailTxt.text =
                                newEmail

                            Toast.makeText(
                                this,
                                "Email Updated",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                }
            }

            .setNegativeButton(
                "Cancel",
                null
            )

            .show()
    }

    private fun changePassword() {

        val editText =
            EditText(this)

        editText.hint =
            "Enter new password"

        AlertDialog.Builder(this)
            .setTitle("Change Password")
            .setView(editText)

            .setPositiveButton(
                "Save"
            ) { _, _ ->

                val newPass =
                    editText.text.toString()
                        .trim()

                if (newPass.length >= 6) {

                    auth.currentUser
                        ?.updatePassword(newPass)
                        ?.addOnSuccessListener {

                            Toast.makeText(
                                this,
                                "Password Updated",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                }
            }

            .setNegativeButton(
                "Cancel",
                null
            )

            .show()
    }

    private fun pickImage() {

        val intent =
            Intent(
                Intent.ACTION_PICK,
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            )

        startActivityForResult(
            intent,
            PICK_IMAGE
        )
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {

        super.onActivityResult(
            requestCode,
            resultCode,
            data
        )

        if (requestCode == PICK_IMAGE &&
            resultCode == RESULT_OK &&
            data != null
        ) {

            imageUri = data.data

            profileImage.setImageURI(
                imageUri
            )

            getSharedPreferences(
                "profile",
                MODE_PRIVATE
            ).edit()

                .putString(
                    "image",
                    imageUri.toString()
                )

                .apply()
        }
    }

    private fun loadProfileImage() {

        val image =
            getSharedPreferences(
                "profile",
                MODE_PRIVATE
            ).getString(
                "image",
                null
            )

        if (image != null) {

            Glide.with(this)
                .load(image)
                .circleCrop()
                .into(profileImage)
        }
    }
}