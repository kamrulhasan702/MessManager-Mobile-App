package com.example.messmanager

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import java.text.SimpleDateFormat
import java.util.*

class AddCostActivity : AppCompatActivity() {

    private lateinit var titleEt: EditText
    private lateinit var amountEt: EditText
    private lateinit var dateEt: EditText
    private lateinit var saveCostBtn: Button
    private lateinit var backBtn: ImageView

    private val calendar = Calendar.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_cost)

        titleEt = findViewById(R.id.titleEt)
        amountEt = findViewById(R.id.amountEt)
        dateEt = findViewById(R.id.dateEt)
        saveCostBtn = findViewById(R.id.saveCostBtn)
        backBtn = findViewById(R.id.backBtn)

        updateDate()

        backBtn.setOnClickListener {
            finish()
        }

        dateEt.setOnClickListener {

            DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->

                    calendar.set(year, month, dayOfMonth)
                    updateDate()

                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)

            ).show()
        }

        saveCostBtn.setOnClickListener {
            saveCost()
        }
    }

    private fun updateDate() {

        val sdf = SimpleDateFormat(
            "dd MMM yyyy",
            Locale.getDefault()
        )

        dateEt.setText(
            sdf.format(calendar.time)
        )
    }

    private fun saveCost() {

        val title =
            titleEt.text.toString().trim()

        val amountText =
            amountEt.text.toString().trim()

        val date =
            dateEt.text.toString().trim()

        if (title.isEmpty()) {

            titleEt.error = "Enter Cost Title"
            return
        }

        if (amountText.isEmpty()) {

            amountEt.error = "Enter Amount"
            return
        }

        val amount =
            amountText.toDouble()

        val uid =
            FirebaseAuth.getInstance()
                .currentUser?.uid ?: return

        val db =
            FirebaseDatabase.getInstance().reference

        db.child("users")
            .child(uid)
            .child("messCode")
            .get()
            .addOnSuccessListener { snapshot ->

                val messCode =
                    snapshot.value?.toString() ?: ""

                if (messCode.isEmpty()) {

                    Toast.makeText(
                        this,
                        "Mess not found",
                        Toast.LENGTH_SHORT
                    ).show()

                    return@addOnSuccessListener
                }

                val costId =
                    db.child("costs")
                        .child(messCode)
                        .push()
                        .key ?: return@addOnSuccessListener

                val costMap =
                    hashMapOf<String, Any>(
                        "costId" to costId,
                        "title" to title,
                        "amount" to amount,
                        "date" to date,
                        "addedBy" to uid,
                        "timestamp" to System.currentTimeMillis()
                    )

                db.child("costs")
                    .child(messCode)
                    .child(costId)
                    .setValue(costMap)
                    .addOnSuccessListener {

                        updateTotalCost(
                            messCode,
                            amount
                        )
                    }
            }
    }

    private fun updateTotalCost(
        messCode: String,
        amount: Double
    ) {

        val messRef =
            FirebaseDatabase.getInstance()
                .reference
                .child("mess")
                .child(messCode)

        messRef.child("totalCost")
            .get()
            .addOnSuccessListener {

                val oldCost =
                    it.value?.toString()
                        ?.toDoubleOrNull() ?: 0.0

                val newCost =
                    oldCost + amount

                messRef.child("totalCost")
                    .setValue(newCost)
                    .addOnSuccessListener {

                        Toast.makeText(
                            this,
                            "Cost Added Successfully",
                            Toast.LENGTH_SHORT
                        ).show()

                        finish()
                    }
            }
    }
}