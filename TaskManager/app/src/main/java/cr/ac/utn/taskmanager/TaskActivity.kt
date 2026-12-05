package cr.ac.utn.taskmanager

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageButton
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
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskPriority
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.util.EXTRA_MESSAGE_ID
import cr.ac.utn.taskmanager.util.util
import cr.ac.utn.taskmanager.viewmodel.TaskViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar

class TaskActivity : AppCompatActivity(), DatePickerDialog.OnDateSetListener {

    private lateinit var txtId: EditText
    private lateinit var txtTitle: EditText
    private lateinit var txtDescription: EditText
    private lateinit var spStatus: Spinner
    private lateinit var spPriority: Spinner
    private lateinit var spAssignTo: Spinner
    private lateinit var spParentTask: Spinner
    private lateinit var txtObservation: EditText
    private lateinit var tvDueDate: TextView
    private lateinit var txtCancellationReason: EditText
    private lateinit var lblCancellationReason: TextView
    private lateinit var tvStatusChangeDate: TextView
    private lateinit var btnDueDate: ImageButton
    private var dueDay: Int = 0
    private var dueMonth: Int = 0
    private var dueYear: Int = 0
    private var isEditMode: Boolean = false
    private var currentTaskId: Int = 0
    private var currentParentTaskId: Int? = null
    private var peopleList: List<String> = emptyList()
    private var statusList: List<TaskStatus> = emptyList()
    private var eligibleParents: List<Task> = emptyList()
    private var parentOptions: List<Task> = emptyList()

    private val taskViewModel: TaskViewModel by viewModels {
        TaskViewModel.Factory(application)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_task)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        txtId = findViewById(R.id.txtId_Task)
        txtTitle = findViewById(R.id.txtTitle_Task)
        txtDescription = findViewById(R.id.txtDescription_Task)
        spStatus = findViewById(R.id.spStatus_Task)
        spPriority = findViewById(R.id.spPriority_Task)
        txtObservation = findViewById(R.id.txtObservation_Task)
        spAssignTo = findViewById(R.id.spAssignTo_Task)
        spParentTask = findViewById(R.id.spParentTask_Task)
        tvDueDate = findViewById(R.id.tvDueDate_Task)
        txtCancellationReason = findViewById(R.id.txtCancellationReason_Task)
        lblCancellationReason = findViewById(R.id.lblCancellationReason_Task)
        tvStatusChangeDate = findViewById(R.id.tvStatusChangeDate_Task)

        setupSpinners()
        observeEligibleParents()

        val btnSearch = findViewById<ImageButton>(R.id.btnSearch_Task)
        btnDueDate = findViewById(R.id.btnDueDate_Task)

        resetDate()
        val taskId = intent.getStringExtra(EXTRA_MESSAGE_ID)?.toIntOrNull()
        if (taskId != null) {
            txtId.setText(taskId.toString())
            searchTask(taskId)
        }

        btnSearch.setOnClickListener {
            val id = txtId.text.toString().trim().toIntOrNull()
            if (id != null) {
                searchTask(id)
            } else {
                Toast.makeText(this, getString(R.string.TextDataNoFound), Toast.LENGTH_LONG).show()
            }
        }

