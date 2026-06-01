package com.example.messmanager

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import android.app.AlertDialog

class DashboardActivity : AppCompatActivity() {

    private lateinit var userNameTxt: TextView
    private lateinit var userRoleTxt: TextView
    private lateinit var dashboardProfile: ImageView

    private lateinit var totalDepositTxt: TextView
    private lateinit var totalMealTxt: TextView

    private lateinit var mealRateTxt: TextView

    private lateinit var totalCostTxt: TextView
    private lateinit var balanceTxt: TextView

    private lateinit var memberContainer: LinearLayout
    private lateinit var drawerMenu: LinearLayout

    private lateinit var db: DatabaseReference

    private var currentUid = ""
    private var currentMessCode = ""
    private var isManager = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        db = FirebaseDatabase.getInstance().reference
        currentUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""

        userNameTxt = findViewById(R.id.userNameTxt)
        userRoleTxt = findViewById(R.id.userRoleTxt)
        dashboardProfile = findViewById(R.id.dashboardProfile)

        totalDepositTxt = findViewById(R.id.totalDepositTxt)
        totalMealTxt = findViewById(R.id.totalMealTxt)
        mealRateTxt = findViewById(R.id.mealRateTxt)
        totalCostTxt = findViewById(R.id.totalCostTxt)
        balanceTxt = findViewById(R.id.balanceTxt)

        memberContainer = findViewById(R.id.memberContainer)
        drawerMenu = findViewById(R.id.drawerMenu)

