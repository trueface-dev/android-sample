package dev.trueface.sample

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView
import dev.trueface.liveness.TrueFaceLivenessActivity

class MainActivity : AppCompatActivity() {

    private lateinit var etBackendUrl: EditText
    private lateinit var etPublicKey: EditText
    private lateinit var etVerificationId: EditText
    private lateinit var etClientSecret: EditText
    private lateinit var tvResult: TextView
    private lateinit var cardResult: MaterialCardView

    private val livenessLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val status = result.data?.getStringExtra(TrueFaceLivenessActivity.RESULT_STATUS) ?: "approved"
            val decision = result.data?.getStringExtra(TrueFaceLivenessActivity.RESULT_DECISION) ?: "passed"
            showResult(true, "Verification Approved\nStatus: $status | Decision: $decision")
        } else {
            val status = result.data?.getStringExtra(TrueFaceLivenessActivity.RESULT_STATUS) ?: "failed"
            val decision = result.data?.getStringExtra(TrueFaceLivenessActivity.RESULT_DECISION) ?: "cancelled"
            showResult(false, "Verification Failed / Cancelled\nStatus: $status | Decision: $decision")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val rootScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.parseColor("#070913"))
            isFillViewport = true
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 64, 48, 64)
        }

        val tvTitle = TextView(this).apply {
            text = "TrueFace Liveness Sample"
            setTextColor(Color.WHITE)
            textSize = 22f
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        val tvSub = TextView(this).apply {
            text = "Android Native SDK Demo"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 48)
        }

        container.addView(tvTitle)
        container.addView(tvSub)

        etBackendUrl = createInput("Backend URL", "https://api.trueface.dev", container)
        etPublicKey = createInput("Public Key", "pk_live_sample12345", container)
        etVerificationId = createInput("Verification ID", "ver_sample999", container)
        etClientSecret = createInput("Client Secret", "secret_sample999", container)

        val btnStart = Button(this).apply {
            text = "Start Liveness Check"
            setTextColor(Color.WHITE)
            textSize = 16f
            setBackgroundColor(Color.parseColor("#06B6D4"))
            setPadding(0, 32, 0, 32)
            setOnClickListener { startLiveness() }
        }
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 32 }
        container.addView(btnStart, params)

        cardResult = MaterialCardView(this).apply {
            visibility = View.GONE
            radius = 24f
            setCardBackgroundColor(Color.parseColor("#1E293B"))
            setContentPadding(32, 32, 32, 32)
        }
        tvResult = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 14f
            setLineSpacing(8f, 1.0f)
        }
        cardResult.addView(tvResult)

        val cardParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 48 }
        container.addView(cardResult, cardParams)

        rootScroll.addView(container)
        setContentView(rootScroll)
    }

    private fun createInput(label: String, defaultValue: String, container: LinearLayout): EditText {
        val tvLabel = TextView(this).apply {
            text = label
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 13f
            setPadding(0, 16, 0, 8)
        }
        val et = EditText(this).apply {
            setText(defaultValue)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#64748B"))
            inputType = InputType.TYPE_CLASS_TEXT
            textSize = 14f
            setPadding(32, 28, 32, 28)
            setBackgroundColor(Color.parseColor("#0F172A"))
        }
        container.addView(tvLabel)
        container.addView(et)
        return et
    }

    private fun startLiveness() {
        val intent = Intent(this, TrueFaceLivenessActivity::class.java).apply {
            putExtra(TrueFaceLivenessActivity.EXTRA_BACKEND_URL, etBackendUrl.text.toString().trim())
            putExtra(TrueFaceLivenessActivity.EXTRA_PUB_KEY, etPublicKey.text.toString().trim())
            putExtra(TrueFaceLivenessActivity.EXTRA_VERIFICATION_ID, etVerificationId.text.toString().trim())
            putExtra(TrueFaceLivenessActivity.EXTRA_CLIENT_SECRET, etClientSecret.text.toString().trim())
            putExtra("show_instructions", true)
        }
        livenessLauncher.launch(intent)
    }

    private fun showResult(success: Boolean, message: String) {
        cardResult.visibility = View.VISIBLE
        cardResult.setCardBackgroundColor(
            if (success) Color.parseColor("#065F46") else Color.parseColor("#991B1B")
        )
        tvResult.text = message
    }
}
