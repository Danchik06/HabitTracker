package com.example.habittracker

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.MediaController
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Toast
import android.widget.ToggleButton
import android.widget.VideoView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.habittracker.data.notification.ReminderNotificationManager
import com.google.android.material.snackbar.Snackbar

class OnboardingActivity : AppCompatActivity() {

    private lateinit var etName: EditText
    private lateinit var rgGoal: RadioGroup
    private lateinit var cbNotifications: CheckBox
    private lateinit var cbTerms: CheckBox
    private lateinit var tbMorning: ToggleButton
    private lateinit var videoView: VideoView
    private lateinit var btnPlayPause: Button
    private lateinit var btnSave: Button
    private lateinit var btnStart: Button
    private lateinit var btnBack: Button

    private var videoPosition = 0
    private var ignoreNotificationChange = false
    private var ignoreToggleChange = false

    private val openedFromHome by lazy {
        intent.getBooleanExtra(EXTRA_FROM_HOME, false)
    }

    private val prefs by lazy {
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                enableNotifications()
            } else {
                setNotificationChecked(false)
                Snackbar.make(
                    btnSave,
                    "Хабарландыру рұқсаты берілмеді. Оны телефон баптауларынан қосуға болады.",
                    Snackbar.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Бірінші іске қосудан кейін автоматты түрде өткізіледі.
        // Мәзірден ашылса, бет әрқашан көрсетіледі.
        if (!openedFromHome && prefs.getBoolean(KEY_DONE, false)) {
            openMain()
            return
        }

        setContentView(R.layout.activity_onboarding)
        videoPosition = savedInstanceState?.getInt(STATE_VIDEO_POS) ?: 0

        bindViews()
        applyWindowInsets()
        restoreState()          // міндетті түрде listener-лерден БҰРЫН
        setupRadioButtons()
        setupCheckBoxes()
        setupToggle()
        setupVideo()
        setupButtons()
    }

    private fun bindViews() {
        etName = findViewById(R.id.etName)
        rgGoal = findViewById(R.id.rgGoal)
        cbNotifications = findViewById(R.id.cbNotifications)
        cbTerms = findViewById(R.id.cbTerms)
        tbMorning = findViewById(R.id.tbMorning)
        videoView = findViewById(R.id.videoView)
        btnPlayPause = findViewById(R.id.btnPlayPause)
        btnSave = findViewById(R.id.btnSave)
        btnStart = findViewById(R.id.btnStart)
        btnBack = findViewById(R.id.btnBack)
    }

    private fun applyWindowInsets() {
        val root = findViewById<View>(R.id.rootScroll)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            )
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }

    // ---------- Сақталған күйді қалпына келтіру ----------
    private fun restoreState() {
        etName.setText(prefs.getString(KEY_NAME, "").orEmpty())

        val goal = prefs.getString(KEY_GOAL, null)
        rgGoal.check(
            when (goal) {
                getString(R.string.onb_goal_study) -> R.id.rbStudy
                getString(R.string.onb_goal_sport) -> R.id.rbSport
                else -> R.id.rbHealth
            }
        )

        // Рұқсат қайтарып алынған болуы мүмкін, сондықтан нақты күйді тексереміз
        cbNotifications.isChecked =
            prefs.getBoolean(KEY_NOTIFICATIONS, false) && hasNotificationAccess()

        cbTerms.isChecked = prefs.getBoolean(KEY_TERMS, false)
        tbMorning.isChecked = prefs.getBoolean(KEY_MORNING, false)

        btnStart.isEnabled = cbTerms.isChecked

        if (openedFromHome) {
            btnBack.visibility = View.VISIBLE
            btnStart.text = "Сақтау және қайту"
        }
    }

    private fun hasNotificationAccess(): Boolean =
        NotificationManagerCompat.from(this).areNotificationsEnabled()

    // ---------- RadioGroup / RadioButton ----------
    private fun setupRadioButtons() {
        rgGoal.setOnCheckedChangeListener { _, checkedId ->
            val radio = findViewById<RadioButton>(checkedId)
                ?: return@setOnCheckedChangeListener
            Toast.makeText(this, "Мақсат: ${radio.text}", Toast.LENGTH_SHORT).show()
        }
    }

    // ---------- CheckBox ----------
    private fun setupCheckBoxes() {
        cbNotifications.setOnCheckedChangeListener { _, isChecked ->
            if (ignoreNotificationChange) return@setOnCheckedChangeListener

            if (isChecked) {
                requestNotifications()
            } else {
                Toast.makeText(this, "Еске салғыш өшірілді", Toast.LENGTH_SHORT).show()
            }
        }

        cbTerms.setOnCheckedChangeListener { _, isChecked ->
            btnStart.isEnabled = isChecked
            if (isChecked) {
                Snackbar.make(btnStart, "Келісім қабылданды", Snackbar.LENGTH_SHORT).show()
            }
        }
    }

    private fun requestNotifications() {
        val needsPermission = Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED

        if (needsPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            enableNotifications()
        }
    }

    private fun enableNotifications() {
        ReminderNotificationManager.createNotificationChannel(this)
        Toast.makeText(this, "Еске салғыш қосылды", Toast.LENGTH_SHORT).show()
    }

