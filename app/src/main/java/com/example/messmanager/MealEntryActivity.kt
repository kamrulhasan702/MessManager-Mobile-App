package com.example.messmanager

import android.app.DatePickerDialog
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MealEntryActivity : AppCompatActivity() {

    private lateinit var backBtn: ImageView
    private lateinit var dateEt: EditText
    private lateinit var mealMemberContainer: LinearLayout
    private lateinit var saveMealBtn: Button

    private val calendar = Calendar.getInstance()
    private var messCode = ""

    data class MemberMeal(
        val uid: String,
        val name: String,
        var morning: Double = 0.0,
        var lunch: Double = 0.0,
        var dinner: Double = 0.0
    )

    private val memberList = ArrayList<MemberMeal>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_meal_entry)

        backBtn = findViewById(R.id.backBtn)
        dateEt = findViewById(R.id.dateEt)
        mealMemberContainer = findViewById(R.id.mealMemberContainer)
        saveMealBtn = findViewById(R.id.saveMealBtn)

        updateDate()

        backBtn.setOnClickListener {
            finish()
        }

        dateEt.setOnClickListener {
            DatePickerDialog(
                this,
                { _, year, month, day ->
                    calendar.set(year, month, day)
                    updateDate()
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        loadMembers()

        saveMealBtn.setOnClickListener {
            saveMeals()
        }
    }

    private fun loadMembers() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val db = FirebaseDatabase.getInstance().reference

        db.child("users")
            .child(uid)
            .child("messCode")
            .get()
            .addOnSuccessListener { snap ->

                messCode = snap.value?.toString() ?: ""

                if (messCode.isEmpty()) {
                    Toast.makeText(this, "No Mess Found", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                db.child("mess")
                    .child(messCode)
                    .child("members")
                    .get()
                    .addOnSuccessListener { memberSnap ->

                        mealMemberContainer.removeAllViews()
                        memberList.clear()

                        for (item in memberSnap.children) {
                            val memberUid = item.key ?: continue
                            val name = item.child("name").value?.toString() ?: "Unknown"

                            val member = MemberMeal(memberUid, name)
                            memberList.add(member)
                            addMemberCard(member)
                        }
                    }
            }
    }

    private fun addMemberCard(member: MemberMeal) {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(28, 24, 28, 28)
        card.setBackgroundResource(R.drawable.meal_card_bg)

        val cardParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        cardParams.setMargins(0, 0, 0, 26)
        card.layoutParams = cardParams

        val topRow = LinearLayout(this)
        topRow.orientation = LinearLayout.HORIZONTAL
        topRow.gravity = Gravity.CENTER_VERTICAL

        val nameTxt = TextView(this)
        nameTxt.text = member.name
        nameTxt.setTextColor(Color.WHITE)
        nameTxt.textSize = 22f
        nameTxt.setTypeface(null, Typeface.BOLD)

        val totalTxt = TextView(this)
        totalTxt.text = "Total: 0"
        totalTxt.setTextColor(Color.WHITE)
        totalTxt.textSize = 22f
        totalTxt.setTypeface(null, Typeface.BOLD)

        topRow.addView(
            nameTxt,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        topRow.addView(totalTxt)

        card.addView(topRow)

        val labelRow = LinearLayout(this)
        labelRow.orientation = LinearLayout.HORIZONTAL
        labelRow.gravity = Gravity.CENTER
        labelRow.setPadding(0, 28, 0, 10)

        labelRow.addView(
            createLabel("Breakfast"),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )

        labelRow.addView(
            createLabel("Lunch"),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )

        labelRow.addView(
            createLabel("Dinner"),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )

        card.addView(labelRow)

        val mealRow = LinearLayout(this)
        mealRow.orientation = LinearLayout.HORIZONTAL
        mealRow.gravity = Gravity.CENTER

        mealRow.addView(
            createMealBox {
                member.morning = it
                updateTotal(member, totalTxt)
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )

        mealRow.addView(
            createMealBox {
                member.lunch = it
                updateTotal(member, totalTxt)
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )

        mealRow.addView(
            createMealBox {
                member.dinner = it
                updateTotal(member, totalTxt)
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )

        card.addView(mealRow)

        mealMemberContainer.addView(card)
    }

    private fun createLabel(text: String): TextView {
        val label = TextView(this)
        label.text = text
        label.setTextColor(Color.parseColor("#CBD5E1"))
        label.textSize = 16f
        label.gravity = Gravity.CENTER

        return label
    }

    private fun createMealBox(
        onChange: (Double) -> Unit
    ): LinearLayout {

        var value = 0.0

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER

        val minusBtn = TextView(this)
        minusBtn.text = "-"
        minusBtn.gravity = Gravity.CENTER
        minusBtn.textSize = 24f
        minusBtn.includeFontPadding = false
        minusBtn.setTypeface(null, Typeface.BOLD)
        minusBtn.setTextColor(Color.WHITE)
        minusBtn.setBackgroundResource(R.drawable.meal_round_btn)

        val valueTxt = TextView(this)
        valueTxt.text = "0"
        valueTxt.gravity = Gravity.CENTER
        valueTxt.textSize = 22f
        valueTxt.includeFontPadding = false
        valueTxt.setTextColor(Color.WHITE)
        valueTxt.setTypeface(null, Typeface.BOLD)
        valueTxt.setBackgroundResource(R.drawable.meal_value_bg)

        val plusBtn = TextView(this)
        plusBtn.text = "+"
        plusBtn.gravity = Gravity.CENTER
        plusBtn.textSize = 24f
        plusBtn.includeFontPadding = false
        plusBtn.setTypeface(null, Typeface.BOLD)
        plusBtn.setTextColor(Color.WHITE)
        plusBtn.setBackgroundResource(R.drawable.meal_round_btn)

        minusBtn.setOnClickListener {
            if (value > 0) {
                value -= 0.5
                valueTxt.text = formatMeal(value)
                onChange(value)
            }
        }

        plusBtn.setOnClickListener {
            value += 0.5
            valueTxt.text = formatMeal(value)
            onChange(value)
        }

        row.addView(
            minusBtn,
            LinearLayout.LayoutParams(70, 70)
        )

        row.addView(
            valueTxt,
            LinearLayout.LayoutParams(105, 70)
        )

        row.addView(
            plusBtn,
            LinearLayout.LayoutParams(70, 70)
        )

        return row
    }

    private fun updateTotal(
        member: MemberMeal,
        totalTxt: TextView
    ) {
        val total =
            member.morning +
                    member.lunch +
                    member.dinner

        totalTxt.text =
            "Total: ${formatMeal(total)}"
    }

    private fun saveMeals() {
        if (messCode.isEmpty()) {
            Toast.makeText(this, "No Mess Found", Toast.LENGTH_SHORT).show()
            return
        }

        val db = FirebaseDatabase.getInstance().reference
        val date = dateEt.text.toString()

        var addedMealTotal = 0.0

        for (member in memberList) {
            val total =
                member.morning +
                        member.lunch +
                        member.dinner

            if (total <= 0.0) {
                continue
            }

            addedMealTotal += total

            val mealMap =
                hashMapOf<String, Any>(
                    "memberUid" to member.uid,
                    "memberName" to member.name,
                    "date" to date,
                    "morning" to member.morning,
                    "lunch" to member.lunch,
                    "dinner" to member.dinner,
                    "totalMeal" to total
                )

            db.child("meals")
                .child(messCode)
                .child(member.uid)
                .child(date)
                .setValue(mealMap)

            val memberRef =
                db.child("mess")
                    .child(messCode)
                    .child("members")
                    .child(member.uid)

            memberRef.child("totalMeal")
                .get()
                .addOnSuccessListener { snap ->

                    val oldMeal =
                        snap.value?.toString()
                            ?.toDoubleOrNull() ?: 0.0

                    memberRef.child("totalMeal")
                        .setValue(oldMeal + total)
                }
        }

        if (addedMealTotal <= 0.0) {
            Toast.makeText(this, "No Meal Added", Toast.LENGTH_SHORT).show()
            return
        }

        db.child("mess")
            .child(messCode)
            .child("totalMeal")
            .get()
            .addOnSuccessListener { snap ->

                val oldTotalMeal =
                    snap.value?.toString()
                        ?.toDoubleOrNull() ?: 0.0

                db.child("mess")
                    .child(messCode)
                    .child("totalMeal")
                    .setValue(oldTotalMeal + addedMealTotal)
                    .addOnSuccessListener {

                        Toast.makeText(
                            this,
                            "Meal Saved Successfully",
                            Toast.LENGTH_SHORT
                        ).show()

                        finish()
                    }
            }
    }

    private fun updateDate() {
        val format =
            SimpleDateFormat(
                "dd MMM yyyy",
                Locale.getDefault()
            )

        dateEt.setText(
            format.format(calendar.time)
        )
    }

    private fun formatMeal(value: Double): String {
        return if (value % 1 == 0.0) {
            value.toInt().toString()
        } else {
            value.toString()
        }
    }
}