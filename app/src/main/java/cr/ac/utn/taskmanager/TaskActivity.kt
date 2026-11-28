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
import java.time.LocalDateTime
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
    private lateinit var lblCancellationReason: TextView
    private lateinit var txtCancellationReason: EditText
    private lateinit var tvStatusChangeDate: TextView
    private lateinit var tvDueDate: TextView
    private lateinit var btnDueDate: ImageButton

    private var dueDay: Int = 0
    private var dueMonth: Int = 0
    private var dueYear: Int = 0
    private var isEditMode: Boolean = false

    private var peopleList: List<String> = emptyList()
    private var eligibleParentList: List<Task> = emptyList()
    private var currentTaskIdBeingEdited: String? = null
    private var selectedParentId: String? = null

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
        lblCancellationReason = findViewById(R.id.lblCancellationReason_Task)
        txtCancellationReason = findViewById(R.id.txtCancellationReason_Task)
        tvStatusChangeDate = findViewById(R.id.tvStatusChangeDate_Task)

        setupSpinners()
        observeEligibleParents()

        val btnSearch = findViewById<ImageButton>(R.id.btnSearch_Task)
        btnDueDate = findViewById(R.id.btnDueDate_Task)

        resetDate()

        val taskId = intent.getStringExtra(EXTRA_MESSAGE_ID)
        if (!taskId.isNullOrBlank()) {
            txtId.setText(taskId)
            searchTask(taskId)
        } else {
            cleanScreen()
        }

        btnSearch.setOnClickListener {
            searchTask(txtId.text.trim().toString())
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
        val statusAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            TaskStatus.entries.toTypedArray()
        )
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spStatus.adapter = statusAdapter

        spStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selectedStatus = parent?.getItemAtPosition(position) as? TaskStatus
                if (selectedStatus == TaskStatus.CANCELLED) {
                    lblCancellationReason.visibility = View.VISIBLE
                    txtCancellationReason.visibility = View.VISIBLE
                } else {
                    lblCancellationReason.visibility = View.GONE
                    txtCancellationReason.visibility = View.GONE
                }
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
        val assignAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            peopleList
        )
        assignAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spAssignTo.adapter = assignAdapter
    }

    private fun observeEligibleParents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                taskViewModel.eligibleParentTasks.collect { parents ->
                    eligibleParentList = parents.filter { it.id != currentTaskIdBeingEdited }

                    val parentOptions = mutableListOf("Ninguna (Tarea Principal)")
                    parentOptions.addAll(eligibleParentList.map { "[#${it.id}] ${it.title}" })

                    val parentAdapter = ArrayAdapter(
                        this@TaskActivity,
                        android.R.layout.simple_spinner_item,
                        parentOptions
                    )
                    parentAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    spParentTask.adapter = parentAdapter

                    updateParentSpinnerSelection()
                }
            }
        }
    }

    private fun updateParentSpinnerSelection() {
        if (selectedParentId != null) {
            val index = eligibleParentList.indexOfFirst { it.id == selectedParentId }
            if (index >= 0) {
                spParentTask.setSelection(index + 1)
            } else {
                spParentTask.setSelection(0)
            }
        } else {
            spParentTask.setSelection(0)
        }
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

    private fun searchTask(id: String) {
        if (id.isBlank()) return
        val progressDialog = util.showProgressDialog(this, getString(R.string.TextLoading))
        lifecycleScope.launch {
            try {
                val task = taskViewModel.getTaskById(id)
                if (task != null) {
                    isEditMode = true
                    currentTaskIdBeingEdited = task.id
                    txtId.setText(task.id)
                    txtId.isEnabled = false

                    txtTitle.setText(task.title)
                    txtDescription.setText(task.description)
                    spStatus.setSelection(task.status.ordinal)
                    spPriority.setSelection(task.priority.ordinal)

                    val personIndex = peopleList.indexOf(task.assignedTo)
                    if (personIndex >= 0) {
                        spAssignTo.setSelection(personIndex)
                    }

                    selectedParentId = task.parentId
                    updateParentSpinnerSelection()

                    txtObservation.setText(task.notes)
                    txtCancellationReason.setText(task.cancellationReason ?: "")

                    dueDay = task.dueDate.dayOfMonth
                    dueMonth = task.dueDate.monthValue
                    dueYear = task.dueDate.year
                    tvDueDate.text = getDateFormatString(dueDay, dueMonth, dueYear)

                    if (task.statusChangeDate != null) {
                        val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
                        tvStatusChangeDate.text = "Último cambio de estado: ${task.statusChangeDate.format(formatter)}"
                    } else {
                        tvStatusChangeDate.text = ""
                    }

                    if (task.status == TaskStatus.COMPLETED || task.status == TaskStatus.CANCELLED) {
                        setInputsEnabled(false)
                        Toast.makeText(
                            this@TaskActivity,
                            "Una tarea completada o cancelada no se puede modificar",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        setInputsEnabled(true)
                        spStatus.isEnabled = true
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

    private fun setInputsEnabled(enabled: Boolean) {
        txtTitle.isEnabled = enabled
        txtDescription.isEnabled = enabled
        spStatus.isEnabled = enabled
        spPriority.isEnabled = enabled
        spAssignTo.isEnabled = enabled
        spParentTask.isEnabled = enabled
        txtObservation.isEnabled = enabled
        txtCancellationReason.isEnabled = enabled
        btnDueDate.isEnabled = enabled
    }

    private fun getDateFormatString(dayOfMonth: Int, monthValue: Int, yearValue: Int): String {
        return "${if (dayOfMonth < 10) "0" else ""}$dayOfMonth/${if (monthValue < 10) "0" else ""}$monthValue/$yearValue"
    }

    private fun cleanScreen() {
        resetDate()
        isEditMode = false
        currentTaskIdBeingEdited = null
        selectedParentId = null

        setInputsEnabled(true)
        txtId.isEnabled = false

        lifecycleScope.launch {
            val nextId = taskViewModel.getNextIncrementalId()
            txtId.setText(nextId)
        }

        txtTitle.setText("")
        txtDescription.setText("")
        spStatus.setSelection(TaskStatus.PENDING.ordinal)
        spStatus.isEnabled = false

        spPriority.setSelection(0)
        if (peopleList.isNotEmpty()) {
            spAssignTo.setSelection(0)
        }
        spParentTask.setSelection(0)

        txtObservation.setText("")
        txtCancellationReason.setText("")
        lblCancellationReason.visibility = View.GONE
        txtCancellationReason.visibility = View.GONE
        tvStatusChangeDate.text = ""

        tvDueDate.text = getDateFormatString(dueDay, dueMonth, dueYear)
        invalidateOptionsMenu()
    }

    private fun isValidationData(): Boolean {
        return txtId.text.toString().trim().isNotBlank()
                && txtTitle.text.toString().trim().isNotBlank()
                && txtDescription.text.toString().trim().isNotBlank()
                && spStatus.selectedItem != null
                && spPriority.selectedItem != null
                && tvDueDate.text.toString().trim().isNotBlank()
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

        val targetStatus = spStatus.selectedItem as TaskStatus
        val targetPriority = spPriority.selectedItem as TaskPriority
        val targetAssignTo = spAssignTo.selectedItem.toString()

        val parentPosition = spParentTask.selectedItemPosition
        val parentId = if (parentPosition > 0 && (parentPosition - 1) < eligibleParentList.size) {
            eligibleParentList[parentPosition - 1].id
        } else {
            null
        }

        val parsedDueDate = util.parseStringToDateModern(tvDueDate.text.toString(), "dd/MM/yyyy")
            ?: LocalDate.of(dueYear, dueMonth, dueDay)

        if (!isEditMode && targetStatus != TaskStatus.PENDING) {
            Toast.makeText(
                this@TaskActivity,
                "Las tareas deben insertarse en estado Pendiente.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        if (targetStatus == TaskStatus.CANCELLED) {
            val reason = txtCancellationReason.text.toString().trim()
            if (reason.isBlank()) {
                Toast.makeText(
                    this@TaskActivity,
                    "Cuando una tarea se mueve a Cancelada debe indicarse la razón de la cancelación.",
                    Toast.LENGTH_LONG
                ).show()
                return
            }
        }

        if (targetStatus == TaskStatus.IN_PROGRESS) {
            if (parsedDueDate.isBefore(LocalDate.now())) {
                Toast.makeText(
                    this@TaskActivity,
                    "No se puede mover a En Progreso si la fecha de vencimiento es menor a la fecha actual.",
                    Toast.LENGTH_LONG
                ).show()
                return
            }
        }

        val taskId = txtId.text.toString().trim()
        val progressDialog = util.showProgressDialog(this, getString(R.string.TextSaving))

        lifecycleScope.launch {
            try {
                val existingTask = taskViewModel.getTaskById(taskId)

                if (existingTask != null && !isEditMode) {
                    progressDialog.dismiss()
                    Toast.makeText(
                        this@TaskActivity,
                        getString(R.string.TextDuplicateData),
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }

                if (existingTask != null) {
                    val currentStatus = existingTask.status

                    if (currentStatus == TaskStatus.COMPLETED || currentStatus == TaskStatus.CANCELLED) {
                        progressDialog.dismiss()
                        Toast.makeText(
                            this@TaskActivity,
                            "Una tarea completada o cancelada no se puede modificar.",
                            Toast.LENGTH_LONG
                        ).show()
                        return@launch
                    }

                    if (currentStatus == TaskStatus.PENDING) {
                        if (targetStatus == TaskStatus.COMPLETED) {
                            progressDialog.dismiss()
                            Toast.makeText(
                                this@TaskActivity,
                                "Una tarea en estado Pendiente sólo puede moverse a En Progreso o Cancelada.",
                                Toast.LENGTH_LONG
                            ).show()
                            return@launch
                        }
                    }

                    if (currentStatus == TaskStatus.IN_PROGRESS) {
                        if (targetStatus == TaskStatus.PENDING) {
                            progressDialog.dismiss()
                            Toast.makeText(
                                this@TaskActivity,
                                "Una tarea En Progreso no puede moverse a Pendiente.",
                                Toast.LENGTH_LONG
                            ).show()
                            return@launch
                        }
                    }
                }

                val statusChangeDate = if (!isEditMode) {
                    LocalDateTime.now()
                } else if (existingTask != null && existingTask.status != targetStatus) {
                    LocalDateTime.now()
                } else {
                    existingTask?.statusChangeDate ?: LocalDateTime.now()
                }

                val taskToSave = Task(
                    id = taskId,
                    title = txtTitle.text.toString().trim(),
                    description = txtDescription.text.toString().trim(),
                    dueDate = parsedDueDate,
                    creationDate = existingTask?.creationDate ?: LocalDate.now(),
                    status = if (!isEditMode) TaskStatus.PENDING else targetStatus,
                    assignedTo = targetAssignTo,
                    priority = targetPriority,
                    notes = txtObservation.text.toString().trim(),
                    parentId = parentId,
                    cancellationReason = if (targetStatus == TaskStatus.CANCELLED) txtCancellationReason.text.toString().trim() else null,
                    statusChangeDate = statusChangeDate
                )

                val onCompleteCallback = {
                    progressDialog.dismiss()
                    cleanScreen()
                    Toast.makeText(
                        this@TaskActivity,
                        getString(R.string.TextSaveSuccess),
                        Toast.LENGTH_LONG
                    ).show()
                }

                if (!isEditMode) {
                    taskViewModel.saveTask(taskToSave, onCompleteCallback)
                } else {
                    taskViewModel.updateTask(taskToSave, onCompleteCallback)
                }

            } catch (e: Exception) {
                progressDialog.dismiss()
                Toast.makeText(
                    this@TaskActivity,
                    e.message.toString(),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun deleteTask() {
        val id = txtId.text.toString().trim()
        if (id.isBlank()) return
        val progressDialog = util.showProgressDialog(this, getString(R.string.TextDeleting))
        taskViewModel.removeTask(id) {
            progressDialog.dismiss()
            cleanScreen()
            Toast.makeText(
                this@TaskActivity,
                getString(R.string.TextDeleteSuccess),
                Toast.LENGTH_LONG
            ).show()
        }
    }
}