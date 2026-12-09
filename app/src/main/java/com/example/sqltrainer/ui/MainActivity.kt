package com.example.sqltrainer.ui

import android.os.Bundle
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.content.Intent
import android.content.ActivityNotFoundException
import android.net.Uri
import android.text.InputType
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.AppCompatButton
import com.example.sqltrainer.R
import com.example.sqltrainer.data.*
import com.example.sqltrainer.databinding.ActivityMainBinding
import com.example.sqltrainer.databinding.ItemTopicBinding
import com.example.sqltrainer.databinding.ViewEditorBinding
import com.example.sqltrainer.sql.SqlEngine
import com.example.sqltrainer.sql.SandboxSession
import com.example.sqltrainer.reminder.StudyReminder
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {
    private var _b: ActivityMainBinding? = null
    private val b get() = _b!!
    private lateinit var topics: List<Topic>
    private lateinit var store: ProgressStore
    private lateinit var engine: SqlEngine
    private lateinit var session: SandboxSession
    private lateinit var queryHistory: QueryHistory
    private var sandboxDraft = "SELECT * FROM employees;"
    private var sandboxResult: CheckResult? = null
    private var historyFrom = "home"
    private val worker = Executors.newSingleThreadExecutor()
    private var screen = "home"
    private var topicIndex = 0
    private var taskIndex = 0
    private var options = true
    private var draft = ""
    private var editor: EditText? = null
    private var busy = false
    private val topic get() = topics[topicIndex]
    private val task get() = topic.tasks[taskIndex]
    private val content get() = b.content
    private val footer get() = b.footer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        _b = ActivityMainBinding.inflate(layoutInflater); setContentView(b.root)
        topics = TopicRepository(this).topics
        store = ProgressStore(this); engine = SqlEngine(this); session=SandboxSession(engine); queryHistory=QueryHistory(this)
        sandboxDraft=savedInstanceState?.getString("sandboxDraft") ?: sandboxDraft
        topicIndex = (savedInstanceState?.getInt("topic") ?: 0).coerceIn(topics.indices)
        taskIndex = (savedInstanceState?.getInt("task") ?: 0).coerceIn(topic.tasks.indices)
        options = savedInstanceState?.getBoolean("options") ?: task.choice
        draft = savedInstanceState?.getString("draft") ?: ""
        when(savedInstanceState?.getString("screen")) {
            "theory" -> theory(); "task" -> showTask(); "result" -> { showTask(); if(draft.isNotBlank()) submit(draft,false) }; "progress" -> progress(); "schema" -> schema(savedInstanceState?.getString("schemaFrom") ?: "home"); "settings" -> settings(); "materials" -> materials(); "sandbox" -> sandbox(); "history" -> history(savedInstanceState?.getString("historyFrom") ?: "home"); "achievements" -> achievements(); "reminders" -> reminders(); "finish" -> finishTopic(); else -> home()
        }
    }
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState); outState.putString("screen",screen); outState.putString("historyFrom",historyFrom); outState.putString("schemaFrom",schemaFrom); outState.putInt("topic",topicIndex); outState.putInt("task",taskIndex); outState.putBoolean("options",options); outState.putString("draft",if(screen=="task") editor?.text?.toString() ?: draft else draft); outState.putString("sandboxDraft",if(screen=="sandbox") editor?.text?.toString() ?: sandboxDraft else sandboxDraft)
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density + 0.5f).toInt()
    private fun color(r: Int) = getColor(r)
    private fun lp(h: Int = ViewGroup.LayoutParams.WRAP_CONTENT, margin: Int = 8): LinearLayout.LayoutParams = LinearLayout.LayoutParams(-1,h).apply { bottomMargin = dp(margin) }
    private fun add(parent: LinearLayout, view: View, margin: Int = 8) { parent.addView(view,lp(margin=margin)) }
    private fun text(s: CharSequence, size: Float = 16f, bold: Boolean = false, secondary: Boolean = false): TextView = TextView(this).apply {
        text = s; textSize = size; setTextColor(color(if(secondary) R.color.text_secondary else R.color.text_primary)); if(bold) setTypeface(typeface,Typeface.BOLD); setLineSpacing(dp(2).toFloat(),1f)
    }
    private fun button(s: CharSequence, outline: Boolean = false, action: () -> Unit): AppCompatButton = AppCompatButton(this).apply {
        text=s; isAllCaps=false; textSize=15f; setTextColor(color(if(outline) R.color.text_primary else R.color.white)); backgroundTintList=null; setBackgroundResource(if(outline) R.drawable.bg_outline else R.drawable.bg_button); minHeight=dp(48); minimumHeight=dp(48); setPadding(dp(12),dp(10),dp(12),dp(10)); setOnClickListener { if(!busy) action() }
    }
    private fun bottom(s: Int, outline: Boolean = false, action: () -> Unit) = add(footer,button(getString(s),outline,action),6)
    private fun panel(parent: LinearLayout = content, res: Int = R.drawable.bg_card): LinearLayout = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setBackgroundResource(res); setPadding(dp(14),dp(14),dp(14),dp(14)); add(parent,this,10) }
    private fun bar(value: Int, green: Boolean = false): ProgressBar = ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply { max=100; progress=value; progressTintList=ColorStateList.valueOf(color(if(green) R.color.success else R.color.accent)); progressBackgroundTintList=ColorStateList.valueOf(color(R.color.track)); minimumHeight=dp(12) }
    private fun heading(s: String) = add(content,text(s,18f,true),8)
    private fun code(sql: String, parent: LinearLayout = content): TextView = text(SqlHighlighter.color(this,sql),14f).apply { typeface=Typeface.MONOSPACE; setBackgroundResource(R.drawable.bg_code); setPadding(dp(12),dp(12),dp(12),dp(12)); setTextIsSelectable(true); add(parent,this,10) }
    private fun start(name: String,title: String,home: Boolean = false) {
        screen=name; editor=null; content.removeAllViews(); footer.removeAllViews(); b.scroll.scrollTo(0,0)
        b.titleText.text=title
        b.titleText.setOnLongClickListener(null)
        b.titleText.isLongClickable=false
        if(home) b.titleText.setOnLongClickListener { if(!busy) adminLogin(); true }
        if(store.demoMode && name != "admin") {
            add(content,text(getString(R.string.demo_banner),12f,true).apply { setTextColor(color(R.color.gold)); gravity=Gravity.CENTER },8)
        }
         b.backButton.isVisible=!home; b.actionButton.isVisible=home
        b.backButton.setOnClickListener { goBack() }; b.actionButton.setOnClickListener { if(!busy) startActivity(Intent(this,AboutActivity::class.java)) }
    }
    private fun home() {
        start("home",getString(R.string.app_name),true)
        val p=panel(); add(p,text(getString(R.string.completed,topics.count { store.passed(it) }),16f,true),8)
        val total=topics.sumOf { it.tasks.size }; val solved=topics.sumOf { store.count(it) }
        add(p,bar(ProgressRules.percent(topics.count { store.passed(it) },topics.size)),6)
        add(p,text(getString(R.string.home_stats,solved,total,store.points),13f,secondary=true),0)
        val search=EditText(this).apply { hint=getString(R.string.search); textSize=14f; setTextColor(color(R.color.text_primary)); setHintTextColor(color(R.color.text_secondary)); setSingleLine(true); setBackgroundResource(R.drawable.bg_code); setPadding(dp(12),dp(8),dp(12),dp(8)); minHeight=dp(42) }
        add(content,search,8)
        val list=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }; add(content,list,6)
        fun fill(filter: String) {
            list.removeAllViews()
            topics.forEachIndexed { index,t ->
                if(!t.title.contains(filter,ignoreCase=true)) return@forEachIndexed
                val row=ItemTopicBinding.inflate(layoutInflater,list,false); val passed=store.passed(t); val open=store.unlocked(topics,index)
                row.iconText.text=if(passed) "✓" else if(open) "▶" else "🔒"
                row.iconText.setTextColor(color(if(passed) R.color.success else R.color.sql_keyword)); row.topicName.text=t.title; row.percentText.text="${store.percent(t)}%"; row.topicProgress.progress=store.percent(t)
                row.topicProgress.progressTintList=ColorStateList.valueOf(color(if(passed) R.color.success else R.color.accent)); row.root.alpha=if(open) 1f else 0.72f
                row.root.setOnClickListener { if(open) { hideKeyboard(); topicIndex=index; theory() } else toast(getString(R.string.ui_snachala_proydite_predyduschie_temy)) }
                add(list,row.root,5)
            }
            if(list.childCount==0) add(list,text(getString(R.string.ui_temy_ne_naydeny),14f,secondary=true))
        }
        fill(""); search.addTextChangedListener(object: TextWatcher { override fun beforeTextChanged(s: CharSequence?,start: Int,count: Int,after: Int)=Unit; override fun onTextChanged(s: CharSequence?,start: Int,before: Int,count: Int) { fill(s.toString()) }; override fun afterTextChanged(s: Editable?)=Unit })
        val row=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }
        listOf(getString(R.string.schema) to { schema() },getString(R.string.settings) to { settings() }).forEach { (name,action) -> row.addView(button(name,true,action),LinearLayout.LayoutParams(0,-2,1f).apply { marginEnd=dp(4); marginStart=dp(4) }) }
        content.addView(row,content.indexOfChild(list),lp(margin=5))
        val extras=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }
        extras.addView(button(getString(R.string.history),true) { history() },LinearLayout.LayoutParams(0,-2,1f).apply { marginEnd=dp(4) })
        extras.addView(button(getString(R.string.materials),true) { materials() },LinearLayout.LayoutParams(0,-2,1f))
        content.addView(extras,content.indexOfChild(list),lp(margin=5))
        bottom(R.string.sandbox,true) { sandbox() }
        bottom(R.string.progress) { progress() }
        content.isFocusableInTouchMode=true; content.requestFocus()
    }
    private fun theory() {
        start("theory",getString(R.string.theory_title,topic.title))
        val p=panel(); add(p,text(getString(R.string.theory_label,topic.id,topics.size),12f,true,true),5); add(p,text(getString(R.string.theory_stats,topic.tasks.size,store.count(topic)),15f),0)
        if(store.demoMode) add(content,button(getString(R.string.demo_choose_task),true) { chooseTask() })
        topic.theory.forEach { s -> heading(s.title); add(content,text(s.text),10); if(s.code.isNotBlank()) code(s.code) }
        add(content,button(getString(R.string.ui_posmotret_tablicy_bazy),true) { schema("theory") })
        bottom(R.string.start) { taskIndex=topic.tasks.indexOfFirst { !store.solved(it) }.takeIf { it>=0 } ?: 0; newTask() }
    }
    private fun newTask() { options=task.choice; draft=""; showTask() }
    private fun showTask() {
        start("task",getString(R.string.task_title,taskIndex+1,topic.tasks.size))
        add(content,bar(ProgressRules.percent(taskIndex,topic.tasks.size)),8)
        add(content,text(topic.title.uppercase(),12f,true,true),7)
        add(content,text(task.question,19f,true),14)
        if(store.solved(task)) add(content,text(getString(R.string.ui_uzhe_resheno_mozhno_povtorit),13f,secondary=true))
        if(options) {
            add(content,text(getString(R.string.ui_vyberite_odin_pravilnyy_zapros),14f,secondary=true),8)
            task.options.forEachIndexed { i,sql ->
                val box=button(SqlHighlighter.color(this,"${'A'+i}.  $sql"),true) { submit(sql) }.apply { gravity=Gravity.START or Gravity.CENTER_VERTICAL; typeface=Typeface.MONOSPACE; textSize=14f; minHeight=dp(58); minimumHeight=dp(58) }
                add(content,box,8)
            }
            bottom(R.string.hide_options,true) { options=false; showTask() }
        } else {
            add(content,text(getString(R.string.ui_napishite_odin_sql_operator),14f,secondary=true),8)
            val e=ViewEditorBinding.inflate(layoutInflater,content,false).root; editor=e; e.setText(draft); SqlHighlighter.attach(e); add(content,e,12)
            bottom(R.string.execute) { draft=e.text.toString(); if(draft.isBlank()) toast(getString(R.string.ui_vvedite_sql_zapros)) else submit(draft) }
            bottom(R.string.show_options,true) { draft=e.text.toString(); hideKeyboard(); options=true; showTask() }
        }
        val actions=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }
        actions.addView(button(getString(R.string.hint),true) { hint() },LinearLayout.LayoutParams(0,-2,1f).apply { marginEnd=dp(4) })
        actions.addView(button(getString(R.string.skip),true) { next() },LinearLayout.LayoutParams(0,-2,1f).apply { marginStart=dp(4) })
        add(footer,actions,0)
        add(content,button(getString(R.string.schema),true) { draft=editor?.text?.toString() ?: draft; hideKeyboard(); schema("task") })
    }
    private fun hint() { store.markHelp(task); AlertDialog.Builder(this).setTitle(R.string.hint).setMessage(task.hint).setPositiveButton(getString(R.string.ui_ponyatno),null).show() }
    private fun solution() { store.markHelp(task); val body=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(20),dp(10),dp(20),0) }; code(task.correctSql,body); add(body,text(task.explanation)); AlertDialog.Builder(this).setTitle(getString(R.string.ui_reshenie)).setView(body).setPositiveButton(getString(R.string.ui_ponyatno),null).show() }
    private fun hideKeyboard() { (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(b.root.windowToken,0); editor?.clearFocus() }
    private fun submit(sql: String, record: Boolean = true) {
        if(busy) return; draft=sql; hideKeyboard(); busy=true; b.backButton.isEnabled=false; val t=task
        val loading=panel(); add(loading,text(getString(R.string.ui_vypolnyaetsya_zapros),15f,true)); add(loading,ProgressBar(this).apply { isIndeterminate=true })
        b.scroll.post { b.scroll.fullScroll(View.FOCUS_DOWN) }
        worker.execute { val r=engine.check(t,sql); runOnUiThread {
            if(isDestroyed || isFinishing) return@runOnUiThread
            busy=false; b.backButton.isEnabled=true; if(record) { store.record(t,r.success); queryHistory.record(store.demoMode,sql,r.success,topic.title) }; result(r)
        } }
    }
    private fun result(r: CheckResult) {
        start("result",getString(R.string.result))
        if(r.success) {
            r.table?.let { heading(if(task.queryType==QueryType.CREATE) getString(R.string.ui_struktura_tablicy) else getString(R.string.ui_rezultat_zaprosa)); table(it) }
            val p=panel(res=R.drawable.bg_success); add(p,text("✓  ${getString(R.string.correct)}",22f,true),5); add(p,text(r.message),0)
            bottom(R.string.next) { next() }
        } else {
            heading(getString(R.string.ui_vash_zapros)); code(r.userSql); val p=panel(res=R.drawable.bg_error); add(p,text("✕  ${getString(R.string.incorrect)}",20f,true),5); add(p,text(r.message),0)
            r.table?.let { heading(getString(R.string.ui_poluchennye_dannye)); table(it) }
            bottom(R.string.retry) { showTask() }; bottom(R.string.hint,true) { hint() }; bottom(R.string.solution,true) { solution() }
        }
    }
    private fun table(t: QueryTable) {
        val scroll=HorizontalScrollView(this).apply { isFillViewport=true }; val layout=TableLayout(this)
        fun row(values: List<String?>,header: Boolean) { val r=TableRow(this); values.forEach { value -> r.addView(text(value ?: "NULL",14f,header).apply { minWidth=dp(62); maxWidth=dp(240); setPadding(dp(10),dp(9),dp(10),dp(9)); setBackgroundResource(R.drawable.bg_cell) }) }; layout.addView(r) }
        row(t.columns,true); t.rows.take(100).forEach { row(it,false) }; scroll.addView(layout); add(content,scroll,8)
        add(content,text(if(t.rows.size>100) getString(R.string.rows_limited,t.rows.size) else getString(R.string.rows_count,t.rows.size),12f,secondary=true))
    }
    private fun next() { if(taskIndex+1 < topic.tasks.size) { taskIndex++; newTask() } else finishTopic() }
    private fun finishTopic() {
        start("finish",getString(R.string.ui_itogi_temy))
        val p=panel(res=if(store.passed(topic)) R.drawable.bg_success else R.drawable.bg_card)
        add(p,text(if(store.passed(topic)) getString(R.string.ui_tema_proydena) else getString(R.string.ui_prodolzhayte_trenirovatsya),23f,true),10)
        add(p,text(getString(R.string.topic_summary,topic.title,store.count(topic),topic.tasks.size,store.percent(topic))),10); add(p,bar(store.percent(topic),store.passed(topic)),0)
        add(content,text(getString(R.string.ui_dlya_otkrytiya_sleduyuschey_temy)))
        if(topicIndex<topics.lastIndex && store.unlocked(topics,topicIndex+1)) add(footer,button(getString(R.string.ui_sleduyuschaya_tema)) { topicIndex++; theory() })
        if(store.count(topic)<topic.tasks.size) add(footer,button(getString(R.string.ui_reshit_ostavshiesya),true) { taskIndex=topic.tasks.indexOfFirst { !store.solved(it) }; newTask() })
        bottom(R.string.home,true) { home() }
    }
    private fun progress() {
        start("progress",getString(R.string.progress))
        val hero=panel(); add(hero,text("🏆",54f).apply { gravity=Gravity.CENTER },4); add(hero,text(ProgressRules.rank(store.points),25f,true).apply { gravity=Gravity.CENTER },5); add(hero,text(getString(R.string.points_label,store.points),19f,true).apply { gravity=Gravity.CENTER; setTextColor(color(R.color.gold)) },5)
        topics.forEach { t -> val row=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }; row.addView(text(t.title,13f),LinearLayout.LayoutParams(0,-2,1f)); row.addView(bar(store.percent(t),store.passed(t)),LinearLayout.LayoutParams(dp(76),dp(12))); row.addView(text("${store.percent(t)}%",12f).apply { gravity=Gravity.END },LinearLayout.LayoutParams(dp(43),-2)); add(content,row,9) }
        val p=panel(); add(p,text(getString(R.string.solved_total,topics.sumOf { store.count(it) },topics.sumOf { it.tasks.size }),16f,true),8); add(p,text(getString(R.string.first_try_label,store.firstTry),16f),0)
        add(content,text(getString(R.string.ui_10_ochkov_bez_oshibok),13f,secondary=true))
        add(content,button(getString(R.string.achievements),true) { achievements() })
        bottom(R.string.home) { home() }
    }
    private var schemaFrom="home"
    private fun schema(from: String = "home") {
        schemaFrom=from; start("schema",getString(R.string.schema))
        add(content,text(getString(R.string.ui_pyat_svyazannyh_tablic_nazhmite),15f),12)
        listOf("employees" to getString(R.string.ui_sotrudniki), "departments" to getString(R.string.ui_otdely), "customers" to getString(R.string.ui_klienty), "products" to getString(R.string.ui_tovary), "orders" to getString(R.string.ui_zakazy)).forEach { (name,desc) -> add(content,button("$name — $desc",true) { preview(name) }) }
        add(content,text(getString(R.string.ui_svyazi_employees_department_id),14f,secondary=true))
        bottom(R.string.back) { goBack() }
    }
    private fun preview(name: String) { start("preview",name); try { table(engine.preview(name)) } catch(e: Exception) { add(content,text(e.message ?: getString(R.string.ui_oshibka_chteniya))) }; bottom(R.string.back) { schema(schemaFrom) } }
    private fun settings() { start("settings",getString(R.string.settings)); if(store.demoMode) add(content,button(getString(R.string.admin_title),true) { adminLogin() }); add(content,text(getString(R.string.ui_progress_sohranyaetsya_na_ustroystve),16f)); add(content,button(getString(R.string.theme_button,themeName(ThemeSettings.mode(this))),true) { chooseTheme() }); add(content,button(getString(R.string.reminders),true) { reminders() }); add(content,button(getString(R.string.ui_sbrosit_progress_2),true) { AlertDialog.Builder(this).setTitle(getString(R.string.ui_sbrosit_progress)).setMessage(if(store.demoMode) getString(R.string.ui_budet_udalen_tolko_demonstracionnyy) else getString(R.string.ui_ochki_popytki_i_reshennye)).setNegativeButton(getString(R.string.ui_otmena),null).setPositiveButton(getString(R.string.ui_sbrosit)) { _,_ -> store.reset(); home() }.show() }); bottom(R.string.back) { home() } }
    private fun adminLogin() {
        hideKeyboard()
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = getString(R.string.admin_pin_hint)
            setSingleLine(true)
        }
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(24),dp(8),dp(24),0); addView(input) }
        val dialog = AlertDialog.Builder(this).setTitle(R.string.admin_title).setView(body)
            .setNegativeButton(R.string.back,null).setPositiveButton(R.string.admin_enter,null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if(input.text.toString() == "40523") { dialog.dismiss(); admin() }
                else input.error = getString(R.string.admin_wrong_pin)
            }
        }
        dialog.show()
    }
    private fun admin() {
        start("admin",getString(R.string.admin_title))
        val p = panel()
        add(p,text(getString(if(store.demoMode) R.string.demo_active else R.string.demo_inactive),18f,true))
        add(p,text(getString(R.string.demo_description),14f,secondary=true),0)
        add(content,button(getString(R.string.demo_unlock)) { store.setDemoMode(true); resetSandboxMode(); home() })
        add(content,button(getString(R.string.demo_seed),true) {
            AlertDialog.Builder(this).setTitle(R.string.demo_seed).setMessage(R.string.demo_seed_message)
                .setNegativeButton(R.string.back,null).setPositiveButton(R.string.admin_confirm) { _,_ -> store.seedDemo(topics); queryHistory.clear(true); resetSandboxMode(); home() }.show()
        })
        add(content,button(getString(R.string.demo_clear),true) {
            AlertDialog.Builder(this).setTitle(R.string.demo_clear).setMessage(R.string.demo_clear_message)
                .setNegativeButton(R.string.back,null).setPositiveButton(R.string.admin_confirm) { _,_ -> store.clearDemo(); queryHistory.clear(true); resetSandboxMode(); admin() }.show()
        })
        add(content,button(getString(R.string.demo_exit),true) { store.setDemoMode(false); resetSandboxMode(); home() })
        bottom(R.string.back) { home() }
    }
    private fun chooseTask() {
        val labels = topic.tasks.mapIndexed { i, t -> "${i+1}. ${t.question}" }.toTypedArray()
        AlertDialog.Builder(this).setTitle(R.string.demo_choose_task).setItems(labels) { _,index -> taskIndex=index; newTask() }.setNegativeButton(R.string.back,null).show()
    }
    private fun materials() {
        start("materials",getString(R.string.materials))
        add(content,text(getString(R.string.materials_intro),15f),12)
        val resources = listOf(
            arrayOf("SQL Academy", getString(R.string.ui_nachalnyy_i_sredniy_russkiy), getString(R.string.ui_poshagovoe_izuchenie_sql_vyborki), "https://sql-academy.org/ru/guide"),
            arrayOf(getString(R.string.ui_postgresql_18_rukovodstvo), getString(R.string.ui_nachalnyy_i_sredniy_russkiy), getString(R.string.ui_vvedenie_v_sql_sozdanie), "https://postgrespro.ru/docs/postgresql/18/tutorial"),
            arrayOf(getString(R.string.ui_postgresql_18_iznutri), getString(R.string.ui_egor_rogov_2026_prodvinutyy), getString(R.string.ui_kniga_ob_ustroystve_postgresql), "https://postgrespro.ru/education/books/internals"),
            arrayOf(getString(R.string.ui_sqlite_spravochnik_sql), getString(R.string.ui_spravochnik_angliyskiy), getString(R.string.ui_oficialnoe_opisanie_sintaksisa_sqlit), "https://www.sqlite.org/lang.html")
        )
        resources.forEach { item ->
            val p = panel()
            add(p,text(item[0],18f,true),4)
            add(p,text(item[1],13f,secondary=true),6)
            add(p,text(item[2],15f),8)
            add(p,button(getString(R.string.materials_open),true) { openLink(item[3]) },0)
        }
        bottom(R.string.back) { home() }
    }
    private fun openLink(url: String) {
        try { startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url))) }
        catch(e: ActivityNotFoundException) { toast(getString(R.string.materials_no_browser)) }
        catch(e: SecurityException) { toast(getString(R.string.materials_no_browser)) }
    }
    private fun resetSandboxMode() { session.reset(); sandboxResult=null; sandboxDraft="SELECT * FROM employees;" }
    private fun sandbox() {
        start("sandbox",getString(R.string.sandbox))
        add(content,text(getString(R.string.ui_svobodnaya_praktika_select_insert),14f,secondary=true),10)
        val e=ViewEditorBinding.inflate(layoutInflater,content,false).root
        editor=e; SqlHighlighter.attach(e); e.setText(sandboxDraft); add(content,e,8)
        val controls=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }
        controls.addView(button(getString(R.string.history),true) { sandboxDraft=e.text.toString(); hideKeyboard(); history("sandbox") },LinearLayout.LayoutParams(0,-2,1f).apply { marginEnd=dp(4) })
        controls.addView(button(getString(R.string.ui_ishodnaya_shema),true) { sandboxDraft=e.text.toString(); hideKeyboard(); schema("sandbox") },LinearLayout.LayoutParams(0,-2,1f))
        add(content,controls,8)
        sandboxResult?.let { result ->
            val p=panel(res=if(result.success) R.drawable.bg_success else R.drawable.bg_error)
            add(p,text(if(result.success) "✓ ${result.message}" else "✕ ${result.message}",16f,true),0)
            result.table?.let { table(it) }
        }
        bottom(R.string.execute) { sandboxDraft=e.text.toString(); if(sandboxDraft.isBlank()) toast(getString(R.string.ui_vvedite_sql_zapros)) else runSandbox(sandboxDraft) }
        bottom(R.string.sandbox_reset,true) {
            AlertDialog.Builder(this).setTitle(R.string.sandbox_reset).setMessage(getString(R.string.ui_vosstanovit_ishodnye_pyat_tablic))
                .setNegativeButton(getString(R.string.ui_otmena),null).setPositiveButton(getString(R.string.ui_sbrosit)) { _,_ -> sandboxDraft=e.text.toString(); hideKeyboard(); session.reset(); sandboxResult=null; sandbox() }.show()
        }
    }
    private fun runSandbox(sql: String) {
        hideKeyboard(); busy=true; b.backButton.isEnabled=false; val demo=store.demoMode
        val p=panel(); add(p,text(getString(R.string.ui_vypolnyaetsya_zapros))); add(p,ProgressBar(this).apply { isIndeterminate=true })
        worker.execute {
            val result=session.execute(sql)
            runOnUiThread {
                if(isDestroyed || isFinishing) return@runOnUiThread
                busy=false; b.backButton.isEnabled=true
                queryHistory.record(demo,sql,result.success,getString(R.string.ui_pesochnica))
                sandboxResult=result; sandbox()
            }
        }
    }
    private fun history(from: String = "home") {
        historyFrom=from; start("history",getString(R.string.history))
        add(content,text(getString(R.string.ui_poslednie_50_zaprosov_iz),14f,secondary=true),10)
        val entries=queryHistory.entries(store.demoMode)
        if(entries.isEmpty()) add(content,text(getString(R.string.ui_istoriya_poka_pusta)))
        val format=java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT)
        entries.forEach { item ->
            val p=panel(); add(p,text("${if(item.success) "✓" else "✕"} ${item.source} · ${format.format(java.util.Date(item.time))}",13f,true).apply { setTextColor(color(if(item.success) R.color.success else R.color.text_secondary)) },6)
            code(item.sql,p)
            val row=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }
            row.addView(button(getString(R.string.ui_kopirovat),true) { val clipboard=getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager; clipboard.setPrimaryClip(android.content.ClipData.newPlainText("SQL",item.sql)); toast(getString(R.string.ui_zapros_skopirovan)) },LinearLayout.LayoutParams(0,-2,1f).apply { marginEnd=dp(4) })
            row.addView(button(getString(R.string.ui_povtorit),true) { sandboxDraft=item.sql; sandboxResult=null; sandbox() },LinearLayout.LayoutParams(0,-2,1f))
            add(p,row,0)
        }
        if(entries.isNotEmpty()) bottom(R.string.history_clear,true) { AlertDialog.Builder(this).setTitle(R.string.history_clear).setMessage(getString(R.string.ui_udalit_istoriyu_tekuschego_rezhima)).setNegativeButton(getString(R.string.ui_otmena),null).setPositiveButton(getString(R.string.ui_udalit)) { _,_ -> queryHistory.clear(store.demoMode); history(from) }.show() }
        bottom(R.string.back) { goBack() }
    }
    private fun achievements() {
        start("achievements",getString(R.string.achievements))
        val items=Achievements.calculate(topics.sumOf { store.count(it) },store.firstTry,topics.take(8).count { store.passed(it) },topics.sumOf { it.tasks.size },store.points,store.bestStreak)
        val top=panel(); add(top,text(getString(R.string.achievements_count,items.count { it.earned },items.size),22f,true),8); add(top,bar(ProgressRules.percent(items.count { it.earned },items.size)),0)
        items.forEach { item ->
            val p=panel(); add(p,text("${if(item.earned) "★" else "🔒"} ${item.title}",18f,true).apply { if(item.earned) setTextColor(color(R.color.gold)) },5)
            add(p,text(item.description,14f,secondary=true),6); add(p,bar(ProgressRules.percent(item.current.coerceAtMost(item.target),item.target),item.earned),4)
            add(p,text("${item.current.coerceAtMost(item.target)} / ${item.target}",13f,secondary=true),0)
        }
        add(content,text(getString(R.string.ui_seriya_pravilnyh_otvetov_uchityvaets),12f,secondary=true))
        bottom(R.string.back) { progress() }
    }
    private fun themeName(mode: String): String = getString(when(mode) { ThemeSettings.LIGHT -> R.string.theme_light; ThemeSettings.SYSTEM -> R.string.theme_system; else -> R.string.theme_dark })
    private fun chooseTheme() {
        val modes=listOf(ThemeSettings.DARK,ThemeSettings.LIGHT,ThemeSettings.SYSTEM)
        AlertDialog.Builder(this).setTitle(getString(R.string.theme_title))
            .setSingleChoiceItems(modes.map { themeName(it) }.toTypedArray(),modes.indexOf(ThemeSettings.mode(this))) { dialog,which -> dialog.dismiss(); ThemeSettings.save(this,modes[which]) }
            .setNegativeButton(getString(R.string.ui_otmena),null).show()
    }
    private fun reminders() {
        start("reminders",getString(R.string.reminders))
        val enabled=StudyReminder.enabled(this)
        val p=panel(); add(p,text(if(enabled) getString(R.string.ui_napominaniya_vklyucheny_2) else getString(R.string.ui_napominaniya_vyklyucheny),18f,true),8)
        val time=String.format(java.util.Locale.getDefault(),"%02d:%02d",StudyReminder.hour(this),StudyReminder.minute(this))
        add(p,text(time,32f,true).apply { gravity=Gravity.CENTER; setTextColor(color(R.color.sql_keyword)) },4)
        add(p,text(getString(R.string.ui_ezhednevno_po_mestnomu_vremeni),14f,secondary=true),0)
        add(content,button(getString(R.string.ui_vybrat_vremya),true) { android.app.TimePickerDialog(this,{ _,hour,minute -> StudyReminder.saveTime(this,hour,minute); if(StudyReminder.enabled(this)) StudyReminder.schedule(this); reminders() },StudyReminder.hour(this),StudyReminder.minute(this),true).show() })
        add(content,button(if(enabled) getString(R.string.ui_vyklyuchit_napominaniya) else getString(R.string.ui_vklyuchit_napominaniya)) {
            if(enabled) { StudyReminder.disable(this); reminders() }
            else if(android.os.Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),74)
            else enableReminder()
        })
        if(StudyReminder.canNotify(this)) add(content,button(getString(R.string.ui_testovoe_uvedomlenie),true) { if(StudyReminder.showNotification(this,true)) toast(getString(R.string.ui_uvedomlenie_otpravleno)) else toast(getString(R.string.ui_ne_udalos_pokazat_uvedomlenie)) })
        if(!StudyReminder.canNotify(this)) {
            add(content,text(getString(R.string.ui_uvedomleniya_zaprescheny_sistemoy_ra),14f,secondary=true))
            add(content,button(getString(R.string.ui_nastroyki_uvedomleniy_android),true) {
                val intent=if(android.os.Build.VERSION.SDK_INT>=26) Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,packageName) else Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:$packageName"))
                try { startActivity(intent) } catch (_: ActivityNotFoundException) { startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:$packageName"))) }
            })
        }
        bottom(R.string.back) { settings() }
    }
    private fun enableReminder() {
        if(StudyReminder.enable(this)) toast(getString(R.string.ui_napominaniya_vklyucheny)) else toast(getString(R.string.ui_razreshite_uvedomleniya_v_nastroykah))
        reminders()
    }
    override fun onRequestPermissionsResult(requestCode: Int,permissions: Array<out String>,grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode,permissions,grantResults)
        if(requestCode==74) { if(grantResults.firstOrNull()==android.content.pm.PackageManager.PERMISSION_GRANTED) enableReminder() else { toast(getString(R.string.ui_razreshenie_ne_predostavleno)); reminders() } }
    }
    private fun toast(s: String) { Toast.makeText(this,s,Toast.LENGTH_SHORT).show() }
    private fun goBack() { if(busy) return; hideKeyboard(); when(screen) { "home" -> finish(); "task" -> theory(); "result" -> showTask(); "finish" -> theory(); "preview" -> schema(schemaFrom); "schema" -> when(schemaFrom) { "task" -> showTask(); "theory" -> theory(); "sandbox" -> sandbox(); else -> home() }; "sandbox" -> { sandboxDraft=editor?.text?.toString() ?: sandboxDraft; home() }; "history" -> if(historyFrom=="sandbox") sandbox() else home(); "achievements" -> progress(); "reminders" -> settings(); else -> home() } }
    @Deprecated("Deprecated in Android") override fun onBackPressed() { goBack() }
    override fun onDestroy() { if(::session.isInitialized) worker.execute { session.close() }; worker.shutdown(); super.onDestroy(); _b = null }
}