    private fun setNotificationChecked(checked: Boolean) {
        ignoreNotificationChange = true
        cbNotifications.isChecked = checked
        ignoreNotificationChange = false
    }

    // ---------- ToggleButton ----------
    private fun setupToggle() {
        tbMorning.setOnCheckedChangeListener { _, isChecked ->
            if (ignoreToggleChange) return@setOnCheckedChangeListener

            Snackbar.make(
                btnSave,
                if (isChecked) "Таңғы режим қосылды" else "Таңғы режим өшірілді",
                Snackbar.LENGTH_LONG
            ).setAction("Болдырмау") {
                ignoreToggleChange = true
                tbMorning.isChecked = !isChecked
                ignoreToggleChange = false
            }.show()
        }
    }

    // ---------- VideoView + MediaController ----------
    private fun setupVideo() {
        val controller = MediaController(this)
        controller.setAnchorView(findViewById<FrameLayout>(R.id.videoContainer))
        videoView.setMediaController(controller)
        videoView.setVideoURI(resolveVideoUri())

        videoView.setOnPreparedListener {
            if (videoPosition > 0) videoView.seekTo(videoPosition)
        }
        videoView.setOnCompletionListener {
            Toast.makeText(this, "Бейне аяқталды", Toast.LENGTH_SHORT).show()
        }
        videoView.setOnErrorListener { _, _, _ ->
            Snackbar.make(btnSave, "Бейнені ойнату мүмкін болмады", Snackbar.LENGTH_LONG).show()
            true
        }

        btnPlayPause.setOnClickListener {
            if (videoView.isPlaying) {
                videoView.pause()
                Toast.makeText(this, "Кідіртілді", Toast.LENGTH_SHORT).show()
            } else {
                videoView.start()
            }
        }
    }

    private fun resolveVideoUri(): Uri {
        val resId = resources.getIdentifier("intro_video", "raw", packageName)
        return if (resId != 0) {
            Uri.parse("android.resource://$packageName/$resId")
        } else {
            Uri.parse(TEST_VIDEO_URL)
        }
    }

    // ---------- Button ----------
    private fun setupButtons() {
        btnSave.setOnClickListener {
            if (saveProfile()) {
                val name = etName.text.toString().trim()
                Snackbar.make(btnSave, "Сақталды: $name", Snackbar.LENGTH_LONG).show()
            }
        }

        btnStart.setOnClickListener {
            if (!saveProfile()) return@setOnClickListener
            prefs.edit().putBoolean(KEY_DONE, true).apply()
            Toast.makeText(
                this,
                if (openedFromHome) "Өзгерістер сақталды" else "Сәтті бастаймыз!",
                Toast.LENGTH_SHORT
            ).show()
            openMain()
        }

        btnBack.setOnClickListener {
            finish()
        }
    }

    /** Атын тексеріп, барлық мәнді сақтайды. */
    private fun saveProfile(): Boolean {
        val name = etName.text.toString().trim()
        if (name.isEmpty()) {
            etName.error = "Атыңызды енгізіңіз"
            Toast.makeText(this, "Алдымен атыңызды жазыңыз", Toast.LENGTH_SHORT).show()
            return false
        }
        persistDraft()
        return true
    }

    /** Тексеріссіз сақтау: бет жабылғанда да мәндер жоғалмайды. */
    private fun persistDraft() {
        val goal = findViewById<RadioButton>(rgGoal.checkedRadioButtonId)
            ?.text?.toString().orEmpty()

        prefs.edit()
            .putString(KEY_NAME, etName.text.toString().trim())
            .putString(KEY_GOAL, goal)
            .putBoolean(KEY_NOTIFICATIONS, cbNotifications.isChecked)
            .putBoolean(KEY_TERMS, cbTerms.isChecked)
            .putBoolean(KEY_MORNING, tbMorning.isChecked)
            .apply()
    }

    // ---------- Навигация ----------
    private fun openMain() {
        if (openedFromHome) {
            // MainActivity артта тұр, жаңасын ашудың қажеті жоқ
            finish()
            return
        }
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    override fun onPause() {
        super.onPause()
        if (::videoView.isInitialized) {
            if (videoView.isPlaying) {
                videoPosition = videoView.currentPosition
                videoView.pause()
            }
            persistDraft()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (::videoView.isInitialized) {
            outState.putInt(STATE_VIDEO_POS, videoView.currentPosition)
        }
    }

    companion object {
        private const val EXTRA_FROM_HOME = "from_home"

        fun createIntent(context: Context, fromHome: Boolean = false): Intent =
            Intent(context, OnboardingActivity::class.java)
                .putExtra(EXTRA_FROM_HOME, fromHome)

        private const val PREFS_NAME = "onboarding"
        private const val KEY_DONE = "done"
        private const val KEY_NAME = "name"
        private const val KEY_GOAL = "goal"
        private const val KEY_NOTIFICATIONS = "notifications"
        private const val KEY_TERMS = "terms"
        private const val KEY_MORNING = "morning"
        private const val STATE_VIDEO_POS = "video_pos"
        private const val TEST_VIDEO_URL =
            "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"
    }
}