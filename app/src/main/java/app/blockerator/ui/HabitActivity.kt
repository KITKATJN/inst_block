package app.blockerator.ui

import android.os.Bundle
import android.widget.CheckBox
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import app.blockerator.data.Prefs
import app.blockerator.databinding.ActivityHabitBinding

/** The "break a bad habit" playbook: make it invisible, unattractive, difficult, unsatisfying. */
class HabitActivity : AppCompatActivity() {

    private lateinit var b: ActivityHabitBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        b = ActivityHabitBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.root.padForSystemBars()
        val prefs = Prefs.get(this)

        val items: Map<String, CheckBox> = mapOf(
            "off_home" to b.checkOffHome,
            "folder" to b.checkFolder,
            "notifications" to b.checkNotifications,
            "logout" to b.checkLogout,
            "grayscale" to b.checkGrayscale,
            "charger" to b.checkCharger,
        )
        val done = prefs.checklist
        items.forEach { (key, box) ->
            box.isChecked = key in done
            box.setOnCheckedChangeListener { _, checked ->
                prefs.checklist = if (checked) prefs.checklist + key else prefs.checklist - key
            }
        }

        b.notificationsButton.setOnClickListener { openAppNotificationSettings(Prefs.INSTAGRAM) }
        b.appInfoButton.setOnClickListener { runCatching { openAppInfo(Prefs.INSTAGRAM) } }
        b.doneButton.setOnClickListener { finish() }
    }
}
