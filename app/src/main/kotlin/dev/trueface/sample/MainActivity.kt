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
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

class MainActivity : AppCompatActivity() {

    private lateinit var etBackendUrl: EditText
    private lateinit var etPublicKey: EditText
    private lateinit var etSecretKey: EditText
    private lateinit var etVerificationId: EditText
    private lateinit var etClientSecret: EditText
    private lateinit var cbWaitForResult: android.widget.CheckBox
    private lateinit var tvResult: TextView
    private lateinit var cardResult: MaterialCardView
    private lateinit var btnStart: Button
    private lateinit var progressBar: android.widget.ProgressBar

    private val livenessLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        btnStart.isEnabled = true
        btnStart.text = "⚡ Start Liveness Check"
        progressBar.visibility = View.GONE
        
        // Reset verification ID & client secret so subsequent runs create fresh sessions
        etVerificationId.setText("")
        etClientSecret.setText("")

        val timings = formatTimings(result.data)

        if (result.resultCode == Activity.RESULT_OK) {
            val status = result.data?.getStringExtra(TrueFaceLivenessActivity.RESULT_STATUS) ?: "approved"
            val decision = result.data?.getStringExtra(TrueFaceLivenessActivity.RESULT_DECISION) ?: "passed"
            // RESULT_OK means the session completed; `processing` = not decided yet.
            val title = if (status == "processing") "Verification Submitted (pending)" else "Verification Approved"
            showResult(status != "processing", "$title\nStatus: $status | Decision: $decision$timings")
        } else {
            val status = result.data?.getStringExtra(TrueFaceLivenessActivity.RESULT_STATUS) ?: "failed"
            val decision = result.data?.getStringExtra(TrueFaceLivenessActivity.RESULT_DECISION) ?: "cancelled"
            val errorDetail = result.data?.getStringExtra("error_detail")
            val msg = if (errorDetail != null) {
                "Verification Failed / Cancelled\nStatus: $status | Decision: $decision\nReason: $errorDetail"
            } else {
                "Verification Failed / Cancelled\nStatus: $status | Decision: $decision"
            }
            showResult(false, msg + timings)
        }
    }

    /** Per-phase durations reported by the SDK; phases that never ran are shown as "—". */
    private fun formatTimings(data: Intent?): String {
        if (data == null) return ""
        fun fmt(key: String): String {
            val ms = data.getLongExtra(key, -1L)
            return if (ms < 0) "—" else if (ms < 1000) "${ms} ms" else String.format("%.2f s", ms / 1000.0)
        }
        val upload = data.getLongExtra(TrueFaceLivenessActivity.RESULT_UPLOAD_MS, -1L)
        val verify = data.getLongExtra(TrueFaceLivenessActivity.RESULT_VERIFY_MS, -1L)
        val wait = data.getLongExtra(TrueFaceLivenessActivity.RESULT_WAIT_MS, -1L)
        if (upload < 0 && verify < 0 && wait < 0) return ""
        val total = listOf(upload, verify, wait).filter { it >= 0 }.sum()
        return "\n\nTimings\n" +
            "⬆ Uploading:  ${fmt(TrueFaceLivenessActivity.RESULT_UPLOAD_MS)}\n" +
            "🔍 Verifying:  ${fmt(TrueFaceLivenessActivity.RESULT_VERIFY_MS)}\n" +
            "⏳ Waiting for result:  ${fmt(TrueFaceLivenessActivity.RESULT_WAIT_MS)}\n" +
            "Total:  ${if (total < 1000) "$total ms" else String.format("%.2f s", total / 1000.0)}"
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
        etPublicKey = createInput("Public Key", "pk_test_urCbiez-hIRbSF7my8Qv8OQdvTmFQXCE", container)
        etSecretKey = createInput("Secret Key", "sk_test_vN3N9f78_rdxk8drYfqCAEoo1pb3XdR8", container)
        etVerificationId = createInput("Verification ID (auto-generated if empty)", "", container)
        etClientSecret = createInput("Client Secret (auto-generated if empty)", "", container)

        cbWaitForResult = android.widget.CheckBox(this).apply {
            text = "Wait for result (hold screen until the server decides)"
            isChecked = true
            setTextColor(Color.parseColor("#CBD5E1"))
        }
        container.addView(cbWaitForResult)

        progressBar = android.widget.ProgressBar(this).apply {
            visibility = View.GONE
            indeterminateTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#4F46E5"))
        }
        val pbParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            topMargin = 24
        }
        container.addView(progressBar, pbParams)

        btnStart = Button(this).apply {
            text = "⚡ Start Liveness Check"
            setTextColor(Color.WHITE)
            textSize = 16f
            setBackgroundColor(Color.parseColor("#4F46E5"))
            setPadding(0, 32, 0, 32)
            setOnClickListener {
                if (etVerificationId.text.toString().trim().isEmpty() || etClientSecret.text.toString().trim().isEmpty()) {
                    createFreshSessionAndStart()
                } else {
                    startLiveness()
                }
            }
        }
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 28 }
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

    private fun createFreshSessionAndStart() {
        btnStart.isEnabled = false
        btnStart.text = "⏳ Initializing Session..."
        progressBar.visibility = View.VISIBLE
        cardResult.visibility = View.GONE

        val backendUrl = etBackendUrl.text.toString().trim().removeSuffix("/")
        val secretKey = etSecretKey.text.toString().trim()
        val payload = org.json.JSONObject().apply {
            put("userIdentifier", "android_sample_user")
            put("challengeCount", 2)
            put("allowedChallenges", org.json.JSONArray(listOf("blink", "smile", "turnLeft", "turnRight", "openMouth")))
        }.toString()

        val req = okhttp3.Request.Builder()
            .url("$backendUrl/v1/verifications")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .addHeader("Authorization", "Bearer $secretKey")
            .build()

        okhttp3.OkHttpClient().newCall(req).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {
                runOnUiThread {
                    btnStart.isEnabled = true
                    btnStart.text = "⚡ Start Liveness Check"
                    progressBar.visibility = View.GONE
                    showResult(false, "Failed to create session: ${e.message}")
                }
            }
            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                val resStr = response.body?.string() ?: "{}"
                if (response.isSuccessful) {
                    val data = org.json.JSONObject(resStr)
                    val id = data.getString("id")
                    val secret = data.getString("clientSecret")
                    runOnUiThread {
                        btnStart.isEnabled = true
                        btnStart.text = "⚡ Start Liveness Check"
                        progressBar.visibility = View.GONE
                        etVerificationId.setText(id)
                        etClientSecret.setText(secret)
                        startLiveness()
                    }
                } else {
                    runOnUiThread {
                        btnStart.isEnabled = true
                        btnStart.text = "⚡ Start Liveness Check"
                        progressBar.visibility = View.GONE
                        showResult(false, "Failed to create session (HTTP ${response.code}): $resStr")
                    }
                }
            }
        })
    }

    private fun startLiveness() {
        val intent = Intent(this, TrueFaceLivenessActivity::class.java).apply {
            putExtra(TrueFaceLivenessActivity.EXTRA_BACKEND_URL, etBackendUrl.text.toString().trim())
            putExtra(TrueFaceLivenessActivity.EXTRA_PUB_KEY, etPublicKey.text.toString().trim())
            putExtra(TrueFaceLivenessActivity.EXTRA_VERIFICATION_ID, etVerificationId.text.toString().trim())
            putExtra(TrueFaceLivenessActivity.EXTRA_CLIENT_SECRET, etClientSecret.text.toString().trim())
            putExtra("show_instructions", true)
            putExtra(TrueFaceLivenessActivity.EXTRA_WAIT_FOR_RESULT, cbWaitForResult.isChecked)
            putExtra(TrueFaceLivenessActivity.EXTRA_WAIT_TIMEOUT_MS, 30_000L)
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
