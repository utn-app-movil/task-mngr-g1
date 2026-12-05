package cr.ac.utn.taskmanager

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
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
    private var progressDialog: AlertDialog? = null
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

    override fun onRestart() {
        super.onRestart()
        taskViewModel.refreshAll()
    }

    override fun onDestroy() {
        progressDialog?.dismiss()
        super.onDestroy()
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
                // posicion 0 = TODAS, se manda null para que el API devuelva todo
                if (position == 0) {
                    taskViewModel.setStatusFilter(null)
                } else {
                    taskViewModel.setStatusFilter(filterOptions[position])
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    taskViewModel.tasks.collect { tasks ->
                        taskAdapter.updateTasks(tasks)
                    }
                }

                launch {
                    taskViewModel.taskMetrics.collect { metrics ->
                        if (metrics != null) {
                            tvTotalTasks.text = getString(R.string.TextMetricTotal) + " " + metrics.totalTasks
                            tvPendingCount.text = getString(R.string.TextMetricPending) + " " + metrics.pendingCount
                            tvInProgressCount.text = getString(R.string.TextMetricInProgress) + " " + metrics.inProgressCount
                            tvCompletedCount.text = getString(R.string.TextMetricCompleted) + " " + metrics.completedCount
                            tvCancelledCount.text = getString(R.string.TextMetricCancelled) + " " + metrics.cancelledCount
                        }
                    }
                }

                // ProgressDialog mientras se espera la respuesta del API
                launch {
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
                }

                launch {
                    taskViewModel.errorMessage.collect { message ->
                        if (message != null) {
                            Toast.makeText(this@TaskListActivity, message, Toast.LENGTH_LONG).show()
                            taskViewModel.clearError()
                        }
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
