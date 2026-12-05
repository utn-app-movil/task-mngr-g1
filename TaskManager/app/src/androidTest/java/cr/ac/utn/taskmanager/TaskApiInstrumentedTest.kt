package cr.ac.utn.taskmanager

import android.content.Intent
import android.view.View
import android.widget.DatePicker
import android.widget.EditText
import android.widget.PopupMenu
import android.widget.Spinner
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cr.ac.utn.taskmanager.data.remote.RetrofitClient
import cr.ac.utn.taskmanager.data.remote.getResponseData
import cr.ac.utn.taskmanager.data.repository.TaskRemoteRepository
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.util.EXTRA_MESSAGE_ID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TaskApiInstrumentedTest {
    private val repository = TaskRemoteRepository(RetrofitClient.taskApiService)

    private fun waitUntil(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 45000
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return
            Thread.sleep(500)
        }
        fail("Timed out waiting for the API or screen")
    }

    private fun action(activity: TaskActivity, id: Int) {
        val menu = PopupMenu(activity, View(activity)).menu
        activity.onOptionsItemSelected(menu.add(0, id, 0, "Test action"))
    }

    @Test
    fun catalogsCrudDialogsMetricsAndFilters() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefix = "Pablo2219-Proyecto2-UI-${System.currentTimeMillis()}"
        val people = getResponseData(RetrofitClient.peopleApiService.getPeople())
        val products = getResponseData(RetrofitClient.apiService.getProducts())
        val productIndex = products.indexOfFirst { it.cantidad > 0 }
        assertTrue(productIndex >= 0)
        val productIntent = Intent(context, ProductActivity::class.java)
            .putExtra(EXTRA_MESSAGE_ID, products[productIndex].id.toString())
        ActivityScenario.launch<ProductActivity>(productIntent).use { screen ->
            waitUntil {
                var loaded = false
                screen.onActivity {
                    val name = it.findViewById<EditText>(R.id.txtNombre_Product)
                    loaded = name.text.toString() == products[productIndex].nombre
                    assertFalse(name.isEnabled)
                }
                loaded
            }
        }
        try {
            ActivityScenario.launch<TaskActivity>(Intent(context, TaskActivity::class.java)).use { screen ->
                waitUntil {
                    var ready = false
                    screen.onActivity {
                        ready = it.findViewById<Spinner>(R.id.spAssignTo_Task).count == people.size &&
                            it.findViewById<Spinner>(R.id.spRequiredProduct_Task).count == products.size + 1
                    }
                    ready
                }
                screen.onActivity {
                    val assignees = it.findViewById<Spinner>(R.id.spAssignTo_Task)
                    assertEquals(people.map { person -> person.name }, (0 until assignees.count).map { index -> assignees.getItemAtPosition(index).toString() })
                    it.findViewById<EditText>(R.id.txtTitle_Task).setText(prefix)
                    it.findViewById<EditText>(R.id.txtDescription_Task).setText("UI test description")
                    it.onDateSet(DatePicker(it), 2027, 5, 15)
                    assignees.setSelection(people.lastIndex)
                    it.findViewById<Spinner>(R.id.spPriority_Task).setSelection(2)
                    it.findViewById<Spinner>(R.id.spRequiredProduct_Task).setSelection(productIndex + 1)
                }
                screen.onActivity { action(it, R.id.mnuSave) }
                waitUntil {
                    var cleared = false
                    screen.onActivity { cleared = it.findViewById<EditText>(R.id.txtTitle_Task).text.isEmpty() }
                    cleared
                }
            }
            val created = repository.getTasks().first().single { it.title == prefix }
            assertEquals("2027-06-15", created.dueDate.toString())
            assertEquals(people.last().name, created.assignedTo)
            assertEquals(products[productIndex].id, created.productId)
            assertEquals("HIGH", created.priority.name)
            assertEquals(TaskStatus.PENDING, created.status)

            val editIntent = Intent(context, TaskActivity::class.java).putExtra(EXTRA_MESSAGE_ID, created.id.toString())
            ActivityScenario.launch<TaskActivity>(editIntent).use { screen ->
                waitUntil {
                    var ready = false
                    screen.onActivity {
                        ready = it.findViewById<EditText>(R.id.txtTitle_Task).text.toString() == prefix &&
                            it.findViewById<Spinner>(R.id.spAssignTo_Task).selectedItem?.toString() == created.assignedTo &&
                            it.findViewById<Spinner>(R.id.spRequiredProduct_Task).selectedItemPosition == productIndex + 1
                    }
                    ready
                }
                screen.onActivity {
                    assertEquals("15/06/2027", it.findViewById<TextView>(R.id.tvDueDate_Task).text.toString())
                    it.findViewById<EditText>(R.id.txtTitle_Task).setText("$prefix-edited")
                    it.findViewById<Spinner>(R.id.spStatus_Task).setSelection(1)
                    it.findViewById<Spinner>(R.id.spRequiredProduct_Task).setSelection(0)
                }
                screen.onActivity { action(it, R.id.mnuSave) }
                onView(withText(R.string.TextNo)).perform(click())
                assertEquals(prefix, repository.getById(created.id)?.title)
                screen.onActivity { action(it, R.id.mnuSave) }
                onView(withText(R.string.TextYes)).perform(click())
                waitUntil { runBlocking { repository.getById(created.id)?.title == "$prefix-edited" } }
            }
            val edited = repository.getById(created.id)!!
            assertEquals(TaskStatus.IN_PROGRESS, edited.status)
            assertNull(edited.productId)

            val tasks = repository.getTasks().first()
            val metrics = repository.getTaskMetrics()
            ActivityScenario.launch<TaskListActivity>(Intent(context, TaskListActivity::class.java)).use { screen ->
                waitUntil {
                    var ready = false
                    screen.onActivity { ready = it.findViewById<TextView>(R.id.tvTotalTasks_List).text == "Total: ${metrics.totalTasks}" }
                    ready
                }
                val filters = listOf(null, TaskStatus.PENDING, TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED, TaskStatus.CANCELLED)
                filters.forEachIndexed { index, status ->
                    screen.onActivity { it.findViewById<Spinner>(R.id.spFilterStatus_List).setSelection(index) }
                    waitUntil {
                        var count = -1
                        screen.onActivity { count = it.findViewById<RecyclerView>(R.id.rvTasks_List).adapter!!.itemCount }
                        count == tasks.count { status == null || it.status == status }
                    }
                }
                screen.onActivity {
                    assertEquals("Pending: ${metrics.pendingCount}", it.findViewById<TextView>(R.id.tvPendingCount_List).text.toString())
                    assertEquals("In Progress: ${metrics.inProgressCount}", it.findViewById<TextView>(R.id.tvInProgressCount_List).text.toString())
                    assertEquals("Completed: ${metrics.completedCount}", it.findViewById<TextView>(R.id.tvCompletedCount_List).text.toString())
                    assertEquals("Cancelled: ${metrics.cancelledCount}", it.findViewById<TextView>(R.id.tvCancelledCount_List).text.toString())
                }
            }
            ActivityScenario.launch<TaskActivity>(editIntent).use { screen ->
                waitUntil {
                    var loaded = false
                    screen.onActivity { loaded = it.findViewById<EditText>(R.id.txtTitle_Task).text.toString() == edited.title }
                    loaded
                }
                screen.onActivity { action(it, R.id.mnuDelete) }
                onView(withText(R.string.TextNo)).perform(click())
                assertNotNull(repository.getById(created.id))
                screen.onActivity { action(it, R.id.mnuDelete) }
                onView(withText(R.string.TextYes)).perform(click())
                waitUntil { runBlocking { repository.getById(created.id) == null } }
            }
        } finally {
            repository.getTasks().first().filter { it.title.startsWith(prefix) }.forEach {
                repository.deleteTask(it.id)
            }
        }
    }
}
