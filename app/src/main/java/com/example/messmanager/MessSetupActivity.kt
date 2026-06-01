package com.example.messmanager

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import kotlin.random.Random

class MessSetupActivity : AppCompatActivity() {

    private lateinit var messNameEt: EditText
    private lateinit var messCodeEt: EditText

    private lateinit var createMessBtn: Button
    private lateinit var joinMessBtn: Button

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_mess_setup)

        auth = FirebaseAuth.getInstance()

        messNameEt =
            findViewById(R.id.messNameEt)

        messCodeEt =
            findViewById(R.id.messCodeEt)

        createMessBtn =
            findViewById(R.id.createMessBtn)

        joinMessBtn =
            findViewById(R.id.joinMessBtn)

        createMessBtn.setOnClickListener {

            createMess()
        }

        joinMessBtn.setOnClickListener {

            joinMess()
        }
    }

    private fun createMess() {

        val messName =
            messNameEt.text.toString().trim()

        if (messName.isEmpty()) {

            messNameEt.error =
                "Enter mess name"

            messNameEt.requestFocus()

            return
        }

        createMessBtn.isEnabled = false
        createMessBtn.text = "Please wait..."

        val uid =
            auth.currentUser?.uid ?: return

        val db =
            FirebaseDatabase.getInstance()
                .reference

        val messCode =
            Random.nextInt(
                1000,
                9999
            ).toString()

        db.child("users")
            .child(uid)
            .get()
            .addOnSuccessListener { userSnap ->

                val userName =
                    userSnap.child("name")
                        .value?.toString()
                        ?: "User"

                val messMap =
                    HashMap<String, Any>()

                messMap["messName"] =
                    messName

                messMap["messCode"] =
                    messCode

                messMap["managerUid"] =
                    uid

                messMap["totalDeposit"] =
                    0

                messMap["totalMeal"] =
                    0

                messMap["totalCost"] =
                    0

                messMap["messBalance"] =
                    0

                db.child("mess")
                    .child(messCode)
                    .setValue(messMap)
                    .addOnSuccessListener {

                        val memberMap =
                            HashMap<String, Any>()

                        memberMap["name"] =
                            userName

                        memberMap["role"] =
                            "Manager"

                        memberMap["totalDeposit"] =
                            0

                        memberMap["totalMeal"] =
                            0

                        memberMap["balance"] =
                            0

                        db.child("mess")
                            .child(messCode)
                            .child("members")
                            .child(uid)
                            .setValue(memberMap)

                        db.child("users")
                            .child(uid)
                            .child("messCode")
                            .setValue(messCode)

                        createMessBtn.isEnabled =
                            true

                        createMessBtn.text =
                            "Create Mess"

                        Toast.makeText(
                            this,
                            "Mess Created\nCode: $messCode",
                            Toast.LENGTH_LONG
                        ).show()

                        startActivity(
                            Intent(
                                this,
                                DashboardActivity::class.java
                            )
                        )

                        finish()
                    }
            }
    }

    private fun joinMess() {

        val messCode =
            messCodeEt.text.toString().trim()

        if (messCode.isEmpty()) {

            messCodeEt.error =
                "Enter mess code"

            messCodeEt.requestFocus()

            return
        }

        joinMessBtn.isEnabled = false
        joinMessBtn.text = "Please wait..."

        val uid =
            auth.currentUser?.uid ?: return

        val db =
            FirebaseDatabase.getInstance()
                .reference

        db.child("mess")
            .child(messCode)
            .get()
            .addOnSuccessListener { snapshot ->

                if (!snapshot.exists()) {

                    joinMessBtn.isEnabled =
                        true

                    joinMessBtn.text =
                        "Join Mess"

                    Toast.makeText(
                        this,
                        "Invalid mess code",
                        Toast.LENGTH_SHORT
                    ).show()

                    return@addOnSuccessListener
                }

                db.child("users")
                    .child(uid)
                    .get()
                    .addOnSuccessListener { userSnap ->

                        val userName =
                            userSnap.child("name")
                                .value?.toString()
                                ?: "User"

                        val memberMap =
                            HashMap<String, Any>()

                        memberMap["name"] =
                            userName

                        memberMap["role"] =
                            "Member"

                        memberMap["totalDeposit"] =
                            0

                        memberMap["totalMeal"] =
                            0

                        memberMap["balance"] =
                            0

                        db.child("mess")
                            .child(messCode)
                            .child("members")
                            .child(uid)
                            .setValue(memberMap)

                        db.child("users")
                            .child(uid)
                            .child("messCode")
                            .setValue(messCode)

                        joinMessBtn.isEnabled =
                            true

                        joinMessBtn.text =
                            "Join Mess"

                        Toast.makeText(
                            this,
                            "Joined Successfully",
                            Toast.LENGTH_SHORT
                        ).show()

                        startActivity(
                            Intent(
                                this,
                                DashboardActivity::class.java
                            )
                        )

                        finish()
                    }
            }
    }
}