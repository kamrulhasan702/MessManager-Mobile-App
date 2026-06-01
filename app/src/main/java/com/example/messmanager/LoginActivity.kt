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

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    private lateinit var emailEt: EditText
    private lateinit var passwordEt: EditText
    private lateinit var loginBtn: Button
    private lateinit var registerText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()

        emailEt = findViewById(R.id.emailEt)
        passwordEt = findViewById(R.id.passwordEt)
        loginBtn = findViewById(R.id.loginBtn)
        registerText = findViewById(R.id.registerText)

        checkLogin()

        loginBtn.setOnClickListener {
            val email = emailEt.text.toString().trim()
            val password = passwordEt.text.toString().trim()

            if (email.isEmpty()) {
                emailEt.error = "Enter Email"
                emailEt.requestFocus()
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                passwordEt.error = "Enter Password"
                passwordEt.requestFocus()
                return@setOnClickListener
            }

            loginUser(email, password)
        }

        registerText.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun loginUser(email: String, password: String) {
        loginBtn.isEnabled = false
        loginBtn.text = "Please wait..."

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->

                loginBtn.isEnabled = true
                loginBtn.text = "Login"

                if (task.isSuccessful) {
                    val uid = auth.currentUser?.uid ?: return@addOnCompleteListener

                    FirebaseDatabase.getInstance().reference
                        .child("users")
                        .child(uid)
                        .child("messCode")
                        .get()
                        .addOnSuccessListener { snap ->
                            val messCode = snap.value?.toString() ?: ""

                            if (messCode.isEmpty()) {
                                startActivity(Intent(this, MessSetupActivity::class.java))
                            } else {
                                startActivity(Intent(this, DashboardActivity::class.java))
                            }

                            finish()
                        }

                } else {
                    Toast.makeText(
                        this,
                        task.exception?.message,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    private fun checkLogin() {
        val uid = auth.currentUser?.uid ?: return

        FirebaseDatabase.getInstance().reference
            .child("users")
            .child(uid)
            .child("messCode")
            .get()
            .addOnSuccessListener { snap ->
                val messCode = snap.value?.toString() ?: ""

                if (messCode.isEmpty()) {
                    startActivity(Intent(this, MessSetupActivity::class.java))
                } else {
                    startActivity(Intent(this, DashboardActivity::class.java))
                }

                finish()
            }
    }
}