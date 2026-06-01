package com.example.messmanager

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class MembersActivity : AppCompatActivity() {

    private lateinit var backBtn: ImageView
    private lateinit var membersContainer: LinearLayout

    private lateinit var db: DatabaseReference

    private var currentUid = ""
    private var messCode = ""
    private var isManager = false
    private var managerUid = ""

    // গ্লোবাল মিল রেট ভেরিয়েবল
    private var mealRate = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_members)

        backBtn = findViewById(R.id.backBtn)
        membersContainer = findViewById(R.id.membersContainer)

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
                    return@addOnSuccessListener
                }

                loadManagerAndMealRate()
            }
    }

    private fun loadManagerAndMealRate() {
        db.child("mess")
            .child(messCode)
            .get()
            .addOnSuccessListener { snap ->
                managerUid = snap.child("managerUid").value?.toString() ?: ""
                isManager = managerUid == currentUid

                // ডাটাবেজ থেকে mealRate বা meal_rate রিড করার চেষ্টা
                val rateValue = snap.child("mealRate").value
                    ?: snap.child("meal_rate").value
                    ?: "0.0"

                mealRate = rateValue.toString().toDoubleOrNull() ?: 0.0

                loadMembers()
            }
    }

    private fun loadMembers() {
        db.child("mess")
            .child(messCode)
            .child("members")
            .addValueEventListener(object : ValueEventListener {

                override fun onDataChange(snapshot: DataSnapshot) {
                    membersContainer.removeAllViews()

                    for (memberSnap in snapshot.children) {
                        val uid = memberSnap.key ?: continue

                        // ১. প্রথমে মেস মেম্বার নোড থেকে ডাটা খোঁজার চেষ্টা
                        var deposit = memberSnap.child("deposit").value?.toString()?.toDoubleOrNull()
                            ?: memberSnap.child("totalDeposit").value?.toString()?.toDoubleOrNull()

                        var meal = memberSnap.child("meal").value?.toString()?.toDoubleOrNull()
                            ?: memberSnap.child("totalMeal").value?.toString()?.toDoubleOrNull()

                        db.child("users")
                            .child(uid)
                            .get()
                            .addOnSuccessListener { userSnap ->

                                val name = userSnap.child("name").value?.toString()
                                    ?: memberSnap.child("name").value?.toString()
                                    ?: "Unknown"

                                val email = userSnap.child("email").value?.toString()
                                    ?: "No Email"

                                // ২. যদি মেস নোডে ডাটা না থাকে, তবে ইউজার নোড থেকে চেক করবে
                                if (deposit == null) {
                                    deposit = userSnap.child("deposit").value?.toString()?.toDoubleOrNull()
                                        ?: userSnap.child("totalDeposit").value?.toString()?.toDoubleOrNull() ?: 0.0
                                }
                                if (meal == null) {
                                    meal = userSnap.child("meal").value?.toString()?.toDoubleOrNull()
                                        ?: userSnap.child("totalMeal").value?.toString()?.toDoubleOrNull() ?: 0.0
                                }

                                val role = if (uid == managerUid) "Manager" else "Member"

                                // কার্ড জেনারেট করা
                                addMemberCard(
                                    uid,
                                    name,
                                    email,
                                    role,
                                    deposit ?: 0.0,
                                    meal ?: 0.0
                                )
                            }
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun addMemberCard(
        uid: String,
        name: String,
        email: String,
        role: String,
        deposit: Double,
        meal: Double
    ) {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(35, 30, 35, 30)
        card.setBackgroundColor(Color.parseColor("#0F172A"))

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 0, 0, 24)
        card.layoutParams = params

        // মেম্বার নেম টেক্সট
        val nameTxt = TextView(this)
        nameTxt.text = "👤 $name"
        nameTxt.setTextColor(Color.WHITE)
        nameTxt.textSize = 22f
        nameTxt.setTypeface(null, Typeface.BOLD)
        card.addView(nameTxt)

        // ইমেইল টেক্সট
        val emailTxt = TextView(this)
        emailTxt.text = "📧 $email"
        emailTxt.setTextColor(Color.parseColor("#94A3B8"))
        emailTxt.textSize = 15f
        emailTxt.setPadding(0, 8, 0, 8)
        card.addView(emailTxt)

        // ডাইনামিক ব্যালেন্স ক্যালকুলেশন লজিক
        val totalCost = meal * mealRate
        val actualBalance = deposit - totalCost

        // তথ্য প্রদর্শনের টেক্সটভিউ
        val infoTxt = TextView(this)
        infoTxt.text = "Deposit: ${String.format("%.1f", deposit)} ৳\nMeal: $meal\nBalance: ${String.format("%.1f", actualBalance)} ৳"
        infoTxt.setTextColor(Color.parseColor("#CBD5E1"))
        infoTxt.textSize = 16f
        infoTxt.setLineSpacing(1.2f, 1.2f)
        infoTxt.setPadding(0, 10, 0, 10)
        card.addView(infoTxt)

        // রোল টেক্সট (ম্যানেজার/মেম্বার)
        val roleTxt = TextView(this)
        roleTxt.text = if (role == "Manager") "👑 Manager" else "👤 Member"
        roleTxt.setTextColor(
            if (role == "Manager") Color.parseColor("#38BDF8") else Color.parseColor("#64748B")
        )
        roleTxt.textSize = 15f
        roleTxt.setPadding(0, 8, 0, 0)
        card.addView(roleTxt)

        // ম্যানেজার প্রিভিলেজ: মেম্বার রিমুভ বাটন
        if (isManager && uid != currentUid) {
            val deleteBtn = TextView(this)
            deleteBtn.text = "🗑 Remove Member"
            deleteBtn.gravity = Gravity.CENTER
            deleteBtn.setTextColor(Color.WHITE)
            deleteBtn.textSize = 16f
            deleteBtn.setTypeface(null, Typeface.BOLD)
            deleteBtn.setPadding(20, 24, 20, 24)
            deleteBtn.setBackgroundColor(Color.parseColor("#EF4444"))

            val btnParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            btnParams.setMargins(0, 24, 0, 0)
            deleteBtn.layoutParams = btnParams

            deleteBtn.setOnClickListener {
                confirmDeleteMember(uid, name)
            }
            card.addView(deleteBtn)
        }

        membersContainer.addView(card)
    }

    private fun confirmDeleteMember(uid: String, name: String) {
        AlertDialog.Builder(this)
            .setTitle("Remove Member")
            .setMessage("Are you sure you want to remove $name from this mess?")
            .setPositiveButton("Remove") { _, _ ->
                deleteMember(uid)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteMember(uid: String) {
        db.child("mess")
            .child(messCode)
            .child("members")
            .child(uid)
            .removeValue()
            .addOnSuccessListener {
                db.child("users")
                    .child(uid)
                    .child("messCode")
                    .setValue("")

                Toast.makeText(this, "Member removed successfully", Toast.LENGTH_SHORT).show()
            }
    }
}