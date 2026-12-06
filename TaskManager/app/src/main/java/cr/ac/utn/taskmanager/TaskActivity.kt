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
import androidx.lifecycle.lifecycleScope
import cr.ac.utn.taskmanager.domain.model.Product
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskPriority
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.util.EXTRA_MESSAGE_ID
import cr.ac.utn.taskmanager.util.util
import cr.ac.utn.taskmanager.viewmodel.PeopleViewModel
import cr.ac.utn.taskmanager.viewmodel.ProductViewModel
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

    private var selectablePeople: List<String> = emptyList()
    private var eligibleParentsList: List<Task> = emptyList()
    private var availableProductsList: List<Product> = emptyList()
    private var remoteStatuses: List<TaskStatus> = emptyList()
    private var remotePriorities: List<TaskPriority> = emptyList()
    private var editingTask: Task? = null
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
        observeCatalogs()
        taskViewModel.loadCatalogs()
        taskViewModel.refreshTasks(includeMetrics = false)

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
                Toast.makeText(this, "Ingrese un ID numérico válido", Toast.LENGTH_SHORT).show()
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
        val editable = editingTask?.status !in listOf(TaskStatus.COMPLETED, TaskStatus.CANCELLED)
        menu?.findItem(R.id.mnuSave)?.isEnabled = editable
        menu?.findItem(R.id.mnuDelete)?.isVisible = isEditMode && editable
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
        // The adapters are populated only after successful API responses.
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
            peopleViewModel.people.collect { peopleList ->
                val selected = editingTask?.assignedTo ?: spAssignTo.selectedItem as? String
                selectablePeople = peopleList.map { it.name }
                val assignAdapter = ArrayAdapter(this@TaskActivity, android.R.layout.simple_spinner_item, selectablePeople)
                assignAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spAssignTo.adapter = assignAdapter
                val index = selectablePeople.indexOf(selected)
                if (index >= 0) spAssignTo.setSelection(index)
                else if (editingTask != null) spAssignTo.setSelection(-1)
            }
        }
    }

    private fun updateStatusSpinner(currentStatus: TaskStatus?) {
        val allowedStatuses = when {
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

        availableStatusList = remoteStatuses.filter { it in allowedStatuses }
        val statusAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            availableStatusList
        )
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spStatus.adapter = statusAdapter

        if (currentStatus != null) {
            spStatus.setSelection(availableStatusList.indexOf(currentStatus))
        } else {
            spStatus.setSelection(0)
        }

        if (currentStatus == TaskStatus.COMPLETED || currentStatus == TaskStatus.CANCELLED) {
            spStatus.isEnabled = false
        } else {
            spStatus.isEnabled = true
        }
    }

    private fun observeCatalogs() {
        lifecycleScope.launch {
            launch {
                taskViewModel.statuses.collect { statuses ->
                    remoteStatuses = statuses
                    updateStatusSpinner(editingTask?.status)
                }
            }
            launch {
                taskViewModel.priorities.collect { priorities ->
                    val selected = editingTask?.priority ?: spPriority.selectedItem as? TaskPriority
                    remotePriorities = priorities
                    val adapter = ArrayAdapter(this@TaskActivity, android.R.layout.simple_spinner_item, priorities)
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    spPriority.adapter = adapter
                    val index = priorities.indexOf(selected)
                    if (index >= 0) spPriority.setSelection(index)
                    else if (editingTask != null) spPriority.setSelection(-1)
                }
            }
            launch { taskViewModel.errorMessage.collect { it?.let { message -> showError(message) } } }
            launch { peopleViewModel.errorMessage.collect { it?.let { message -> showError(message) } } }
            launch { productViewModel.errorMessage.collect { it?.let { message -> showError(message) } } }
        }
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun observeEligibleParents() {
        lifecycleScope.launch {
            taskViewModel.eligibleParentTasks.collect { parents -> bindParents(parents) }
        }
    }

    private fun bindParents(parents: List<Task>) {
        val currentEditingId = editingTask?.id ?: 0
        val currentParent = taskViewModel.tasks.value.firstOrNull { it.id == currentParentTaskId }
        eligibleParentsList = (parents + listOfNotNull(currentParent)).distinctBy { it.id }
            .filter { it.id != currentEditingId }
        val parentOptions = listOf("Ninguna (Tarea Principal)") + eligibleParentsList.map { "ID ${it.id}: ${it.title}" }
        val parentAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, parentOptions)
        parentAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spParentTask.adapter = parentAdapter
        updateParentSpinnerSelection()
    }

    private fun observeProducts() {
        lifecycleScope.launch {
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
        if (id <= 0) return
        val progressDialog = util.showProgressDialog(this, getString(R.string.TextLoading))
        lifecycleScope.launch {
            try {
                val task = taskViewModel.getTaskById(id)
                if (task != null) {
                    isEditMode = true
                    editingTask = task
                    txtId.setText(task.id.toString())
                    txtId.isEnabled = false
                    txtTitle.setText(task.title)
                    txtDescription.setText(task.description)

                    updateStatusSpinner(task.status)
                    spPriority.setSelection(remotePriorities.indexOf(task.priority))

                    val assignIndex = selectablePeople.indexOf(task.assignedTo)
                    spAssignTo.setSelection(assignIndex)

                    txtObservation.setText(task.notes)
                    txtCancellationReason.setText(task.cancellationReason ?: "")

                    currentParentTaskId = task.parentTaskId
                    bindParents(taskViewModel.eligibleParentTasks.value)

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
                        val formatter = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss")
                        tvStatusChangeDate.text = "Último cambio de estado: ${task.statusChangeDateTime.format(formatter)}"
                    } else {
                        tvStatusChangeDate.text = ""
                    }

                    if (task.status == TaskStatus.COMPLETED || task.status == TaskStatus.CANCELLED) {
                        setFormEnabled(false)
                        Toast.makeText(
                            this@TaskActivity,
                            "La tarea está Finalizada/Cancelada y no se puede modificar",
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
        editingTask = null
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
        bindParents(taskViewModel.eligibleParentTasks.value)
        spRequiredProduct.setSelection(0)
        txtObservation.setText("")
        txtCancellationReason.setText("")
        lblCancellationReason.visibility = View.GONE
        txtCancellationReason.visibility = View.GONE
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
        if (!isValidationData()) {
            Toast.makeText(
                this@TaskActivity,
                "Datos incompletos",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        if (!taskViewModel.parentsLoaded.value || !productViewModel.productsLoaded.value) {
            showError("No se han cargado los datos de la API")
            return
        }
        val id = editingTask?.id ?: 0
        val title = txtTitle.text.toString().trim()
        val description = txtDescription.text.toString().trim()
        val selectedStatus = spStatus.selectedItem as? TaskStatus
        val selectedPriority = spPriority.selectedItem as? TaskPriority
        val selectedAssignee = spAssignTo.selectedItem as? String
        if (selectedStatus == null || selectedPriority == null || selectedAssignee.isNullOrBlank()) {
            showError("Seleccione estado, prioridad y persona desde la API")
            return
        }
        if (editingTask?.status in listOf(TaskStatus.COMPLETED, TaskStatus.CANCELLED)) return
        if (currentParentTaskId?.let { it > 0 && eligibleParentsList.none { parent -> parent.id == it } } == true ||
            currentProductId?.let { it > 0 && availableProductsList.none { product -> product.id == it } } == true) {
            showError("No se pudo recuperar la tarea padre o producto asociado. No se guardaron cambios.")
            return
        }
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

        if (selectedProduct != null && selectedProduct.cantidad <= 0 && selectedProduct.id != currentProductId) {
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
            creationDate = editingTask?.creationDate ?: LocalDate.now(),
            status = selectedStatus,
            assignedTo = selectedAssignee,
            priority = selectedPriority,
            notes = notes,
            parentTaskId = parentTaskId,
            cancellationReason = if (selectedStatus == TaskStatus.CANCELLED) cancellationReason else null,
            productId = selectedProduct?.id,
            productNombre = selectedProduct?.nombre
        )

        val progressDialog = util.showProgressDialog(this, getString(R.string.TextSaving))

        if (!isEditMode) {
            taskViewModel.saveTask(task) { success, error, newId ->
                progressDialog.dismiss()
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
            taskViewModel.updateTask(task) { success, error ->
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
        }
    }

    private fun deleteTask() {
        val id = editingTask?.id ?: return
        if (editingTask?.status in listOf(TaskStatus.COMPLETED, TaskStatus.CANCELLED)) return
        val progressDialog = util.showProgressDialog(this, getString(R.string.TextDeleting))
        taskViewModel.removeTask(id) { success, error ->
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