        btnDueDate.setOnClickListener {
            showDatePickerDialog()
        }
    }

    override fun onDateSet(view: android.widget.DatePicker?, year: Int, month: Int, dayOfMonth: Int) {
        dueDay = dayOfMonth
        dueMonth = month + 1
        dueYear = year
        tvDueDate.text = getDateFormatString(dueDay, dueMonth, dueYear)
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        val inflater: MenuInflater = menuInflater
        inflater.inflate(R.menu.crud_actions, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu?): Boolean {
        menu?.findItem(R.id.mnuDelete)?.isVisible = isEditMode
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.mnuSave -> {
                if (isEditMode) {
                    util.showDialogCondition(
                        this,
                        getString(R.string.TextSaveQuestion)
                    ) { saveTask() }
                } else {
                    saveTask()
                }
                true
            }
            R.id.mnuDelete -> {
                util.showDialogCondition(
                    this,
                    getString(R.string.TextDeleteQuestion)
                ) { deleteTask() }
                true
            }
            R.id.mnuCancel -> {
                cleanScreen()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun setupSpinners() {
        updateStatusSpinner(null)
        spStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                showCancellationReason(statusList[position] == TaskStatus.CANCELLED)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        val priorityAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            TaskPriority.entries.toTypedArray()
        )
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spPriority.adapter = priorityAdapter

        peopleList = util.loadPeopleFromAssets(this)
        val peopleAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            peopleList
        )
        peopleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spAssignTo.adapter = peopleAdapter
    }

    private fun updateStatusSpinner(currentStatus: TaskStatus?) {
        statusList = when (currentStatus) {
            TaskStatus.PENDING -> listOf(TaskStatus.PENDING, TaskStatus.IN_PROGRESS, TaskStatus.CANCELLED)
            TaskStatus.IN_PROGRESS -> listOf(TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED, TaskStatus.CANCELLED)
            TaskStatus.COMPLETED -> listOf(TaskStatus.COMPLETED)
            TaskStatus.CANCELLED -> listOf(TaskStatus.CANCELLED)
            null -> listOf(TaskStatus.PENDING)
        }
        val statusAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            statusList
        )
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spStatus.adapter = statusAdapter
    }

    private fun showCancellationReason(show: Boolean) {
        val visibility = if (show) View.VISIBLE else View.GONE
        lblCancellationReason.visibility = visibility
        txtCancellationReason.visibility = visibility
    }

    private fun observeEligibleParents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                taskViewModel.eligibleParentTasks.collect { parents ->
                    eligibleParents = parents
                    loadParentSpinner()
                }
            }
        }
    }

    private fun loadParentSpinner() {
        parentOptions = eligibleParents.filter { it.id != currentTaskId }
        val options = mutableListOf(getString(R.string.TextNoParentTask))
        options.addAll(parentOptions.map { "${it.id} - ${it.title}" })

        val parentAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            options
        )
        parentAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spParentTask.adapter = parentAdapter

        updateParentSpinnerSelection()
    }

    private fun updateParentSpinnerSelection() {
        val index = parentOptions.indexOfFirst { it.id == currentParentTaskId }
        spParentTask.setSelection(if (index >= 0) index + 1 else 0)
    }

    private fun resetDate() {
        val calendar = Calendar.getInstance()
        dueYear = calendar.get(Calendar.YEAR)
        dueMonth = calendar.get(Calendar.MONTH) + 1
        dueDay = calendar.get(Calendar.DAY_OF_MONTH)
    }

    private fun showDatePickerDialog() {
        val datePickerDialog = DatePickerDialog(this, this, dueYear, dueMonth - 1, dueDay)
        datePickerDialog.show()
    }

    private fun searchTask(id: Int) {
        val progressDialog = util.showProgressDialog(this, getString(R.string.TextLoading))
        lifecycleScope.launch {
            try {
                val task = taskViewModel.getTaskById(id)
                if (task != null) {
                    isEditMode = true
                    currentTaskId = task.id
                    currentParentTaskId = task.parentTaskId
                    txtId.isEnabled = false
                    txtTitle.setText(task.title)
                    txtDescription.setText(task.description)
                    updateStatusSpinner(task.status)
                    spPriority.setSelection(task.priority.ordinal)
                    spAssignTo.setSelection(peopleList.indexOf(task.assignedTo).coerceAtLeast(0))
                    loadParentSpinner()

                    txtObservation.setText(task.notes)
                    txtCancellationReason.setText(task.cancellationReason ?: "")
                    tvStatusChangeDate.text = task.statusChangeDateTime?.let {
                        getString(R.string.TextLastStatusChange, it.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")))
                    } ?: ""
                    val dueDateStr = getDateFormatString(
                        task.dueDate.dayOfMonth,
                        task.dueDate.monthValue,
                        task.dueDate.year
                    )
                    tvDueDate.text = dueDateStr
                    dueDay = task.dueDate.dayOfMonth
                    dueMonth = task.dueDate.monthValue
                    dueYear = task.dueDate.year

                    val isEditable = task.status != TaskStatus.COMPLETED && task.status != TaskStatus.CANCELLED
                    setFormEnabled(isEditable)
                    if (!isEditable) {
                        Toast.makeText(
                            this@TaskActivity,
                            getString(R.string.TextTaskNotEditable),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    invalidateOptionsMenu()
                } else {
                    Toast.makeText(
                        this@TaskActivity,
                        getString(R.string.TextDataNoFound),
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                cleanScreen()
                Toast.makeText(
                    this@TaskActivity,
                    e.message.toString(),
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                progressDialog.dismiss()
            }
        }
    }

    private fun getDateFormatString(dayOfMonth: Int, monthValue: Int, yearValue: Int): String {
        return "${if (dayOfMonth < 10) "0" else ""}$dayOfMonth/${if (monthValue < 10) "0" else ""}$monthValue/$yearValue"
    }

    private fun cleanScreen() {
        resetDate()
        isEditMode = false
        currentTaskId = 0
        currentParentTaskId = null
        txtId.isEnabled = true
        txtId.setText("")
        txtTitle.setText("")
        txtDescription.setText("")
        updateStatusSpinner(null)
        spPriority.setSelection(0)
        spAssignTo.setSelection(0)
        loadParentSpinner()
        txtObservation.setText("")
        txtCancellationReason.setText("")
        tvDueDate.text = ""
        tvStatusChangeDate.text = ""
        setFormEnabled(true)
        invalidateOptionsMenu()
    }

    private fun setFormEnabled(enabled: Boolean) {
        txtTitle.isEnabled = enabled
        txtDescription.isEnabled = enabled
        spStatus.isEnabled = enabled
        spPriority.isEnabled = enabled
        spAssignTo.isEnabled = enabled
        spParentTask.isEnabled = enabled
        txtCancellationReason.isEnabled = enabled
        txtObservation.isEnabled = enabled
        btnDueDate.isEnabled = enabled
    }

    private fun isValidationData(): Boolean {
        return txtTitle.text.toString().trim().isNotBlank()
                && txtDescription.text.toString().trim().isNotBlank()
                && spStatus.selectedItem != null
                && spPriority.selectedItem != null
                && tvDueDate.text.toString().trim().isNotBlank()
                && txtObservation.text.toString().trim().isNotBlank()
                && spAssignTo.selectedItem != null
    }

    private fun saveTask() {
        if (!isValidationData()) {
            Toast.makeText(
                this@TaskActivity,
                "Datos incompletos",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val dueDate = util.parseStringToDateModern(
            tvDueDate.text.toString(),
            "dd/MM/yyyy"
        )
        if (dueDate == null) {
            Toast.makeText(this, getString(R.string.TextSaveError), Toast.LENGTH_LONG).show()
            return
        }

        val parentPosition = spParentTask.selectedItemPosition
        val parentTaskId = if (parentPosition > 0) parentOptions[parentPosition - 1].id else null

        val task = Task(
            id = currentTaskId,
            title = txtTitle.text.toString().trim(),
            description = txtDescription.text.toString().trim(),
            dueDate = dueDate,
            creationDate = LocalDate.now(),
            status = statusList[spStatus.selectedItemPosition],
            assignedTo = spAssignTo.selectedItem.toString(),
            priority = spPriority.selectedItem as TaskPriority,
            notes = txtObservation.text.toString().trim(),
            parentTaskId = parentTaskId,
            cancellationReason = txtCancellationReason.text.toString().trim()
        )

        val progressDialog = util.showProgressDialog(this, getString(R.string.TextSaving))
        val onResult: (Boolean, String?) -> Unit = { success, error ->
            progressDialog.dismiss()
            if (success) {
                cleanScreen()
                Toast.makeText(
                    this@TaskActivity,
                    getString(R.string.TextSaveSuccess),
                    Toast.LENGTH_LONG
                ).show()
            } else {
                Toast.makeText(
                    this@TaskActivity,
                    error ?: getString(R.string.TextSaveError),
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        if (!isEditMode) {
            taskViewModel.saveTask(task, onResult)
        } else {
            taskViewModel.updateTask(task, onResult)
        }
    }

    private fun deleteTask() {
        if (currentTaskId <= 0) return
        val progressDialog = util.showProgressDialog(this, getString(R.string.TextDeleting))
        taskViewModel.removeTask(currentTaskId) { success, error ->
            progressDialog.dismiss()
            if (success) {
                cleanScreen()
                Toast.makeText(
                    this@TaskActivity,
                    getString(R.string.TextDeleteSuccess),
                    Toast.LENGTH_LONG
                ).show()
            } else {
                Toast.makeText(
                    this@TaskActivity,
                    error ?: getString(R.string.TextDeleteError),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}