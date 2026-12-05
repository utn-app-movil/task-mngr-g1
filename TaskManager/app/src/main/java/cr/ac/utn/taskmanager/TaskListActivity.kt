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

    private val filterOptions = arrayOf(
        "TODAS",
        "PENDING",
        "IN_PROGRESS",
        "COMPLETED",
        "CANCELLED"
    )

    private var firstOpening = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_task_list)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { v, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }

        tvTotalTasks = findViewById(R.id.tvTotalTasks_List)
        tvPendingCount = findViewById(R.id.tvPendingCount_List)
        tvInProgressCount = findViewById(R.id.tvInProgressCount_List)
        tvCompletedCount = findViewById(R.id.tvCompletedCount_List)
        tvCancelledCount = findViewById(R.id.tvCancelledCount_List)

        spFilterStatus = findViewById(R.id.spFilterStatus_List)

        val recycler = findViewById<RecyclerView>(
            R.id.rvTasks_List
        )

        taskAdapter = TaskListAdapter(
            emptyList(),
            this
        )

        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = taskAdapter

        setupFilterSpinner()
        observeViewModel()
    }

    override fun onResume() {
        super.onResume()

        if (firstOpening) {
            firstOpening = false
        } else {
            taskViewModel.refreshData()
        }
    }

    private fun setupFilterSpinner() {

        val filterAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            filterOptions
        )

        filterAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spFilterStatus.adapter = filterAdapter

        spFilterStatus.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {

                    val selectedFilter =
                        filterOptions[position]

                    taskViewModel.filterTasksByStatus(
                        selectedFilter
                    )
                }

                override fun onNothingSelected(
                    parent: AdapterView<*>?
                ) {
                }
            }
    }

    private fun observeViewModel() {

        val progressDialog = util.showProgressDialog(
            this,
            getString(R.string.TextLoading)
        )

        var isFirstLoad = true

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                launch {

                    taskViewModel.tasks.collect { tasks ->

                        // La lista ya viene filtrada desde la API.
                        taskAdapter.updateTasks(tasks)

                        if (isFirstLoad) {
                            isFirstLoad = false
                            progressDialog.dismiss()
                        }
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
