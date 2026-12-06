package cr.ac.utn.taskmanager

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.util.EXTRA_MESSAGE_ID
import cr.ac.utn.taskmanager.util.util
import cr.ac.utn.taskmanager.viewmodel.TaskViewModel
import kotlinx.coroutines.launch

class TaskListActivity : AppCompatActivity(), OnItemClickListener {

    private val taskViewModel: TaskViewModel by viewModels {
        TaskViewModel.Factory(application)
    }

    private lateinit var taskAdapter: TaskListAdapter
    private lateinit var tvTotalTasks: TextView
    private lateinit var tvPendingCount: TextView
    private lateinit var tvInProgressCount: TextView
    private lateinit var tvCompletedCount: TextView
    private lateinit var tvCancelledCount: TextView
    private lateinit var spFilterStatus: Spinner

    private var allTasksList: List<Task> = emptyList()
    private val filterOptions = arrayOf("TODAS", "PENDING", "IN_PROGRESS", "COMPLETED", "CANCELLED")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_task_list)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        tvTotalTasks = findViewById(R.id.tvTotalTasks_List)
        tvPendingCount = findViewById(R.id.tvPendingCount_List)
        tvInProgressCount = findViewById(R.id.tvInProgressCount_List)
        tvCompletedCount = findViewById(R.id.tvCompletedCount_List)
        tvCancelledCount = findViewById(R.id.tvCancelledCount_List)
        spFilterStatus = findViewById(R.id.spFilterStatus_List)

        setupFilterSpinner()

        val recycler = findViewById<RecyclerView>(R.id.rvTasks_List)
        taskAdapter = TaskListAdapter(emptyList(), this)
        recycler.layoutManager = LinearLayoutManager(applicationContext)
        recycler.adapter = taskAdapter

        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        taskViewModel.refreshTasks()
    }

    private fun setupFilterSpinner() {
        val filterAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            filterOptions
        )
        filterAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spFilterStatus.adapter = filterAdapter

        spFilterStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                applyCurrentFilter()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun applyCurrentFilter() {
        val selectedFilter = filterOptions[spFilterStatus.selectedItemPosition]
        val filtered = if (selectedFilter == "TODAS") {
            allTasksList
        } else {
            allTasksList.filter { it.status.name.equals(selectedFilter, ignoreCase = true) }
        }
        taskAdapter.updateTasks(filtered)
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {

                launch {
                    taskViewModel.tasks.collect { tasks ->
                        allTasksList = tasks
                        applyCurrentFilter()
                    }
                }

                launch {
                    taskViewModel.taskMetrics.collect { metrics ->
                        if (metrics != null) {
                            tvTotalTasks.text =
                                "Total: ${metrics.totalTasks}"

                            tvPendingCount.text =
                                "Pending: ${metrics.pendingCount}"

                            tvInProgressCount.text =
                                "In Progress: ${metrics.inProgressCount}"

                            tvCompletedCount.text =
                                "Completed: ${metrics.completedCount}"

                            tvCancelledCount.text =
                                "Cancelled: ${metrics.cancelledCount}"
                        }
                    }
                }

                launch {
                    taskViewModel.errorMessage.collect { message ->
                        if (message != null) {
                            android.widget.Toast.makeText(
                                this@TaskListActivity,
                                message,
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }

                launch {
                    var progressDialog: android.app.AlertDialog? = null

                    try {
                        taskViewModel.isLoading.collect { loading ->
                            if (loading) {
                                if (progressDialog == null) {
                                    progressDialog = util.showProgressDialog(
                                        this@TaskListActivity,
                                        getString(R.string.TextLoading)
                                    )
                                }
                            } else {
                                progressDialog?.dismiss()
                                progressDialog = null
                            }
                        }
                    } finally {
                        progressDialog?.dismiss()
                    }
                }
            }
        }
    }

    override fun onItemClick(task: Task) {
        util.openActivity(
            this,
            TaskActivity::class.java,
            EXTRA_MESSAGE_ID,
            task.id.toString()
        )
    }
}
