package com.example.messmanager

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class DepositActivity : AppCompatActivity() {

    private lateinit var backBtn: ImageView

    private lateinit var dateEt: EditText
    private lateinit var amountEt: EditText
    private lateinit var noteEt: EditText

    private lateinit var memberSpinner: Spinner
    private lateinit var depositBtn: Button

    private val calendar = Calendar.getInstance()

    private val memberNames = ArrayList<String>()
    private val memberUids = ArrayList<String>()

    private var messCode = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_deposit)

        backBtn = findViewById(R.id.backBtn)

        dateEt = findViewById(R.id.dateEt)
        amountEt = findViewById(R.id.amountEt)
        noteEt = findViewById(R.id.noteEt)

        memberSpinner =
            findViewById(R.id.memberSpinner)

        depositBtn =
            findViewById(R.id.depositBtn)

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

        depositBtn.setOnClickListener {

            saveDeposit()
        }
    }

    private fun loadMembers() {

        val uid =
            FirebaseAuth.getInstance()
                .currentUser?.uid ?: return

        val db =
            FirebaseDatabase.getInstance().reference

        db.child("users")
            .child(uid)
            .child("messCode")
            .get()
            .addOnSuccessListener { snap ->

                messCode =
                    snap.value?.toString() ?: ""

                if (messCode.isEmpty()) {

                    Toast.makeText(
                        this,
                        "No mess found",
                        Toast.LENGTH_SHORT
                    ).show()

                    return@addOnSuccessListener
                }

                db.child("mess")
                    .child(messCode)
                    .child("members")
                    .get()
                    .addOnSuccessListener { snapshot ->

                        memberNames.clear()
                        memberUids.clear()

                        for (memberSnap in snapshot.children) {

                            val memberUid =
                                memberSnap.key ?: continue

                            val memberName =
                                memberSnap.child("name")
                                    .value?.toString()
                                    ?: "Unknown"

                            memberNames.add(memberName)
                            memberUids.add(memberUid)
                        }

                        val adapter =
                            ArrayAdapter(
                                this,
                                android.R.layout.simple_spinner_dropdown_item,
                                memberNames
                            )

                        memberSpinner.adapter = adapter
                    }
            }
    }

    private fun saveDeposit() {

        val amountText =
            amountEt.text.toString().trim()

        val note =
            noteEt.text.toString().trim()

        if (amountText.isEmpty()) {

            amountEt.error =
                "Enter amount"

            amountEt.requestFocus()

            return
        }

        val amount =
            amountText.toDoubleOrNull()

        if (amount == null) {

            amountEt.error =
                "Invalid amount"

            amountEt.requestFocus()

            return
        }

        val position =
            memberSpinner.selectedItemPosition

        if (position < 0 ||
            position >= memberUids.size
        ) {

            Toast.makeText(
                this,
                "Select member",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val memberUid =
            memberUids[position]

        val memberName =
            memberNames[position]

        depositBtn.isEnabled = false
        depositBtn.text = "Please wait..."

        val db =
            FirebaseDatabase.getInstance().reference

        val depositId =
            db.child("deposits")
                .push()
                .key ?: return

        val depositMap =
            HashMap<String, Any>()

        depositMap["depositId"] =
            depositId

        depositMap["memberUid"] =
            memberUid

        depositMap["memberName"] =
            memberName

        depositMap["messCode"] =
            messCode

        depositMap["amount"] =
            amount

        depositMap["note"] =
            note

        depositMap["date"] =
            dateEt.text.toString()

        db.child("deposits")
            .child(depositId)
            .setValue(depositMap)
            .addOnSuccessListener {

                updateMemberDeposit(
                    memberUid,
                    amount
                )

                updateMessDeposit(amount)

                depositBtn.isEnabled = true
                depositBtn.text = "Deposit Now"

                Toast.makeText(
                    this,
                    "Deposit Successful",
                    Toast.LENGTH_SHORT
                ).show()

                amountEt.text.clear()
                noteEt.text.clear()
            }
            .addOnFailureListener {

                depositBtn.isEnabled = true
                depositBtn.text = "Deposit Now"

                Toast.makeText(
                    this,
                    it.message,
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun updateMemberDeposit(
        memberUid: String,
        amount: Double
    ) {

        val db =
            FirebaseDatabase.getInstance().reference

        val memberRef =
            db.child("mess")
                .child(messCode)
                .child("members")
                .child(memberUid)

        memberRef.child("totalDeposit")
            .get()
            .addOnSuccessListener { snap ->

                val oldDeposit =
                    snap.value?.toString()
                        ?.toDoubleOrNull() ?: 0.0

                memberRef.child("totalDeposit")
                    .setValue(
                        oldDeposit + amount
                    )
            }

        memberRef.child("balance")
            .get()
            .addOnSuccessListener { snap ->

                val oldBalance =
                    snap.value?.toString()
                        ?.toDoubleOrNull() ?: 0.0

                memberRef.child("balance")
                    .setValue(
                        oldBalance + amount
                    )
            }
    }

    private fun updateMessDeposit(
        amount: Double
    ) {

        val db =
            FirebaseDatabase.getInstance().reference

        val messRef =
            db.child("mess")
                .child(messCode)

        messRef.child("totalDeposit")
            .get()
            .addOnSuccessListener { snap ->

                val oldTotal =
                    snap.value?.toString()
                        ?.toDoubleOrNull() ?: 0.0

                messRef.child("totalDeposit")
                    .setValue(
                        oldTotal + amount
                    )
            }

        messRef.child("messBalance")
            .get()
            .addOnSuccessListener { snap ->

                val oldBalance =
                    snap.value?.toString()
                        ?.toDoubleOrNull() ?: 0.0

                messRef.child("messBalance")
                    .setValue(
                        oldBalance + amount
                    )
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
}