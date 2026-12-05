package cr.ac.utn.taskmanager

import android.app.DatePickerDialog
import android.app.AlertDialog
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
import cr.ac.utn.taskmanager.domain.model.Product
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskPriority
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.util.EXTRA_MESSAGE_ID
import cr.ac.utn.taskmanager.util.util
import cr.ac.utn.taskmanager.viewmodel.PeopleViewModel
import cr.ac.utn.taskmanager.viewmodel.ProductViewModel
import cr.ac.utn.taskmanager.viewmodel.TaskViewModel
import kotlinx.coroutines.CancellationException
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
    private lateinit var spRequiredProduct: Spinner
    private lateinit var txtCancellationReason: EditText
    private lateinit var lblCancellationReason: TextView
    private lateinit var txtObservation: EditText
    private lateinit var tvDueDate: TextView
    private lateinit var tvStatusChangeDate: TextView
    private lateinit var btnDueDate: ImageButton
    private lateinit var btnSearch: ImageButton

    private var dueDay: Int = 0
    private var dueMonth: Int = 0
    private var dueYear: Int = 0
    private var isEditMode: Boolean = false
    private var currentTask: Task? = null
    private var isBusy = false
    private var progressDialog: AlertDialog? = null

    private var selectablePeople: List<String> = emptyList()
    private var eligibleParentsList: List<Task> = emptyList()
    private var allParentTasksList: List<Task> = emptyList()
    private var availableProductsList: List<Product> = emptyList()
    private var availableStatusList: List<TaskStatus> = emptyList()
    private var currentParentTaskId: Int? = null
    private var currentProductId: Int? = null

    private val taskViewModel: TaskViewModel by viewModels {
        TaskViewModel.Factory(application)
    }

    private val productViewModel: ProductViewModel by viewModels {
        ProductViewModel.Factory(application)
    }

    private val peopleViewModel: PeopleViewModel by viewModels {
        PeopleViewModel.Factory(application)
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
        spAssignTo = findViewById(R.id.spAssignTo_Task)
        spParentTask = findViewById(R.id.spParentTask_Task)
        spRequiredProduct = findViewById(R.id.spRequiredProduct_Task)
        txtCancellationReason = findViewById(R.id.txtCancellationReason_Task)
        lblCancellationReason = findViewById(R.id.lblCancellationReason_Task)
        txtObservation = findViewById(R.id.txtObservation_Task)
        tvDueDate = findViewById(R.id.tvDueDate_Task)
        tvStatusChangeDate = findViewById(R.id.tvStatusChangeDate_Task)

        btnSearch = findViewById(R.id.btnSearch_Task)
        btnDueDate = findViewById(R.id.btnDueDate_Task)

        setupSpinners()
        observePeople()
        observeEligibleParents()
        observeProducts()
        observeErrors()
        taskViewModel.loadEligibleParents()

        resetDate()
        val taskIdStr = intent.getStringExtra(EXTRA_MESSAGE_ID)
        val taskId = taskIdStr?.toIntOrNull()
        if (taskId != null && taskId > 0) {
            txtId.setText(taskId.toString())
            searchTask(taskId)
        } else {
            cleanScreen()
        }

        btnSearch.setOnClickListener {
            val id = txtId.text.trim().toString().toIntOrNull()
            if (id != null && id > 0) {
                searchTask(id)
            } else {
                Toast.makeText(this, "Ingrese un ID numÃ©rico vÃ¡lido", Toast.LENGTH_SHORT).show()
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
        val canEdit = currentTask?.status != TaskStatus.COMPLETED && currentTask?.status != TaskStatus.CANCELLED
        menu?.findItem(R.id.mnuDelete)?.isVisible = isEditMode
        menu?.findItem(R.id.mnuDelete)?.isEnabled = !isBusy && canEdit
        menu?.findItem(R.id.mnuSave)?.isEnabled = !isBusy && canEdit
        menu?.findItem(R.id.mnuCancel)?.isEnabled = !isBusy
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
        val priorityAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            TaskPriority.entries.toTypedArray()
        )
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spPriority.adapter = priorityAdapter

        spStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position >= 0 && position < availableStatusList.size) {
                    val selectedStatus = availableStatusList[position]
                    if (selectedStatus == TaskStatus.CANCELLED) {
                        lblCancellationReason.visibility = View.VISIBLE
                        txtCancellationReason.visibility = View.VISIBLE
                    } else {
                        lblCancellationReason.visibility = View.GONE
                        txtCancellationReason.visibility = View.GONE
                    }
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        updateStatusSpinner(null)
    }

    private fun observePeople() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                peopleViewModel.people.collect { peopleList ->
                    if (peopleList.isNotEmpty()) {
                        val selectedName = spAssignTo.selectedItem?.toString() ?: currentTask?.assignedTo
                        selectablePeople = peopleList.map { it.name }
                        val assignAdapter = ArrayAdapter(
                            this@TaskActivity,
                            android.R.layout.simple_spinner_item,
                            selectablePeople
                        )
                        assignAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                        spAssignTo.adapter = assignAdapter
                        val index = selectablePeople.indexOf(selectedName)
                        if (index >= 0) spAssignTo.setSelection(index)
                    }
                }
            }
        }
    }

    private fun updateStatusSpinner(currentStatus: TaskStatus?) {
        availableStatusList = when {
            !isEditMode || currentStatus == null -> {
                listOf(TaskStatus.PENDING)
            }
            currentStatus == TaskStatus.PENDING -> {
                listOf(TaskStatus.PENDING, TaskStatus.IN_PROGRESS, TaskStatus.CANCELLED)
            }
            currentStatus == TaskStatus.IN_PROGRESS -> {
                listOf(TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED, TaskStatus.CANCELLED)
            }
            currentStatus == TaskStatus.COMPLETED -> {
                listOf(TaskStatus.COMPLETED)
            }
            currentStatus == TaskStatus.CANCELLED -> {
                listOf(TaskStatus.CANCELLED)
            }
            else -> {
                listOf(TaskStatus.PENDING)
            }
        }

        val statusAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            availableStatusList
        )
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spStatus.adapter = statusAdapter

        if (currentStatus != null) {
            val index = availableStatusList.indexOf(currentStatus)
            if (index >= 0) {
                spStatus.setSelection(index)
            }
        } else {
            spStatus.setSelection(0)
        }

        if (currentStatus == TaskStatus.COMPLETED || currentStatus == TaskStatus.CANCELLED) {
            spStatus.isEnabled = false
        } else {
            spStatus.isEnabled = true
        }
    }

    private fun observeEligibleParents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                taskViewModel.eligibleParentTasks.collect { parents ->
                    allParentTasksList = parents
                    updateParentOptions()
                }
            }
        }
    }

    private fun updateParentOptions() {
        eligibleParentsList = allParentTasksList.filter { it.id != currentTask?.id }
        val parentOptions = mutableListOf("Ninguna (Tarea Principal)")
        parentOptions.addAll(eligibleParentsList.map { "ID ${it.id}: ${it.title}" })
        val parentAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, parentOptions)
        parentAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spParentTask.adapter = parentAdapter
        updateParentSpinnerSelection()
    }

    private fun observeProducts() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                productViewModel.products.collect { products ->
                    availableProductsList = products
                    val productOptions = mutableListOf("Ninguno")
                    productOptions.addAll(products.map { "${it.nombre} (Stock: ${it.cantidad})" })

                    val productAdapter = ArrayAdapter(
                        this@TaskActivity,
                        android.R.layout.simple_spinner_item,
                        productOptions
                    )
                    productAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    spRequiredProduct.adapter = productAdapter

                    updateProductSpinnerSelection()
                }
            }
        }
    }

    private fun updateParentSpinnerSelection() {
        if (currentParentTaskId != null && currentParentTaskId!! > 0) {
            val parentIndex = eligibleParentsList.indexOfFirst { it.id == currentParentTaskId }
            if (parentIndex >= 0) {
                spParentTask.setSelection(parentIndex + 1)
            } else {
                spParentTask.setSelection(0)
            }
        } else {
            spParentTask.setSelection(0)
        }
    }

    private fun updateProductSpinnerSelection() {
        if (currentProductId != null && currentProductId!! > 0) {
            val prodIndex = availableProductsList.indexOfFirst { it.id == currentProductId }
            if (prodIndex >= 0) {
                spRequiredProduct.setSelection(prodIndex + 1)
            } else {
                spRequiredProduct.setSelection(0)
            }
        } else {
            spRequiredProduct.setSelection(0)
        }
    }

    private fun setBusy(busy: Boolean) {
        isBusy = busy
        btnSearch.isEnabled = !busy
        invalidateOptionsMenu()
    }

    private fun observeErrors() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    peopleViewModel.errorMessage.collect { message ->
                        if (message != null) Toast.makeText(this@TaskActivity, message, Toast.LENGTH_LONG).show()
                    }
                }
                launch {
                    productViewModel.errorMessage.collect { message ->
                        if (message != null) Toast.makeText(this@TaskActivity, message, Toast.LENGTH_LONG).show()
                    }
                }
                launch {
                    taskViewModel.errorMessage.collect { message ->
                        if (message != null) Toast.makeText(this@TaskActivity, message, Toast.LENGTH_LONG).show()
                    }
                }
            }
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

    private fun searchTask(id: Int) {
        if (id <= 0 || isBusy) return
        setBusy(true)
        progressDialog = util.showProgressDialog(this, getString(R.string.TextLoading))
        lifecycleScope.launch {
            try {
                val task = taskViewModel.getTaskById(id)
                if (task != null) {
                    currentTask = task
                    isEditMode = true
                    txtId.setText(task.id.toString())
                    txtId.isEnabled = false
                    txtTitle.setText(task.title)
                    txtDescription.setText(task.description)

                    updateStatusSpinner(task.status)
                    spPriority.setSelection(task.priority.ordinal)

                    val assignIndex = selectablePeople.indexOf(task.assignedTo)
                    if (assignIndex >= 0) {
                        spAssignTo.setSelection(assignIndex)
                    }

                    txtObservation.setText(task.notes)
                    txtCancellationReason.setText(task.cancellationReason ?: "")

                    currentParentTaskId = task.parentTaskId
                    updateParentOptions()

                    currentProductId = task.productId
                    updateProductSpinnerSelection()

                    val dueDateStr = getDateFormatString(
                        task.dueDate.dayOfMonth,
                        task.dueDate.monthValue,
                        task.dueDate.year
                    )
                    tvDueDate.text = dueDateStr
                    dueDay = task.dueDate.dayOfMonth
                    dueMonth = task.dueDate.monthValue
                    dueYear = task.dueDate.year

                    if (task.statusChangeDateTime != null) {
                        val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
                        tvStatusChangeDate.text = "Ãšltimo cambio de estado: ${task.statusChangeDateTime.format(formatter)}"
                    } else {
                        tvStatusChangeDate.text = ""
                    }

                    if (task.status == TaskStatus.COMPLETED || task.status == TaskStatus.CANCELLED) {
                        setFormEnabled(false)
                        Toast.makeText(
                            this@TaskActivity,
                            "La tarea estÃ¡ Finalizada/Cancelada y no se puede modificar",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        setFormEnabled(true)
                    }

                    invalidateOptionsMenu()
                } else {
                    Toast.makeText(
                        this@TaskActivity,
                        getString(R.string.TextDataNoFound),
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(
                    this@TaskActivity,
                    e.message.toString(),
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                setBusy(false)
                progressDialog?.dismiss()
            }
        }
    }

    private fun setFormEnabled(enabled: Boolean) {
        txtTitle.isEnabled = enabled
        txtDescription.isEnabled = enabled
        spStatus.isEnabled = enabled
        spPriority.isEnabled = enabled
        spAssignTo.isEnabled = enabled
        spParentTask.isEnabled = enabled
        spRequiredProduct.isEnabled = enabled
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
        currentTask = null
        currentParentTaskId = null
        currentProductId = null
        txtId.isEnabled = true
        setFormEnabled(true)
        txtId.setText("")
        txtId.setHint("Auto-incremental")
        txtTitle.setText("")
        txtDescription.setText("")
        updateStatusSpinner(null)
        spPriority.setSelection(0)
        spAssignTo.setSelection(0)
        updateParentOptions()
        spRequiredProduct.setSelection(0)
        txtObservation.setText("")
        txtCancellationReason.setText("")
        tvDueDate.text = ""
        tvStatusChangeDate.text = ""
        invalidateOptionsMenu()
    }

    private fun isValidationData(): Boolean {
        return txtTitle.text.toString().trim().isNotBlank()
                && txtDescription.text.toString().trim().isNotBlank()
                && tvDueDate.text.toString().trim().isNotBlank()
    }

    private fun saveTask() {
        if (isBusy) return
        if (peopleViewModel.isLoading.value || productViewModel.isLoading.value ||
            peopleViewModel.errorMessage.value != null || productViewModel.errorMessage.value != null ||
            taskViewModel.isLoadingParents.value || taskViewModel.errorMessage.value != null ||
            spAssignTo.selectedItem == null) {
            Toast.makeText(this, "Wait for the API catalogs to load. Reopen this screen to retry.", Toast.LENGTH_LONG).show()
            return
        }
        if (!isValidationData()) {
            Toast.makeText(
                this@TaskActivity,
                "Datos incompletos",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val id = currentTask?.id ?: 0
        val title = txtTitle.text.toString().trim()
        val description = txtDescription.text.toString().trim()

        val selectedStatus = spStatus.selectedItem as TaskStatus

        val selectedPriority = spPriority.selectedItem as TaskPriority
        val selectedAssignee = spAssignTo.selectedItem.toString()
        val notes = txtObservation.text.toString().trim()
        val cancellationReason = txtCancellationReason.text.toString().trim()

        val parentSelectionIndex = spParentTask.selectedItemPosition
        val parentTaskId = if (parentSelectionIndex > 0 && parentSelectionIndex <= eligibleParentsList.size) {
            eligibleParentsList[parentSelectionIndex - 1].id
        } else {
            null
        }

        val productSelectionIndex = spRequiredProduct.selectedItemPosition
        val selectedProduct = if (productSelectionIndex > 0 && productSelectionIndex <= availableProductsList.size) {
            availableProductsList[productSelectionIndex - 1]
        } else {
            null
        }

        if (selectedProduct != null && selectedProduct.cantidad <= 0) {
            Toast.makeText(
                this@TaskActivity,
                "El producto '${selectedProduct.nombre}' no tiene stock disponible (Stock: 0)",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val dueDate = LocalDate.of(dueYear, dueMonth, dueDay)

        val task = Task(
            id = if (isEditMode) id else 0,
            title = title,
            description = description,
            dueDate = dueDate,
            creationDate = currentTask?.creationDate ?: LocalDate.now(),
            status = selectedStatus,
            assignedTo = selectedAssignee,
            priority = selectedPriority,
            notes = notes,
            parentTaskId = parentTaskId,
            cancellationReason = if (selectedStatus == TaskStatus.CANCELLED) cancellationReason else null,
            productId = selectedProduct?.id,
            productNombre = selectedProduct?.nombre
        )

        setBusy(true)
        progressDialog = util.showProgressDialog(this, getString(R.string.TextSaving))

        if (!isEditMode) {
            taskViewModel.saveTask(task) result@ { success, error, newId ->
                if (isDestroyed) return@result
                setBusy(false)
                progressDialog?.dismiss()
                if (success) {
                    cleanScreen()
                    Toast.makeText(
                        this@TaskActivity,
                        "${getString(R.string.TextSaveSuccess)} ID asignado: $newId",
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
        } else {
            taskViewModel.updateTask(task) result@ { success, error ->
                if (isDestroyed) return@result
                setBusy(false)
                progressDialog?.dismiss()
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
        }
    }

    private fun deleteTask() {
        val id = currentTask?.id ?: 0
        if (id <= 0 || isBusy) return
        setBusy(true)
        progressDialog = util.showProgressDialog(this, getString(R.string.TextDeleting))
        taskViewModel.removeTask(id) result@ { success, error ->
            if (isDestroyed) return@result
            setBusy(false)
            progressDialog?.dismiss()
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

    override fun onDestroy() {
        progressDialog?.dismiss()
        super.onDestroy()
    }
}
