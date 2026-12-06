package cr.ac.utn.taskmanager

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.*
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
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar

class TaskActivity : AppCompatActivity(),
    DatePickerDialog.OnDateSetListener {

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

    private lateinit var btnSaveTask: Button
    private lateinit var btnDeleteTask: Button
    private lateinit var btnCancelTask: Button

    private var dueDay = 0
    private var dueMonth = 0
    private var dueYear = 0

    private var isEditMode = false
    private var isBusy = false

    private var selectablePeople: List<String> = emptyList()
    private var eligibleParentsList: List<Task> = emptyList()
    private var availableProductsList: List<Product> = emptyList()
    private var availableStatusList: List<TaskStatus> = emptyList()

    private var currentParentTaskId: Int? = null
    private var currentProductId: Int? = null
    private var currentTask: Task? = null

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

        txtId = findViewById(R.id.txtId_Task)
        txtTitle = findViewById(R.id.txtTitle_Task)
        txtDescription = findViewById(R.id.txtDescription_Task)

        spStatus = findViewById(R.id.spStatus_Task)
        spPriority = findViewById(R.id.spPriority_Task)
        spAssignTo = findViewById(R.id.spAssignTo_Task)
        spParentTask = findViewById(R.id.spParentTask_Task)

        spRequiredProduct =
            findViewById(R.id.spRequiredProduct_Task)

        txtCancellationReason =
            findViewById(R.id.txtCancellationReason_Task)

        lblCancellationReason =
            findViewById(R.id.lblCancellationReason_Task)

        txtObservation =
            findViewById(R.id.txtObservation_Task)

        tvDueDate =
            findViewById(R.id.tvDueDate_Task)

        tvStatusChangeDate =
            findViewById(R.id.tvStatusChangeDate_Task)

        btnSearch = findViewById(R.id.btnSearch_Task)
        btnDueDate = findViewById(R.id.btnDueDate_Task)

        btnSaveTask = findViewById(R.id.btnSaveTask)
        btnDeleteTask = findViewById(R.id.btnDeleteTask)
        btnCancelTask = findViewById(R.id.btnCancelTask)

        btnSaveTask.setOnClickListener {
            requestSave()
        }

        btnDeleteTask.setOnClickListener {
            requestDelete()
        }

        btnCancelTask.setOnClickListener {
            if (!isBusy) {
                cleanScreen()
            }
        }

        btnSearch.setOnClickListener {

            if (!isBusy) {

                val id = txtId.text.toString()
                    .trim().toIntOrNull()

                if (id != null && id > 0) {
                    searchTask(id)
                } else {
                    showMessage("Ingrese un ID válido")
                }
            }
        }

        btnDueDate.setOnClickListener {
            showDatePickerDialog()
        }

        setupSpinners()
        observePeople()
        observeEligibleParents()
        observeProducts()

        cleanScreen()

        val taskId = intent
            .getStringExtra(EXTRA_MESSAGE_ID)
            ?.toIntOrNull()

        if (taskId != null && taskId > 0) {
            txtId.setText(taskId.toString())
            searchTask(taskId)
        }
    }

    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
    }

    private fun requestSave() {

        if (isBusy) return

        if (isEditMode) {

            util.showDialogCondition(
                this,
                getString(R.string.TextSaveQuestion)
            ) {
                saveTask()
            }

        } else {
            saveTask()
        }
    }

    private fun requestDelete() {

        if (isBusy) return

        if (!isEditMode) {
            showMessage("Primero debe seleccionar una tarea")
            return
        }

        if (!txtTitle.isEnabled) {
            showMessage("Esta tarea no se puede eliminar")
            return
        }

        util.showDialogCondition(
            this,
            getString(R.string.TextDeleteQuestion)
        ) {
            deleteTask()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {

        menuInflater.inflate(
            R.menu.crud_actions,
            menu
        )

        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu?): Boolean {

        menu?.findItem(R.id.mnuDelete)?.isVisible =
            isEditMode && txtTitle.isEnabled

        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {

        return when (item.itemId) {

            R.id.mnuSave -> {
                requestSave()
                true
            }

            R.id.mnuDelete -> {
                requestDelete()
                true
            }

            R.id.mnuCancel -> {
                if (!isBusy) cleanScreen()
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

        priorityAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spPriority.adapter = priorityAdapter

        selectablePeople = emptyList()

        val assignAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            selectablePeople
        )

        assignAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spAssignTo.adapter = assignAdapter

        spStatus.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {

                    val status =
                        availableStatusList.getOrNull(position)

                    val cancelled =
                        status == TaskStatus.CANCELLED

                    lblCancellationReason.visibility =
                        if (cancelled) View.VISIBLE else View.GONE

                    txtCancellationReason.visibility =
                        if (cancelled) View.VISIBLE else View.GONE
                }

                override fun onNothingSelected(
                    parent: AdapterView<*>?
                ) {}
            }

        updateStatusSpinner(null)
    }

    private fun observePeople() {

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                peopleViewModel.people.collect { peopleList ->

                    val previousSelection =
                        spAssignTo.selectedItem?.toString()
                            ?: currentTask?.assignedTo

                    selectablePeople =
                        peopleList.map { it.name }

                    val assignAdapter = ArrayAdapter(
                        this@TaskActivity,
                        android.R.layout.simple_spinner_item,
                        selectablePeople
                    )

                    assignAdapter.setDropDownViewResource(
                        android.R.layout.simple_spinner_dropdown_item
                    )

                    spAssignTo.adapter = assignAdapter

                    val index =
                        selectablePeople.indexOf(previousSelection)

                    if (index >= 0) {
                        spAssignTo.setSelection(index)
                    }
                }
            }
        }
    }

    private fun updateStatusSpinner(
        currentStatus: TaskStatus?
    ) {

        availableStatusList = when {

            !isEditMode || currentStatus == null -> {
                listOf(TaskStatus.PENDING)
            }

            currentStatus == TaskStatus.PENDING -> {
                listOf(
                    TaskStatus.PENDING,
                    TaskStatus.IN_PROGRESS,
                    TaskStatus.CANCELLED
                )
            }

            currentStatus == TaskStatus.IN_PROGRESS -> {
                listOf(
                    TaskStatus.IN_PROGRESS,
                    TaskStatus.COMPLETED,
                    TaskStatus.CANCELLED
                )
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

        statusAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spStatus.adapter = statusAdapter

        val index =
            availableStatusList.indexOf(currentStatus)

        spStatus.setSelection(
            if (index >= 0) index else 0
        )

        spStatus.isEnabled =
            currentStatus != TaskStatus.COMPLETED &&
                    currentStatus != TaskStatus.CANCELLED
    }

    private fun observeEligibleParents() {

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                taskViewModel.eligibleParentTasks.collect { parents ->

                    val currentEditingId =
                        currentTask?.id ?: 0

                    eligibleParentsList = parents.filter {
                        it.id != currentEditingId
                    }

                    val parentOptions =
                        mutableListOf("Ninguna (Tarea Principal)")

                    parentOptions.addAll(
                        eligibleParentsList.map {
                            "ID ${it.id}: ${it.title}"
                        }
                    )

                    val parentAdapter = ArrayAdapter(
                        this@TaskActivity,
                        android.R.layout.simple_spinner_item,
                        parentOptions
                    )

                    parentAdapter.setDropDownViewResource(
                        android.R.layout.simple_spinner_dropdown_item
                    )

                    spParentTask.adapter = parentAdapter

                    updateParentSpinnerSelection()
                }
            }
        }
    }

    private fun observeProducts() {

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                productViewModel.products.collect { products ->

                    availableProductsList = products

                    val productOptions =
                        mutableListOf("Ninguno")

                    productOptions.addAll(
                        products.map {
                            "${it.nombre} (Stock: ${it.cantidad})"
                        }
                    )

                    val productAdapter = ArrayAdapter(
                        this@TaskActivity,
                        android.R.layout.simple_spinner_item,
                        productOptions
                    )

                    productAdapter.setDropDownViewResource(
                        android.R.layout.simple_spinner_dropdown_item
                    )

                    spRequiredProduct.adapter = productAdapter

                    updateProductSpinnerSelection()
                }
            }
        }
    }

    private fun updateParentSpinnerSelection() {

        val parentIndex =
            eligibleParentsList.indexOfFirst {
                it.id == currentParentTaskId
            }

        spParentTask.setSelection(
            if (parentIndex >= 0) parentIndex + 1 else 0
        )
    }

    private fun updateProductSpinnerSelection() {

        val productIndex =
            availableProductsList.indexOfFirst {
                it.id == currentProductId
            }

        spRequiredProduct.setSelection(
            if (productIndex >= 0) productIndex + 1 else 0
        )
    }

    private fun resetDate() {

        val calendar = Calendar.getInstance()

        dueYear = calendar.get(Calendar.YEAR)

        dueMonth =
            calendar.get(Calendar.MONTH) + 1

        dueDay =
            calendar.get(Calendar.DAY_OF_MONTH)
    }

    private fun showDatePickerDialog() {

        val datePickerDialog = DatePickerDialog(
            this,
            this,
            dueYear,
            dueMonth - 1,
            dueDay
        )

        datePickerDialog.show()
    }

    override fun onDateSet(
        view: DatePicker?,
        year: Int,
        month: Int,
        dayOfMonth: Int
    ) {

        dueDay = dayOfMonth
        dueMonth = month + 1
        dueYear = year

        tvDueDate.text = getDateFormatString(
            dueDay,
            dueMonth,
            dueYear
        )
    }

    private fun getDateFormatString(
        dayOfMonth: Int,
        monthValue: Int,
        yearValue: Int
    ): String {

        return String.format(
            java.util.Locale.ROOT,
            "%02d/%02d/%04d",
            dayOfMonth,
            monthValue,
            yearValue
        )
    }

    private fun searchTask(id: Int) {

        if (id <= 0 || isBusy) return

        isBusy = true

        val progressDialog = util.showProgressDialog(
            this,
            getString(R.string.TextLoading)
        )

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

                    spPriority.setSelection(
                        task.priority.ordinal
                    )

                    val assignIndex =
                        selectablePeople.indexOf(task.assignedTo)

                    if (assignIndex >= 0) {
                        spAssignTo.setSelection(assignIndex)
                    }

                    txtObservation.setText(task.notes)

                    txtCancellationReason.setText(
                        task.cancellationReason ?: ""
                    )

                    currentParentTaskId = task.parentTaskId

                    eligibleParentsList =
                        eligibleParentsList.filter {
                            it.id != task.id
                        }

                    val parentOptions =
                        mutableListOf("Ninguna (Tarea Principal)")

                    parentOptions.addAll(
                        eligibleParentsList.map {
                            "ID ${it.id}: ${it.title}"
                        }
                    )

                    val parentAdapter = ArrayAdapter(
                        this@TaskActivity,
                        android.R.layout.simple_spinner_item,
                        parentOptions
                    )

                    parentAdapter.setDropDownViewResource(
                        android.R.layout.simple_spinner_dropdown_item
                    )

                    spParentTask.adapter = parentAdapter

                    updateParentSpinnerSelection()

                    currentProductId = task.productId

                    updateProductSpinnerSelection()

                    dueDay = task.dueDate.dayOfMonth
                    dueMonth = task.dueDate.monthValue
                    dueYear = task.dueDate.year

                    tvDueDate.text = getDateFormatString(
                        dueDay,
                        dueMonth,
                        dueYear
                    )

                    val formatter =
                        DateTimeFormatter.ofPattern(
                            "dd/MM/yyyy HH:mm:ss"
                        )

                    tvStatusChangeDate.text =
                        task.statusChangeDateTime?.let {
                            "Último cambio: ${it.format(formatter)}"
                        } ?: ""

                    val editable =
                        task.status != TaskStatus.COMPLETED &&
                                task.status != TaskStatus.CANCELLED

                    setFormEnabled(editable)

                    if (!editable) {

                        showMessage(
                            "La tarea está finalizada y no se puede modificar"
                        )
                    }

                    invalidateOptionsMenu()

                } else {

                    showMessage(
                        getString(R.string.TextDataNoFound)
                    )
                }

            } catch (e: Exception) {

                showMessage(
                    e.message ?: "Error al consultar la tarea"
                )

            } finally {

                progressDialog.dismiss()
                isBusy = false
            }
        }
    }

    private fun setFormEnabled(enabled: Boolean) {

        btnSaveTask.isEnabled = enabled

        btnDeleteTask.visibility =
            if (isEditMode) View.VISIBLE else View.GONE

        btnDeleteTask.isEnabled =
            enabled && isEditMode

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

    private fun cleanScreen() {

        resetDate()

        isEditMode = false
        currentTask = null
        currentParentTaskId = null
        currentProductId = null

        txtId.isEnabled = true

        setFormEnabled(true)

        txtId.setText("")
        txtId.hint = "Auto-incremental"

        txtTitle.setText("")
        txtDescription.setText("")

        updateStatusSpinner(null)

        spPriority.setSelection(0)

        if (selectablePeople.isNotEmpty()) {
            spAssignTo.setSelection(0)
        }

        spParentTask.setSelection(0)
        spRequiredProduct.setSelection(0)

        txtObservation.setText("")
        txtCancellationReason.setText("")

        lblCancellationReason.visibility = View.GONE
        txtCancellationReason.visibility = View.GONE

        tvDueDate.text = getDateFormatString(
            dueDay,
            dueMonth,
            dueYear
        )

        tvStatusChangeDate.text = ""

        invalidateOptionsMenu()
    }

    private fun saveTask() {

        if (isBusy) return

        if (!txtTitle.isEnabled) {

            showMessage(
                "Esta tarea no se puede modificar"
            )

            return
        }

        val title =
            txtTitle.text.toString().trim()

        val description =
            txtDescription.text.toString().trim()

        if (title.isBlank()) {

            txtTitle.error = "Ingrese el título"
            txtTitle.requestFocus()

            showMessage("El título es obligatorio")

            return
        }

        if (description.isBlank()) {

            txtDescription.error =
                "Ingrese la descripción"

            txtDescription.requestFocus()

            showMessage("La descripción es obligatoria")

            return
        }

        val selectedStatus =
            availableStatusList.getOrNull(
                spStatus.selectedItemPosition
            ) ?: run {

                showMessage("Seleccione un estado")
                return
            }

        val selectedPriority =
            TaskPriority.entries.getOrNull(
                spPriority.selectedItemPosition
            ) ?: run {

                showMessage("Seleccione una prioridad")
                return
            }

        val selectedAssignee =
            selectablePeople.getOrNull(
                spAssignTo.selectedItemPosition
            ) ?: run {

                showMessage(
                    "Seleccione un responsable. Verifique la conexión"
                )

                return
            }

        val notes =
            txtObservation.text.toString().trim()

        val cancellationReason =
            txtCancellationReason.text.toString().trim()

        if (
            selectedStatus == TaskStatus.CANCELLED &&
            cancellationReason.isBlank()
        ) {

            txtCancellationReason.error =
                "Ingrese el motivo de cancelación"

            showMessage(
                "El motivo de cancelación es obligatorio"
            )

            return
        }

        val dueDate = try {

            LocalDate.parse(
                tvDueDate.text.toString(),
                DateTimeFormatter.ofPattern("dd/MM/uuuu")
                    .withResolverStyle(
                        java.time.format.ResolverStyle.STRICT
                    )
            )

        } catch (e: Exception) {

            showMessage("Seleccione una fecha válida")

            return
        }

        if (
            selectedStatus == TaskStatus.IN_PROGRESS &&
            currentTask?.status != TaskStatus.IN_PROGRESS &&
            dueDate.isBefore(LocalDate.now())
        ) {

            showMessage(
                "La fecha de vencimiento ya pasó"
            )

            return
        }

        val parentIndex =
            spParentTask.selectedItemPosition

        val parentTaskId =
            eligibleParentsList.getOrNull(
                parentIndex - 1
            )?.id

        val productIndex =
            spRequiredProduct.selectedItemPosition

        val selectedProduct =
            availableProductsList.getOrNull(
                productIndex - 1
            )

        if (
            selectedProduct != null &&
            selectedProduct.cantidad <= 0
        ) {

            showMessage(
                "El producto seleccionado no tiene existencias"
            )

            return
        }

        val id = currentTask?.id ?: 0

        val task = Task(
            id = id,
            title = title,
            description = description,
            dueDate = dueDate,
            creationDate =
                currentTask?.creationDate ?: LocalDate.now(),
            status = selectedStatus,
            assignedTo = selectedAssignee,
            priority = selectedPriority,
            notes = notes,
            parentTaskId = parentTaskId,
            cancellationReason =
                if (selectedStatus == TaskStatus.CANCELLED)
                    cancellationReason
                else null,
            productId = selectedProduct?.id,
            productNombre = selectedProduct?.nombre
        )

        isBusy = true
        btnSaveTask.isEnabled = false

        val progressDialog = util.showProgressDialog(
            this,
            getString(R.string.TextSaving)
        )

        try {

            if (!isEditMode) {

                taskViewModel.saveTask(task) {
                        success, error, newId ->

                    progressDialog.dismiss()

                    isBusy = false
                    btnSaveTask.isEnabled = true

                    if (success) {

                        cleanScreen()

                        showMessage(
                            "Tarea guardada correctamente. ID: $newId"
                        )

                    } else {

                        showMessage(
                            error ?: "Error al guardar la tarea"
                        )
                    }
                }

            } else {

                taskViewModel.updateTask(task) {
                        success, error ->

                    progressDialog.dismiss()

                    isBusy = false
                    btnSaveTask.isEnabled = true

                    if (success) {

                        cleanScreen()

                        showMessage(
                            "Tarea actualizada correctamente"
                        )

                    } else {

                        showMessage(
                            error ?: "Error al actualizar la tarea"
                        )
                    }
                }
            }

        } catch (e: Exception) {

            progressDialog.dismiss()

            isBusy = false
            btnSaveTask.isEnabled = true

            showMessage(
                e.message ?: "Error de conexión con la API"
            )
        }
    }

    private fun deleteTask() {

        if (isBusy || !isEditMode) return

        if (!txtTitle.isEnabled) {

            showMessage(
                "Esta tarea no se puede eliminar"
            )

            return
        }

        val id = currentTask?.id ?: 0

        if (id <= 0) {

            showMessage("ID de tarea inválido")

            return
        }

        isBusy = true
        btnDeleteTask.isEnabled = false

        val progressDialog = util.showProgressDialog(
            this,
            getString(R.string.TextDeleting)
        )

        try {

            taskViewModel.removeTask(id) {
                    success, error ->

                progressDialog.dismiss()

                isBusy = false
                btnDeleteTask.isEnabled = true

                if (success) {

                    cleanScreen()

                    showMessage(
                        "Tarea eliminada correctamente"
                    )

                } else {

                    showMessage(
                        error ?: "Error al eliminar la tarea"
                    )
                }
            }

        } catch (e: Exception) {

            progressDialog.dismiss()

            isBusy = false
            btnDeleteTask.isEnabled = true

            showMessage(
                e.message ?: "Error de conexión con la API"
            )
        }
    }
}
