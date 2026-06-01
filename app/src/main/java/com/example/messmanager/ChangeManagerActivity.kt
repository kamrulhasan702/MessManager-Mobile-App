package com.example.messmanager

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import android.view.Gravity
class ChangeManagerActivity : AppCompatActivity() {

    private lateinit var backBtn: ImageView
    private lateinit var memberContainer: LinearLayout

    private lateinit var db: DatabaseReference

    private var currentUid = ""
    private var messCode = ""
    private var currentManagerUid = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_change_manager)

        backBtn = findViewById(R.id.backBtn)
        memberContainer = findViewById(R.id.memberContainer)

        db = FirebaseDatabase.getInstance().reference
        currentUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""

        backBtn.setOnClickListener {
            finish()
        }

        loadMessCode()
    }

    private fun loadMessCode() {
        db.child("users")
            .child(currentUid)
            .child("messCode")
            .get()
            .addOnSuccessListener { snap ->

                messCode = snap.value?.toString() ?: ""

                if (messCode.isEmpty()) {
                    Toast.makeText(this, "No Mess Found", Toast.LENGTH_SHORT).show()
                    finish()
                    return@addOnSuccessListener
                }

                loadCurrentManager()
            }
    }

    private fun loadCurrentManager() {
        db.child("mess")
            .child(messCode)
            .child("managerUid")
            .get()
            .addOnSuccessListener { snap ->

                currentManagerUid = snap.value?.toString() ?: ""

                if (currentManagerUid != currentUid) {
                    Toast.makeText(this, "Only current manager can change manager", Toast.LENGTH_SHORT).show()
                    finish()
                    return@addOnSuccessListener
                }

                loadMembers()
            }
    }

    private fun loadMembers() {
        db.child("mess")
            .child(messCode)
            .child("members")
            .get()
            .addOnSuccessListener { membersSnap ->

                memberContainer.removeAllViews()

                for (memberSnap in membersSnap.children) {
                    val uid = memberSnap.key ?: continue

                    db.child("users")
                        .child(uid)
                        .get()
                        .addOnSuccessListener { userSnap ->

                            val name =
                                userSnap.child("name").value?.toString()
                                    ?: memberSnap.child("name").value?.toString()
                                    ?: "Unknown"

                            val email =
                                userSnap.child("email").value?.toString()
                                    ?: "No Email"

                            addMemberCard(uid, name, email)
                        }
                }
            }
    }

    private fun addMemberCard(
        uid: String,
        name: String,
        email: String
    ) {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(28, 24, 28, 24)
        card.setBackgroundColor(Color.parseColor("#0F172A"))

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 0, 0, 20)
        card.layoutParams = params

        val nameTxt = TextView(this)
        nameTxt.text = if (uid == currentManagerUid) "👑 $name" else "👤 $name"
        nameTxt.setTextColor(Color.WHITE)
        nameTxt.textSize = 22f
        nameTxt.setTypeface(null, Typeface.BOLD)

        val emailTxt = TextView(this)
        emailTxt.text = "📧 $email"
        emailTxt.setTextColor(Color.parseColor("#CBD5E1"))
        emailTxt.textSize = 16f
        emailTxt.setPadding(0, 10, 0, 0)

        val roleTxt = TextView(this)
        roleTxt.text = if (uid == currentManagerUid) "Current Manager" else "Member"
        roleTxt.setTextColor(
            if (uid == currentManagerUid) Color.parseColor("#38BDF8")
            else Color.parseColor("#94A3B8")
        )
        roleTxt.textSize = 16f
        roleTxt.setPadding(0, 8, 0, 0)

        card.addView(nameTxt)
        card.addView(emailTxt)
        card.addView(roleTxt)

        if (uid != currentManagerUid) {

            val selectBtn = TextView(this)

            selectBtn.text = "Make Manager"
            selectBtn.setTextColor(Color.parseColor("#EF4444"))
            selectBtn.textSize = 18f
            selectBtn.setTypeface(null, Typeface.BOLD)
            selectBtn.setPadding(0, 20, 0, 0)

            val btnParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )

            btnParams.setMargins(0, 18, 0, 0)
            selectBtn.layoutParams = btnParams

            selectBtn.setOnClickListener {
                confirmChangeManager(uid, name)
            }

            card.addView(selectBtn)
        }

        memberContainer.addView(card)
    }

    private fun confirmChangeManager(
        newManagerUid: String,
        name: String
    ) {
        AlertDialog.Builder(this)
            .setTitle("Change Manager")
            .setMessage("Make $name the new manager?")
            .setPositiveButton("Yes") { _, _ ->
                changeManager(newManagerUid)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun changeManager(newManagerUid: String) {
        db.child("mess")
            .child(messCode)
            .child("managerUid")
            .setValue(newManagerUid)
            .addOnSuccessListener {

                Toast.makeText(
                    this,
                    "Manager changed successfully",
                    Toast.LENGTH_SHORT
                ).show()

                finish()
            }
    }
}