        val menuBtn = findViewById<TextView>(R.id.menuBtn)
        val closeDrawerBtn = findViewById<TextView>(R.id.closeDrawerBtn)
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)

        menuBtn.setOnClickListener {
            drawerMenu.visibility = View.VISIBLE
        }

        closeDrawerBtn.setOnClickListener {
            drawerMenu.visibility = View.GONE
        }

        loadProfileImage()
        loadUserData()

        bottomNav.selectedItemId = R.id.nav_home

        bottomNav.setOnItemSelectedListener {
            when (it.itemId) {
                R.id.nav_home -> true

                R.id.nav_profile -> {
                    startActivity(Intent(this, ProfileActivity::class.java))
                    true
                }

                R.id.nav_notification -> {
                    startActivity(Intent(this, NotificationActivity::class.java))
                    true
                }

                else -> false
            }
        }

        findViewById<TextView>(R.id.menuHome).setOnClickListener {
            drawerMenu.visibility = View.GONE
        }

        findViewById<TextView>(R.id.menuDeposit).setOnClickListener {
            drawerMenu.visibility = View.GONE

            if (isManager) {
                startActivity(Intent(this, DepositActivity::class.java))
            } else {
                Toast.makeText(this, "Only manager can access", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<TextView>(R.id.menuMeal).setOnClickListener {
            drawerMenu.visibility = View.GONE

            if (isManager) {
                startActivity(Intent(this, MealEntryActivity::class.java))
            } else {
                Toast.makeText(this, "Only manager can access", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<TextView>(R.id.menuCost).setOnClickListener {
            drawerMenu.visibility = View.GONE

            if (isManager) {
                startActivity(Intent(this, AddCostActivity::class.java))
            } else {
                Toast.makeText(this, "Only manager can access", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<TextView>(R.id.menuMembers).setOnClickListener {
            drawerMenu.visibility = View.GONE
            Toast.makeText(this, "Members coming soon", Toast.LENGTH_SHORT).show()
        }

        findViewById<TextView>(R.id.menuJoinMess).setOnClickListener {
            drawerMenu.visibility = View.GONE
            startActivity(Intent(this, MessSetupActivity::class.java))
        }

        findViewById<TextView>(R.id.menuMembers).setOnClickListener {

            drawerMenu.visibility = View.GONE

            startActivity(
                Intent(
                    this,
                    MembersActivity::class.java
                )
            )
        }
        findViewById<TextView>(R.id.menuChangeManager).setOnClickListener {

            drawerMenu.visibility = View.GONE

            startActivity(
                Intent(
                    this,
                    ChangeManagerActivity::class.java
                )
            )
        }
        findViewById<TextView>(R.id.menuDeleteMess).setOnClickListener {
            drawerMenu.visibility = View.GONE

            if (isManager) {
                AlertDialog.Builder(this)
                    .setTitle("Reset Mess")
                    .setMessage("All members will be removed and all deposits, meals, costs and balances will be reset to 0.\n\nAre you sure?")
                    .setPositiveButton("Yes, Reset") { _, _ ->
                        resetMess()
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            } else {
                Toast.makeText(this, "Only manager can reset mess", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadProfileImage() {
        val imageUri = getSharedPreferences("profile", MODE_PRIVATE)
            .getString("image", null)

        if (imageUri != null) {
            Glide.with(this)
                .load(Uri.parse(imageUri))
                .circleCrop()
                .into(dashboardProfile)
        }
    }

    private fun loadUserData() {
        db.child("users")
            .child(currentUid)
            .addValueEventListener(object : ValueEventListener {

                override fun onDataChange(snapshot: DataSnapshot) {
                    val name = snapshot.child("name").value?.toString() ?: "User"

                    currentMessCode = snapshot.child("messCode").value?.toString() ?: ""

                    userNameTxt.text = name

                    if (currentMessCode.isNotEmpty()) {
                        checkManager()
                        loadSummary()
                        loadMembers()
                    } else {
                        userRoleTxt.text = "No Mess"
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun checkManager() {
        db.child("mess")
            .child(currentMessCode)
            .child("managerUid")
            .addValueEventListener(object : ValueEventListener {

                override fun onDataChange(snapshot: DataSnapshot) {
                    val managerUid = snapshot.value?.toString() ?: ""

                    if (managerUid == currentUid) {
                        isManager = true
                        userRoleTxt.text = "Manager • $currentMessCode"
                    } else {
                        isManager = false
                        userRoleTxt.text = "Member"
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun loadSummary() {
        db.child("mess")
            .child(currentMessCode)
            .addValueEventListener(object : ValueEventListener {

                override fun onDataChange(snapshot: DataSnapshot) {
                    val totalDeposit =
                        snapshot.child("totalDeposit").value?.toString()?.toDoubleOrNull() ?: 0.0

                    val totalMeal =
                        snapshot.child("totalMeal").value?.toString()?.toDoubleOrNull() ?: 0.0

                    val totalCost =
                        snapshot.child("totalCost").value?.toString()?.toDoubleOrNull() ?: 0.0
                    val mealRate =
                        if (totalMeal > 0) {
                            totalCost / totalMeal
                        } else {
                            0.0
                        }
                    val balance =
                        totalDeposit - totalCost

                    totalDepositTxt.text = "Total Deposit: $totalDeposit ৳"
                    totalMealTxt.text = "Total Meal: $totalMeal"
                    mealRateTxt.text = "Meal Rate: %.2f ৳".format(mealRate)
                    totalCostTxt.text = "Total Cost: $totalCost ৳"
                    balanceTxt.text = "Balance: $balance ৳"

                    db.child("mess")
                        .child(currentMessCode)
                        .child("messBalance")
                        .setValue(balance)
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun loadMembers() {
        db.child("mess")
            .child(currentMessCode)
            .child("members")
            .addValueEventListener(object : ValueEventListener {

                override fun onDataChange(snapshot: DataSnapshot) {
                    memberContainer.removeAllViews()

                    for (memberSnap in snapshot.children) {
                        val name = memberSnap.child("name").value?.toString() ?: "Unknown"
                        val deposit = memberSnap.child("totalDeposit").value?.toString() ?: "0"
                        val meal = memberSnap.child("totalMeal").value?.toString() ?: "0"
                        val balance = memberSnap.child("balance").value?.toString() ?: "0"

                        createMemberCard(name, deposit, meal, balance)
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun createMemberCard(
        name: String,
        deposit: String,
        meal: String,
        balance: String
    ) {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(30, 30, 30, 30)
        card.setBackgroundColor(Color.parseColor("#0F172A"))

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 0, 0, 22)
        card.layoutParams = params

        val nameTxt = TextView(this)
        nameTxt.text = name
        nameTxt.textSize = 20f
        nameTxt.setTextColor(Color.WHITE)
        nameTxt.setTypeface(null, android.graphics.Typeface.BOLD)

        val infoTxt = TextView(this)
        infoTxt.text =
            "\nDeposit: $deposit ৳" +
                    "\nMeal: $meal" +
                    "\nBalance: $balance ৳"

        infoTxt.textSize = 16f
        infoTxt.setTextColor(Color.parseColor("#CBD5E1"))
        infoTxt.gravity = Gravity.START

        card.addView(nameTxt)
        card.addView(infoTxt)
        memberContainer.addView(card)
    }
    private fun resetMess() {
        if (currentMessCode.isEmpty()) {
            Toast.makeText(this, "No mess found", Toast.LENGTH_SHORT).show()
            return
        }

        db.child("mess")
            .child(currentMessCode)
            .child("members")
            .get()
            .addOnSuccessListener { membersSnap ->

                for (memberSnap in membersSnap.children) {
                    val uid = memberSnap.key ?: continue

                    if (uid != currentUid) {
                        db.child("users")
                            .child(uid)
                            .child("messCode")
                            .setValue("")

                        db.child("mess")
                            .child(currentMessCode)
                            .child("members")
                            .child(uid)
                            .removeValue()
                    }
                }

                val updates = hashMapOf<String, Any>(
                    "totalDeposit" to 0,
                    "totalMeal" to 0,
                    "totalCost" to 0,
                    "messBalance" to 0,
                    "members/$currentUid/totalDeposit" to 0,
                    "members/$currentUid/totalMeal" to 0,
                    "members/$currentUid/balance" to 0,
                    "members/$currentUid/role" to "Manager"
                )

                db.child("mess")
                    .child(currentMessCode)
                    .updateChildren(updates)
                    .addOnSuccessListener {

                        db.child("deposits")
                            .child(currentMessCode)
                            .removeValue()

                        db.child("meals")
                            .child(currentMessCode)
                            .removeValue()

                        db.child("costs")
                            .child(currentMessCode)
                            .removeValue()

                        Toast.makeText(
                            this,
                            "Mess reset successfully",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
            }
    }
}