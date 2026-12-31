package com.example.mystudybuddy

import android.app.*
import android.os.Bundle
import android.graphics.Typeface
import android.view.Gravity
import android.widget.*
import android.content.Intent
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private val prefs by lazy { getSharedPreferences("study_buddy", MODE_PRIVATE) }
    private val courses = mutableListOf("Quantum Mechanics", "Electronics", "Solid State Physics", "Nuclear Physics", "Statistical Mechanics")
    private val tasks = mutableListOf<Task>()
    private var xp = 0
    data class Task(val course: String, val title: String, val minutes: Int, var done: Boolean = false)

    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); load(); showHome() }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun label(s: String, size: Float = 16f, bold: Boolean = false) =
        TextView(this).apply { text = s; textSize = size; setTextColor(0xff202744.toInt()); if (bold) setTypeface(null, Typeface.BOLD); setPadding(dp(4), dp(6), dp(4), dp(6)) }
    private fun btn(s: String, action: () -> Unit) = Button(this).apply { text = s; setOnClickListener { action() } }
    private fun base(title: String) {
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(18), dp(18), dp(12)); setBackgroundColor(0xffF5F7FC.toInt()) }
        val scroll = ScrollView(this); scroll.addView(root); setContentView(scroll); root.addView(label(title, 25f, true))
    }
    private fun showHome() {
        base("My Study Buddy 📚")
        root.addView(label("তোর পড়াশোনা, তোর গতিতে।"))
        root.addView(label("⭐ মোট XP: $xp     🏅 Level: ${xp / 100 + 1}", 18f, true))
        root.addView(label("আজকের কাজ", 20f, true))
        val pending = tasks.filter { !it.done }
        if (pending.isEmpty()) root.addView(label("এখনো কোনো অসমাপ্ত কাজ নেই। নতুন কাজ যোগ কর।"))
        pending.forEach { task ->
            root.addView(CheckBox(this).apply {
                text = "${task.title} (${task.minutes} মিনিট) · ${task.course}"
                setTextColor(0xff202744.toInt())
                setOnCheckedChangeListener { _, checked ->
                    if (checked && !task.done) { task.done = true; xp += 10; save(); showHome() }
                }
            })
        }
        root.addView(btn("＋ নতুন পড়ার কাজ") { addTask() })
        root.addView(btn("📅 ৫ দিনের Study Plan") { makePlan() })
        root.addView(btn("📚 কোর্সসমূহ") { showCourses() })
        root.addView(btn("📄 PDF বেছে নে") { pickPdf() })
        root.addView(btn("🏆 Achievements") { achievements() })
    }
    private fun addTask() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(8), dp(18), dp(8)) }
        val title = EditText(this).apply { hint = "কাজের নাম" }
        val course = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, courses) }
        val mins = EditText(this).apply { hint = "সময় (মিনিট)"; inputType = 2 }
        box.addView(title); box.addView(course); box.addView(mins)
        AlertDialog.Builder(this).setTitle("নতুন পড়ার কাজ").setView(box)
            .setPositiveButton("যোগ কর") { _, _ ->
                if (title.text.isNotBlank()) tasks.add(Task(course.selectedItem.toString(), title.text.toString(), (mins.text.toString().toIntOrNull() ?: 30).coerceAtLeast(5)))
                save(); showHome()
            }.setNegativeButton("বাতিল", null).show()
    }
    private fun makePlan() {
        base("৫ দিনের Study Plan")
        root.addView(label("প্রতিদিন ২ ঘণ্টা ধরে কাজ ভাগ করা হয়েছে। হোম থেকে নিজের টপিক যোগ কর।"))
        for (day in 1..5) {
            root.addView(label("দিন $day · ১২০ মিনিট", 19f, true))
            val dayTasks = tasks.filterIndexed { index, _ -> index % 5 == day - 1 }
            if (dayTasks.isEmpty()) root.addView(label("এখনো কোনো কাজ নির্ধারিত নেই।"))
            dayTasks.forEach { root.addView(label("• ${it.title} — ${it.minutes} মিনিট")) }
        }
        root.addView(btn("← হোম") { showHome() })
    }
    private fun showCourses() {
        base("তোর ৫টি কোর্স")
        courses.forEachIndexed { i, c ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            row.addView(label("${i + 1}. $c", 15f, true), LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(btn("নাম বদল") {
                val input = EditText(this).apply { setText(c) }
                AlertDialog.Builder(this).setTitle("কোর্সের নাম").setView(input)
                    .setPositiveButton("Save") { _, _ -> courses[i] = input.text.toString(); save(); showCourses() }
                    .setNegativeButton("Cancel", null).show()
            })
            root.addView(row)
        }
        root.addView(btn("← হোম") { showHome() })
    }
    private fun pickPdf() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "application/pdf" }
        startActivityForResult(intent, 42)
    }
    @Deprecated("Deprecated in Android API but supported")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 42 && resultCode == RESULT_OK) {
            val uri: Uri? = data?.data
            Toast.makeText(this, if (uri != null) "PDF নির্বাচিত হয়েছে। স্বয়ংক্রিয় topic extraction পরের সংস্করণে যোগ হবে।" else "ফাইল পাওয়া যায়নি", Toast.LENGTH_LONG).show()
        }
    }
    private fun achievements() {
        base("🏆 Achievements")
        val completed = tasks.count { it.done }
        val badges = listOf("First Step · ১টি কাজ" to (completed >= 1), "Getting Started · ১০টি কাজ" to (completed >= 10), "Bookworm · ৫০টি কাজ" to (completed >= 50), "Level 5 · ৪০০ XP" to (xp >= 400))
        badges.forEach { (name, unlocked) -> root.addView(label((if (unlocked) "✅ " else "🔒 ") + name)) }
        root.addView(label("সম্পন্ন কাজ: $completed"))
        root.addView(btn("← হোম") { showHome() })
    }
    private fun save() {
        val arr = JSONArray()
        tasks.forEach { arr.put(JSONObject().put("course", it.course).put("title", it.title).put("minutes", it.minutes).put("done", it.done)) }
        prefs.edit().putString("tasks", arr.toString()).putString("courses", JSONArray(courses).toString()).putInt("xp", xp).apply()
    }
    private fun load() {
        xp = prefs.getInt("xp", 0)
        prefs.getString("courses", null)?.let { try { courses.clear(); val a = JSONArray(it); for (i in 0 until a.length()) courses.add(a.getString(i)) } catch (_: Exception) {} }
        prefs.getString("tasks", null)?.let { try { val a = JSONArray(it); for (i in 0 until a.length()) { val o = a.getJSONObject(i); tasks.add(Task(o.getString("course"), o.getString("title"), o.getInt("minutes"), o.getBoolean("done"))) } } catch (_: Exception) {} }
    }
}
