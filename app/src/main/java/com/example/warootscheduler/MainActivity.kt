package com.example.warootscheduler

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.text.TextUtils
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.RadioButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.textfield.TextInputEditText
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var rbGroup: RadioButton
    private lateinit var etTarget: TextInputEditText
    private lateinit var etMessage: TextInputEditText
    private lateinit var tvSelectedImage: TextView
    private lateinit var btnClearImage: Button
    private lateinit var tvSelectedDateTime: TextView
    private lateinit var cbUseRootWake: CheckBox
    private lateinit var cbEnablePinUnlock: CheckBox
    private lateinit var etUnlockPin: TextInputEditText
    private lateinit var adapter: ScheduledAdapter

    private val selectedCalendar = Calendar.getInstance()
    private var hasSelectedDate = false
    private var hasSelectedTime = false
    private var selectedImageUri: Uri? = null
    private val displayFmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Ignore if provider does not support persistable permissions
            }
            selectedImageUri = uri
            tvSelectedImage.text = "ছবি নির্বাচিত হয়েছে: ${uri.lastPathSegment ?: "image"}"
            btnClearImage.visibility = View.VISIBLE
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tvStatus)
        rbGroup = findViewById(R.id.rbGroup)
        etTarget = findViewById(R.id.etTarget)
        etMessage = findViewById(R.id.etMessage)
        tvSelectedImage = findViewById(R.id.tvSelectedImage)
        btnClearImage = findViewById(R.id.btnClearImage)
        tvSelectedDateTime = findViewById(R.id.tvSelectedDateTime)
        cbUseRootWake = findViewById(R.id.cbUseRootWake)
        cbEnablePinUnlock = findViewById(R.id.cbEnablePinUnlock)
        etUnlockPin = findViewById(R.id.etUnlockPin)
        cbEnablePinUnlock.isChecked = MessageStore.isPinUnlockEnabled(this)
        etUnlockPin.setText(MessageStore.getUnlockPin(this))

        val rv = findViewById<RecyclerView>(R.id.rvScheduled)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = ScheduledAdapter(emptyList()) { item ->
            AlarmScheduler.cancel(this, item.id)
            MessageStore.remove(this, item.id)
            refreshList()
            Toast.makeText(this, "শিডিউল বাতিল করা হয়েছে", Toast.LENGTH_SHORT).show()
        }
        rv.adapter = adapter

        findViewById<Button>(R.id.btnCheckRoot).setOnClickListener {
            Thread {
                val rooted = RootHelper.isRootAvailable()
                runOnUiThread {
                    val msg = if (rooted) "Root অ্যাক্সেস পাওয়া গেছে!" else "Root পাওয়া যায়নি বা অনুমতি বাতিল করা হয়েছে।"
                    Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                    updateStatusBanner(rooted)
                }
            }.start()
        }

        findViewById<Button>(R.id.btnAccessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        findViewById<Button>(R.id.btnBattery).setOnClickListener {
            requestIgnoreBatteryOptimizations()
        }

        findViewById<Button>(R.id.btnPickImage).setOnClickListener {
            pickImageLauncher.launch(arrayOf("image/*"))
        }

        btnClearImage.setOnClickListener {
            clearImageSelection()
        }

        findViewById<Button>(R.id.btnPickDate).setOnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(this, { _, year, month, day ->
                selectedCalendar.set(Calendar.YEAR, year)
                selectedCalendar.set(Calendar.MONTH, month)
                selectedCalendar.set(Calendar.DAY_OF_MONTH, day)
                hasSelectedDate = true
                updateDateTimeText()
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
        }

        findViewById<Button>(R.id.btnPickTime).setOnClickListener {
            val cal = Calendar.getInstance()
            TimePickerDialog(this, { _, hour, minute ->
                selectedCalendar.set(Calendar.HOUR_OF_DAY, hour)
                selectedCalendar.set(Calendar.MINUTE, minute)
                selectedCalendar.set(Calendar.SECOND, 0)
                selectedCalendar.set(Calendar.MILLISECOND, 0)
                hasSelectedTime = true
                updateDateTimeText()
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show()
        }

        findViewById<Button>(R.id.btnSchedule).setOnClickListener {
            scheduleMessage()
        }

        refreshList()
    }

    override fun onResume() {
        super.onResume()
        updateStatusBanner(null)
        refreshList()
    }

    private fun clearImageSelection() {
        selectedImageUri = null
        tvSelectedImage.text = "ছবি: কোনো ছবি বাছা হয়নি"
        btnClearImage.visibility = View.GONE
    }

    private fun updateDateTimeText() {
        tvSelectedDateTime.text = "নির্বাচিত সময়: ${displayFmt.format(selectedCalendar.time)}"
    }

    private fun scheduleMessage() {
        val target = etTarget.text?.toString()?.trim().orEmpty()
        val message = etMessage.text?.toString()?.trim().orEmpty()

        if (target.isEmpty()) {
            Toast.makeText(this, "নম্বর বা গ্রুপের নাম লিখুন", Toast.LENGTH_SHORT).show()
            return
        }
        if (message.isEmpty() && selectedImageUri == null) {
            Toast.makeText(this, "মেসেজ লিখুন অথবা একটি ছবি বাছুন", Toast.LENGTH_SHORT).show()
            return
        }
        if (!hasSelectedDate || !hasSelectedTime) {
            Toast.makeText(this, "তারিখ ও সময় নির্বাচন করুন", Toast.LENGTH_SHORT).show()
            return
        }
        if (selectedCalendar.timeInMillis <= System.currentTimeMillis() + 5_000L) {
            Toast.makeText(this, "ভবিষ্যতের একটি সময় নির্বাচন করুন", Toast.LENGTH_SHORT).show()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = getSystemService(ALARM_SERVICE) as android.app.AlarmManager
            if (!am.canScheduleExactAlarms()) {
                startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                Toast.makeText(this, "অনুগ্রহ করে Exact Alarm অনুমতি দিন", Toast.LENGTH_LONG).show()
                return
            }
        }

        val item = ScheduledMessage(
            id = System.currentTimeMillis(),
            isGroup = rbGroup.isChecked,
            target = target,
            message = message,
            triggerAtMillis = selectedCalendar.timeInMillis,
            useRootWake = cbUseRootWake.isChecked,
            imageUri = selectedImageUri?.toString()
        )
        MessageStore.savePinSettings(this, cbEnablePinUnlock.isChecked, etUnlockPin.text?.toString().orEmpty())
        MessageStore.add(this, item)
        AlarmScheduler.schedule(this, item)
        etMessage.setText("")
        clearImageSelection()
        refreshList()
        Toast.makeText(this, "মেসেজ শিডিউল করা হয়েছে!", Toast.LENGTH_SHORT).show()
    }

    private fun refreshList() {
        adapter.update(MessageStore.getAll(this))
    }

    private fun requestIgnoreBatteryOptimizations() {
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        if (!pm.isIgnoringBatteryOptimizations(packageName)) {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        } else {
            Toast.makeText(this, "ব্যাটারি অপটিমাইজেশন আগেই বন্ধ আছে", Toast.LENGTH_SHORT).show()
        }
    }

    private fun isAccessibilityEnabled(): Boolean {
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        val expected = "$packageName/${WhatsAppAccessibilityService::class.java.name}"
        while (splitter.hasNext()) {
            if (splitter.next().equals(expected, ignoreCase = true)) return true
        }
        return false
    }

    private fun updateStatusBanner(rootStatus: Boolean?) {
        val accText = if (isAccessibilityEnabled()) "চালু" else "বন্ধ"
        val rootText = when (rootStatus) {
            true -> "মঞ্জুর"
            false -> "পাওয়া যায়নি"
            null -> "Root চেক করুন"
        }
        tvStatus.text = "Accessibility: $accText | Root: $rootText"
    }
}
