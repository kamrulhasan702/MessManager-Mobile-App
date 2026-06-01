package com.example.messmanager

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    private lateinit var nameEt: EditText
    private lateinit var emailEt: EditText
    private lateinit var passwordEt: EditText

    private lateinit var registerBtn: Button
    private lateinit var loginTxt: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_register)

        auth = FirebaseAuth.getInstance()

        nameEt =
            findViewById(R.id.nameEt)

        emailEt =
            findViewById(R.id.emailEt)

        passwordEt =
            findViewById(R.id.passwordEt)

        registerBtn =
            findViewById(R.id.registerBtn)

        loginTxt =
            findViewById(R.id.loginTxt)

        registerBtn.setOnClickListener {

            validateData()
        }

        loginTxt.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    LoginActivity::class.java
                )
            )

            finish()
        }
    }

    private fun validateData() {

        val name =
            nameEt.text.toString().trim()

        val email =
            emailEt.text.toString().trim()

        val password =
            passwordEt.text.toString().trim()

        if (name.isEmpty()) {

            nameEt.error =
                "Enter your name"

            nameEt.requestFocus()

            return
        }

        if (email.isEmpty()) {

            emailEt.error =
                "Enter your email"

            emailEt.requestFocus()

            return
        }

        if (password.isEmpty()) {

            passwordEt.error =
                "Enter password"

            passwordEt.requestFocus()

            return
        }

        if (password.length < 6) {

            passwordEt.error =
                "Minimum 6 characters"

            passwordEt.requestFocus()

            return
        }

        registerUser(
            name,
            email,
            password
        )
    }

    private fun registerUser(
        name: String,
        email: String,
        password: String
    ) {

        registerBtn.isEnabled = false

        registerBtn.text =
            "Please wait..."

        auth.createUserWithEmailAndPassword(
            email,
            password
        ).addOnCompleteListener { task ->

            if (task.isSuccessful) {

                val uid =
                    auth.currentUser?.uid ?: ""

                val userMap =
                    HashMap<String, Any>()

                userMap["uid"] =
                    uid

                userMap["name"] =
                    name

                userMap["email"] =
                    email

                userMap["messCode"] =
                    ""

                userMap["profileImage"] =
                    ""

                FirebaseDatabase
                    .getInstance()
                    .reference
                    .child("users")
                    .child(uid)
                    .setValue(userMap)

                    .addOnSuccessListener {

                        registerBtn.isEnabled =
                            true

                        registerBtn.text =
                            "Create Account"

                        Toast.makeText(
                            this,
                            "Registration Successful",
                            Toast.LENGTH_SHORT
                        ).show()

                        startActivity(
                            Intent(
                                this,
                                MessSetupActivity::class.java
                            )
                        )

                        finish()
                    }

            } else {

                registerBtn.isEnabled =
                    true

                registerBtn.text =
                    "Create Account"

                Toast.makeText(
                    this,
                    task.exception?.message,
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}